package com.donornexa.hospital.service;

import com.donornexa.audit.service.AuditService;
import com.donornexa.bloodrequest.dto.CreateBloodRequestDTO;
import com.donornexa.entity.*;
import com.donornexa.enums.AuditAction;
import com.donornexa.enums.RequestStatus;
import com.donornexa.enums.RequestUrgency;
import com.donornexa.hospital.exception.HospitalNotFoundException;
import com.donornexa.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Service managing hospital blood request lifecycle, creation, viewing, and cancellation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HospitalBloodRequestService {

    private final BloodRequestRepository bloodRequestRepository;
    private final HospitalRepository hospitalRepository;
    private final ProvinceRepository provinceRepository;
    private final CityRepository cityRepository;
    private final AuditService auditService;
    private final UserRepository userRepository;
    private final com.donornexa.notification.service.NotificationService notificationService;

    @Transactional(readOnly = true)
    public Page<BloodRequest> getRequestsForHospital(String hospitalEmail, Pageable pageable) {
        Hospital hospital = getHospitalByEmail(hospitalEmail);
        return bloodRequestRepository.findByHospitalId(hospital.getId(), pageable);
    }

    @Transactional(readOnly = true)
    public BloodRequest getRequestByIdForHospital(Long requestId, String hospitalEmail) {
        Hospital hospital = getHospitalByEmail(hospitalEmail);
        BloodRequest request = bloodRequestRepository.findByIdWithDetails(requestId)
                .orElseThrow(() -> new NoSuchElementException("Blood request not found with ID: " + requestId));

        if (!request.getHospital().getId().equals(hospital.getId())) {
            throw new AccessDeniedException("Access denied. You do not own this blood request.");
        }
        return request;
    }

    @Transactional
    public BloodRequest createRequest(String hospitalEmail, CreateBloodRequestDTO dto) {
        Hospital hospital = getHospitalByEmail(hospitalEmail);

        if (!Boolean.TRUE.equals(hospital.getVerified())) {
            throw new AccessDeniedException("Hospital verification is pending or rejected. Only verified hospitals can raise blood requests.");
        }

        Province province = provinceRepository.findById(dto.getProvinceId())
                .orElseThrow(() -> new NoSuchElementException("Province not found with ID: " + dto.getProvinceId()));
        City city = cityRepository.findById(dto.getCityId())
                .orElseThrow(() -> new NoSuchElementException("City not found with ID: " + dto.getCityId()));

        if (!city.getProvince().getId().equals(province.getId())) {
            throw new IllegalArgumentException("Selected city does not belong to the selected province.");
        }

        // Enforce anti-misuse rule: maximum 3 simultaneous open CRITICAL requests per hospital
        if (dto.getUrgency() == RequestUrgency.CRITICAL) {
            long openCriticalCount = bloodRequestRepository.countByHospitalIdAndUrgencyAndStatusIn(
                    hospital.getId(),
                    RequestUrgency.CRITICAL,
                    List.of(RequestStatus.PENDING, RequestStatus.PENDING_ADMIN_APPROVAL, RequestStatus.APPROVED,
                            RequestStatus.MATCHING, RequestStatus.MATCHING_IN_PROGRESS, RequestStatus.PARTIALLY_FULFILLED)
            );
            if (openCriticalCount >= 3) {
                throw new IllegalStateException("Hospital cannot create more than 3 simultaneous active CRITICAL blood requests. Current active critical requests: " + openCriticalCount);
            }
        }

        BloodRequest request = new BloodRequest();
        request.setHospital(hospital);
        request.setBloodGroup(dto.getBloodGroup());
        request.setUnitsRequired(dto.getUnitsRequired());
        request.setUnitsFulfilled(0);
        request.setUrgency(dto.getUrgency());
        request.setStatus(RequestStatus.PENDING_ADMIN_APPROVAL);
        request.setRequiredBy(dto.getRequiredBy() != null ? dto.getRequiredBy() : LocalDateTime.now().plusDays(2));
        request.setProvince(province);
        request.setCity(city);
        request.setHospitalNotes(dto.getHospitalNotes());

        BloodRequest saved = bloodRequestRepository.save(request);

        // Audit Log
        String createDesc = "Hospital " + hospital.getHospitalName() + " created blood request #" + saved.getId()
                + " for " + saved.getUnitsRequired() + " unit(s) of " + saved.getBloodGroup()
                + " (" + saved.getUrgency() + "). Pending admin approval.";
        auditService.logEvent(
                hospitalEmail,
                AuditAction.CREATE,
                "BloodRequest",
                String.valueOf(saved.getId()),
                null,
                "PENDING_ADMIN_APPROVAL",
                createDesc,
                "127.0.0.1"
        );

        // Notify System Administrators of pending blood request
        try {
            List<User> admins = userRepository.findByRole(com.donornexa.common.enums.Role.ADMIN);
            for (User admin : admins) {
                notificationService.createNotification(
                        admin,
                        "New Blood Request #" + saved.getId() + " Awaiting Approval",
                        hospital.getHospitalName() + " has requested " + saved.getUnitsRequired() + " unit(s) of "
                                + saved.getBloodGroup() + " (" + saved.getUrgency() + ").",
                        com.donornexa.enums.NotificationType.BLOOD_REQUEST
                );
            }
        } catch (Exception ex) {
            log.warn("Failed to notify admins of new blood request: {}", ex.getMessage());
        }

        try {
            if (hospital.getUser() != null) {
                notificationService.createNotification(hospital.getUser(),
                        "Blood Request Raised (#" + saved.getId() + ")",
                        "You successfully created blood request #" + saved.getId() + " for " + saved.getUnitsRequired() + " unit(s) of " + saved.getBloodGroup() + " blood.",
                        com.donornexa.enums.NotificationType.BLOOD_REQUEST);
            }
        } catch (Exception ex) {
            log.warn("Failed to dispatch blood request notification to hospital: {}", ex.getMessage());
        }

        log.info("Blood request #{} created by hospital {} ({})", saved.getId(), hospital.getHospitalName(), hospitalEmail);
        return saved;
    }

    @Transactional
    public BloodRequest cancelRequest(Long requestId, String hospitalEmail) {
        BloodRequest request = getRequestByIdForHospital(requestId, hospitalEmail);

        if (request.getStatus() == RequestStatus.FULFILLED || request.getStatus() == RequestStatus.CANCELLED) {
            throw new IllegalStateException("Request #" + requestId + " cannot be cancelled because it is already " + request.getStatus());
        }

        request.setStatus(RequestStatus.CANCELLED);
        BloodRequest saved = bloodRequestRepository.save(request);

        // Deduct 5 points from hospital trust score upon hospital-initiated cancellation (anti-misuse penalty)
        Hospital hospital = request.getHospital();
        int previousTrustScore = hospital.getTrustScore() != null ? hospital.getTrustScore() : 100;
        int newTrustScore = Math.max(0, previousTrustScore - 5);
        hospital.setTrustScore(newTrustScore);
        hospitalRepository.save(hospital);

        String cancelDesc = "Hospital " + hospital.getHospitalName() + " cancelled blood request #" + requestId;
        auditService.logEvent(
                hospitalEmail,
                AuditAction.STATUS_CHANGE,
                "BloodRequest",
                String.valueOf(saved.getId()),
                "OPEN",
                "CANCELLED",
                cancelDesc,
                "127.0.0.1"
        );

        String trustDesc = String.format("Hospital '%s' trust score decreased from %d to %d (-5 penalty) due to cancellation of blood request #%d",
                hospital.getHospitalName(), previousTrustScore, newTrustScore, requestId);
        auditService.logEvent(
                hospitalEmail,
                AuditAction.TRUST_SCORE_UPDATE,
                "Hospital",
                String.valueOf(hospital.getId()),
                String.valueOf(previousTrustScore),
                String.valueOf(newTrustScore),
                trustDesc,
                "127.0.0.1"
        );

        try {
            if (request.getHospital().getUser() != null) {
                notificationService.createNotification(request.getHospital().getUser(),
                        "Blood Request Cancelled (#" + requestId + ")",
                        "Blood request #" + requestId + " has been cancelled.",
                        com.donornexa.enums.NotificationType.BLOOD_REQUEST);
            }
        } catch (Exception ex) {
            log.warn("Failed to dispatch cancel notification to hospital: {}", ex.getMessage());
        }

        log.info("Blood request #{} cancelled by hospital {}", requestId, hospitalEmail);
        return saved;
    }

    private Hospital getHospitalByEmail(String email) {
        return hospitalRepository.findByUserEmailWithDetails(email.toLowerCase().trim())
                .orElseThrow(() -> new HospitalNotFoundException("Hospital profile not found for user: " + email));
    }
}
