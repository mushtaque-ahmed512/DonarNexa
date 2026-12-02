package com.donornexa.hospital.service;

import com.donornexa.audit.service.AuditService;
import com.donornexa.entity.BloodRequest;
import com.donornexa.entity.Hospital;
import com.donornexa.entity.Notification;
import com.donornexa.entity.User;
import com.donornexa.enums.AccountStatus;
import com.donornexa.enums.AuditAction;
import com.donornexa.enums.NotificationStatus;
import com.donornexa.enums.NotificationType;
import com.donornexa.enums.RequestStatus;
import com.donornexa.hospital.dto.HospitalAccountStatusActionDTO;
import com.donornexa.hospital.dto.HospitalVerificationActionDTO;
import com.donornexa.hospital.dto.HospitalVerificationStatus;
import com.donornexa.hospital.exception.HospitalNotFoundException;
import com.donornexa.hospital.exception.HospitalOperationException;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.HospitalRepository;
import com.donornexa.repository.NotificationRepository;
import com.donornexa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service managing administrator-driven hospital verification and account status workflows.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HospitalVerificationService {

    private final HospitalRepository hospitalRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationRepository notificationRepository;

    /**
     * Search and filter registered hospitals with pagination for the administrator.
     */
    @Transactional(readOnly = true)
    public Page<Hospital> searchHospitals(String query,
                                          HospitalVerificationStatus verificationStatus,
                                          AccountStatus accountStatus,
                                          Pageable pageable) {
        String cleanQuery = (query != null && !query.isBlank()) ? query.trim() : null;
        String statusStr = (verificationStatus != null) ? verificationStatus.name() : null;

        return hospitalRepository.searchAndFilter(cleanQuery, statusStr, accountStatus, pageable);
    }

    /**
     * Review and process a verification decision (APPROVE or REJECT) for a hospital.
     *
     * @param hospitalId Hospital primary key ID
     * @param dto        Decision DTO containing action and optional/mandatory rejection reason
     * @param adminEmail Authenticated administrator email
     * @return Updated {@link Hospital}
     */
    @Transactional
    public Hospital verifyHospital(Long hospitalId, HospitalVerificationActionDTO dto, String adminEmail) {
        Hospital hospital = hospitalRepository.findByIdWithDetails(hospitalId)
                .orElseThrow(() -> new HospitalNotFoundException("No hospital found with ID: " + hospitalId));

        User adminUser = userRepository.findByEmail(adminEmail.toLowerCase().trim()).orElse(null);
        User hospitalUser = hospital.getUser();

        String action = dto.getAction().trim().toUpperCase();
        HospitalVerificationStatus currentStatus = hospital.getVerificationStatus();

        if ("APPROVE".equals(action)) {
            if (currentStatus == HospitalVerificationStatus.VERIFIED) {
                throw new HospitalOperationException("Hospital '" + hospital.getHospitalName() + "' is already verified.");
            }

            hospital.setVerified(Boolean.TRUE);
            hospital.setRejectionReason(null);
            hospitalUser.setAccountStatus(AccountStatus.ACTIVE);
            hospitalUser.setEnabled(Boolean.TRUE);

            auditService.logEvent(adminUser, AuditAction.VERIFY, "Hospital", String.valueOf(hospitalId),
                    currentStatus.name(), HospitalVerificationStatus.VERIFIED.name(),
                    "Hospital '" + hospital.getHospitalName() + "' (Reg: " + hospital.getRegistrationNumber()
                            + ") verification APPROVED by administrator " + adminEmail,
                    "127.0.0.1");

            sendNotification(hospitalUser, "Hospital Verification Approved",
                    "Congratulations! Your hospital profile for '" + hospital.getHospitalName()
                            + "' has been verified and your account is now ACTIVE.",
                    NotificationType.SYSTEM_ALERT);

            log.info("Hospital ID {} verified by admin {}", hospitalId, adminEmail);

        } else if ("REJECT".equals(action)) {
            if (dto.getRejectionReason() == null || dto.getRejectionReason().isBlank()) {
                throw new HospitalOperationException("A specific rejection reason is required when rejecting a hospital.");
            }

            if (currentStatus == HospitalVerificationStatus.REJECTED) {
                throw new HospitalOperationException("Hospital '" + hospital.getHospitalName() + "' is already rejected.");
            }

            if (currentStatus == HospitalVerificationStatus.VERIFIED) {
                throw new HospitalOperationException("Cannot reject an already verified hospital. Please use account suspension instead.");
            }

            String reason = dto.getRejectionReason().trim();
            hospital.setVerified(Boolean.FALSE);
            hospital.setRejectionReason(reason);
            hospitalUser.setAccountStatus(AccountStatus.INACTIVE);
            hospitalUser.setEnabled(Boolean.FALSE);

            // Prevent rejected hospital from retaining active blood requests
            List<BloodRequest> openRequests = bloodRequestRepository.findByHospitalIdAndStatusIn(
                    hospitalId, List.of(RequestStatus.PENDING, RequestStatus.PENDING_ADMIN_APPROVAL,
                            RequestStatus.APPROVED, RequestStatus.MATCHING, RequestStatus.MATCHING_IN_PROGRESS,
                            RequestStatus.PARTIALLY_FULFILLED));
            for (BloodRequest req : openRequests) {
                req.setStatus(RequestStatus.CANCELLED);
                req.setHospitalNotes("Cancelled automatically due to hospital verification rejection.");
                bloodRequestRepository.save(req);
            }

            auditService.logEvent(adminUser, AuditAction.VERIFY, "Hospital", String.valueOf(hospitalId),
                    currentStatus.name(), HospitalVerificationStatus.REJECTED.name(),
                    "Hospital '" + hospital.getHospitalName() + "' verification REJECTED by administrator "
                            + adminEmail + ". Reason: " + reason,
                    "127.0.0.1");

            sendNotification(hospitalUser, "Hospital Verification Not Approved",
                    "Your hospital verification for '" + hospital.getHospitalName()
                            + "' was not approved. Reason: " + reason,
                    NotificationType.SYSTEM_ALERT);

            log.info("Hospital ID {} rejected by admin {}. Reason: {}", hospitalId, adminEmail, reason);

        } else {
            throw new HospitalOperationException("Unsupported verification action: " + action);
        }

        userRepository.save(hospitalUser);
        return hospitalRepository.save(hospital);
    }

    /**
     * Update a hospital's account lifecycle status (ACTIVE, SUSPENDED, INACTIVE).
     *
     * @param hospitalId Hospital primary key ID
     * @param dto        Account status action DTO
     * @param adminEmail Authenticated administrator email
     * @return Updated {@link Hospital}
     */
    @Transactional
    public Hospital updateAccountStatus(Long hospitalId, HospitalAccountStatusActionDTO dto, String adminEmail) {
        Hospital hospital = hospitalRepository.findByIdWithDetails(hospitalId)
                .orElseThrow(() -> new HospitalNotFoundException("No hospital found with ID: " + hospitalId));

        User adminUser = userRepository.findByEmail(adminEmail.toLowerCase().trim()).orElse(null);
        User hospitalUser = hospital.getUser();
        AccountStatus oldStatus = hospitalUser.getAccountStatus();
        AccountStatus newStatus = dto.getAccountStatus();

        if (oldStatus == newStatus) {
            return hospital;
        }

        hospitalUser.setAccountStatus(newStatus);
        hospitalUser.setEnabled(newStatus == AccountStatus.ACTIVE || newStatus == AccountStatus.PENDING_VERIFICATION);

        auditService.logEvent(adminUser, AuditAction.STATUS_CHANGE, "Hospital", String.valueOf(hospitalId),
                oldStatus.name(), newStatus.name(),
                "Hospital '" + hospital.getHospitalName() + "' account status changed from "
                        + oldStatus + " to " + newStatus + " by administrator " + adminEmail,
                "127.0.0.1");

        sendNotification(hospitalUser, "Account Status Updated",
                "Your account status has been changed to " + newStatus.name() + " by the platform administration.",
                NotificationType.SYSTEM_ALERT);

        userRepository.save(hospitalUser);
        log.info("Hospital ID {} status changed from {} to {} by admin {}", hospitalId, oldStatus, newStatus, adminEmail);
        return hospital;
    }

    // -------------------------------------------------------------------------
    // Statistical metrics for Admin Dashboard
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public long getTotalHospitalsCount() {
        return hospitalRepository.count();
    }

    @Transactional(readOnly = true)
    public long getPendingVerificationCount() {
        return hospitalRepository.countPendingVerification();
    }

    @Transactional(readOnly = true)
    public long getVerifiedHospitalsCount() {
        return hospitalRepository.countByVerified(Boolean.TRUE);
    }

    @Transactional(readOnly = true)
    public long getRejectedHospitalsCount() {
        return hospitalRepository.countRejectedVerification();
    }

    @Transactional(readOnly = true)
    public long getSuspendedHospitalsCount() {
        return hospitalRepository.countByUserAccountStatus(AccountStatus.SUSPENDED);
    }

    private void sendNotification(User recipient, String title, String message, NotificationType type) {
        try {
            Notification notification = new Notification();
            notification.setRecipient(recipient);
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setNotificationType(type);
            notification.setNotificationStatus(NotificationStatus.UNREAD);
            notification.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(notification);
        } catch (Exception ex) {
            log.error("Failed to dispatch notification to {}: {}", recipient.getEmail(), ex.getMessage());
        }
    }
}
