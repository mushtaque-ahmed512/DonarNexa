package com.donornexa.admin.service;

import com.donornexa.audit.service.AuditService;
import com.donornexa.entity.BloodRequest;
import com.donornexa.entity.Notification;
import com.donornexa.entity.RequestMatch;
import com.donornexa.entity.User;
import com.donornexa.enums.AuditAction;
import com.donornexa.enums.BloodGroup;
import com.donornexa.enums.MatchStatus;
import com.donornexa.enums.NotificationStatus;
import com.donornexa.enums.NotificationType;
import com.donornexa.enums.RequestStatus;
import com.donornexa.enums.RequestUrgency;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.NotificationRepository;
import com.donornexa.repository.RequestMatchRepository;
import com.donornexa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Service managing administrative oversight and status updates for blood requests.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminBloodRequestService {

    private final BloodRequestRepository bloodRequestRepository;
    private final RequestMatchRepository requestMatchRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public Page<BloodRequest> searchBloodRequests(String query,
                                                  RequestStatus status,
                                                  RequestUrgency urgency,
                                                  BloodGroup bloodGroup,
                                                  Pageable pageable) {
        String cleanQuery = (query != null && !query.isBlank()) ? query.trim() : null;
        return bloodRequestRepository.searchAndFilter(cleanQuery, status, urgency, bloodGroup, pageable);
    }

    @Transactional(readOnly = true)
    public BloodRequest getBloodRequestById(Long id) {
        return bloodRequestRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new NoSuchElementException("Blood request not found with ID: " + id));
    }

    @Transactional
    public BloodRequest approveBloodRequest(Long requestId, String adminNotes, String adminEmail) {
        BloodRequest request = getBloodRequestById(requestId);
        User adminUser = userRepository.findByEmail(adminEmail.toLowerCase().trim()).orElse(null);

        RequestStatus currentStatus = request.getStatus();
        if (currentStatus != RequestStatus.PENDING_ADMIN_APPROVAL && currentStatus != RequestStatus.PENDING) {
            throw new IllegalStateException("Cannot approve blood request #" + requestId + " with current status: " + currentStatus);
        }

        request.setStatus(RequestStatus.APPROVED);
        request.setAdminNotes(adminNotes != null && !adminNotes.isBlank() ? adminNotes.trim() : "Approved by administrator.");
        request.setApprovedAt(LocalDateTime.now());
        request.setApprovedBy(adminEmail);

        BloodRequest saved = bloodRequestRepository.save(request);

        auditService.logEvent(adminUser, AuditAction.STATUS_CHANGE, "BloodRequest", String.valueOf(requestId),
                currentStatus.name(), RequestStatus.APPROVED.name(),
                "Blood request #" + requestId + " was APPROVED by administrator " + adminEmail,
                "127.0.0.1");

        User hospitalUser = request.getHospital().getUser();
        if (hospitalUser != null) {
            sendNotification(hospitalUser, "Blood Request #" + requestId + " Approved",
                    "Your blood request #" + requestId + " for " + request.getUnitsRequired() + " unit(s) of "
                            + request.getBloodGroup() + " has been APPROVED by administrator. You can now execute donor matching.",
                    NotificationType.BLOOD_REQUEST);
        }

        log.info("Blood request #{} approved by admin {}", requestId, adminEmail);
        return saved;
    }

    @Transactional
    public BloodRequest rejectBloodRequest(Long requestId, String rejectionReason, String adminEmail) {
        BloodRequest request = getBloodRequestById(requestId);
        User adminUser = userRepository.findByEmail(adminEmail.toLowerCase().trim()).orElse(null);

        // Precondition 1: Validate rejection reason
        if (rejectionReason == null || rejectionReason.isBlank()) {
            throw new IllegalArgumentException("A specific rejection reason is required when rejecting a blood request.");
        }
        String reason = rejectionReason.trim();

        // Precondition 2: Request must be in a rejectable state
        RequestStatus currentStatus = request.getStatus();
        if (currentStatus == RequestStatus.FULFILLED || currentStatus == RequestStatus.CANCELLED ||
            currentStatus == RequestStatus.EXPIRED || currentStatus == RequestStatus.REJECTED) {
            throw new IllegalStateException("Cannot reject blood request #" + requestId + " with current status: " + currentStatus);
        }

        // Precondition 3: Safely cancel active or notified matches so donors are released
        List<RequestMatch> matches = requestMatchRepository.findByBloodRequestId(requestId);
        for (RequestMatch match : matches) {
            if (match.getMatchStatus() == MatchStatus.INVITED || match.getMatchStatus() == MatchStatus.PENDING ||
                match.getMatchStatus() == MatchStatus.ACCEPTED || match.getMatchStatus() == MatchStatus.SCHEDULED) {
                match.setMatchStatus(MatchStatus.CANCELLED);
                match.setResponseAt(LocalDateTime.now());
                match.setDonorNotes("Request rejected by administration.");
                requestMatchRepository.save(match);
            }
        }

        request.setStatus(RequestStatus.REJECTED);
        request.setAdminNotes(reason);

        BloodRequest saved = bloodRequestRepository.save(request);

        auditService.logEvent(adminUser, AuditAction.STATUS_CHANGE, "BloodRequest", String.valueOf(requestId),
                currentStatus.name(), RequestStatus.REJECTED.name(),
                "Blood request #" + requestId + " was REJECTED by administrator " + adminEmail + ". Reason: " + reason,
                "127.0.0.1");

        User hospitalUser = request.getHospital().getUser();
        if (hospitalUser != null) {
            sendNotification(hospitalUser, "Blood Request #" + requestId + " Rejected",
                    "Your blood request #" + requestId + " for " + request.getBloodGroup()
                            + " has been REJECTED by administrator. Reason: " + reason,
                    NotificationType.BLOOD_REQUEST);
        }

        log.info("Blood request #{} rejected by admin {}: {}", requestId, adminEmail, reason);
        return saved;
    }

    @Transactional
    public BloodRequest updateStatus(Long requestId, RequestStatus newStatus, String adminEmail) {
        BloodRequest request = getBloodRequestById(requestId);
        User adminUser = userRepository.findByEmail(adminEmail.toLowerCase().trim()).orElse(null);

        RequestStatus oldStatus = request.getStatus();
        if (oldStatus == newStatus) {
            return request;
        }

        request.setStatus(newStatus);
        BloodRequest saved = bloodRequestRepository.save(request);

        auditService.logEvent(adminUser, AuditAction.STATUS_CHANGE, "BloodRequest", String.valueOf(requestId),
                oldStatus.name(), newStatus.name(),
                "Blood request #" + requestId + " for " + request.getBloodGroup() + " at "
                        + request.getHospital().getHospitalName() + " status transitioned from "
                        + oldStatus + " to " + newStatus + " by administrator " + adminEmail,
                "127.0.0.1");

        User hospitalUser = request.getHospital().getUser();
        if (hospitalUser != null) {
            sendNotification(hospitalUser, "Blood Request Status Updated",
                    "Your blood request #" + requestId + " for " + request.getBloodGroup()
                            + " has been updated to " + newStatus.name() + " by system administration.",
                    NotificationType.BLOOD_REQUEST);
        }

        log.info("Blood request {} status changed from {} to {} by admin {}", requestId, oldStatus, newStatus, adminEmail);
        return saved;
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
            log.error("Failed to send notification for blood request: {}", ex.getMessage());
        }
    }
}
