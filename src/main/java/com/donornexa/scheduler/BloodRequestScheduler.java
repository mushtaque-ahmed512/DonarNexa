package com.donornexa.scheduler;

import com.donornexa.audit.service.AuditService;
import com.donornexa.entity.BloodRequest;
import com.donornexa.entity.RequestMatch;
import com.donornexa.enums.AuditAction;
import com.donornexa.enums.MatchStatus;
import com.donornexa.enums.NotificationType;
import com.donornexa.enums.RequestStatus;
import com.donornexa.notification.service.NotificationService;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.RequestMatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Scheduled background tasks for platform lifecycle management:
 * 1. Automatically transitions unfulfilled blood requests past their deadline to EXPIRED.
 * 2. Cancels or marks unresponded matches as NO_RESPONSE.
 * 3. Releases unfulfilled unit reservations.
 * 4. Records audit trails and notifies healthcare providers.
 *
 * Configured in Asia/Karachi timezone as mandated by university CEP requirements.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BloodRequestScheduler {

    private final BloodRequestRepository bloodRequestRepository;
    private final RequestMatchRepository requestMatchRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    private static final Set<RequestStatus> ACTIVE_STATUSES = Set.of(
            RequestStatus.PENDING,
            RequestStatus.PENDING_ADMIN_APPROVAL,
            RequestStatus.APPROVED,
            RequestStatus.MATCHING,
            RequestStatus.MATCHING_IN_PROGRESS,
            RequestStatus.PARTIALLY_FULFILLED
    );

    /**
     * Executes every 5 minutes in Asia/Karachi time to detect and expire overdue requests.
     */
    @Scheduled(cron = "${donornexa.scheduler.expiry-cron:0 */5 * * * *}", zone = "Asia/Karachi")
    @Transactional
    public void scheduleAutoExpiry() {
        processExpiredRequests();
    }

    /**
     * Synchronous worker method accessible for automated integration tests and manual administrative triggers.
     *
     * @return Number of expired blood requests processed
     */
    @Transactional
    public int processExpiredRequests() {
        LocalDateTime now = LocalDateTime.now();
        List<BloodRequest> overdueRequests = bloodRequestRepository.findByStatusInAndRequiredByBefore(ACTIVE_STATUSES, now);

        if (overdueRequests.isEmpty()) {
            return 0;
        }

        log.info("Auto-expiry scheduler found {} overdue blood request(s)", overdueRequests.size());

        for (BloodRequest request : overdueRequests) {
            String previousStatus = request.getStatus() != null ? request.getStatus().name() : "OPEN";
            request.setStatus(RequestStatus.EXPIRED);
            request.setUnitsReserved(0);
            bloodRequestRepository.save(request);

            // Handle open matches: transition pending / invited matches to NO_RESPONSE
            List<RequestMatch> matches = requestMatchRepository.findByBloodRequestId(request.getId());
            for (RequestMatch match : matches) {
                if (match.getMatchStatus() == MatchStatus.PENDING || match.getMatchStatus() == MatchStatus.INVITED) {
                    match.setMatchStatus(MatchStatus.NO_RESPONSE);
                    requestMatchRepository.save(match);
                }
            }

            // Audit Trail
            String expiryDesc = String.format("Blood request #%d for %s blood reached deadline (%s) without full fulfillment and was auto-expired by background scheduler.",
                    request.getId(), request.getBloodGroup(), request.getRequiredBy());
            auditService.logEvent(
                    "system-scheduler",
                    AuditAction.EXPIRE_REQUEST,
                    "BloodRequest",
                    String.valueOf(request.getId()),
                    previousStatus,
                    RequestStatus.EXPIRED.name(),
                    expiryDesc,
                    "127.0.0.1"
            );

            // Notify Hospital
            try {
                if (request.getHospital() != null && request.getHospital().getUser() != null) {
                    notificationService.createNotification(
                            request.getHospital().getUser(),
                            "Blood Request Expired (#" + request.getId() + ")",
                            "Your blood request #" + request.getId() + " for " + request.getBloodGroup()
                                    + " has expired because the required-by deadline was reached.",
                            NotificationType.BLOOD_REQUEST
                    );
                }
            } catch (Exception ex) {
                log.warn("Failed to notify hospital of expired request #{}: {}", request.getId(), ex.getMessage());
            }
        }

        return overdueRequests.size();
    }
}
