package com.donornexa.scheduler;

import com.donornexa.audit.service.AuditService;
import com.donornexa.entity.BloodRequest;
import com.donornexa.entity.Hospital;
import com.donornexa.entity.RequestMatch;
import com.donornexa.entity.User;
import com.donornexa.enums.BloodGroup;
import com.donornexa.enums.MatchStatus;
import com.donornexa.enums.NotificationType;
import com.donornexa.enums.RequestStatus;
import com.donornexa.notification.service.NotificationService;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.RequestMatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Background Auto-Expiry Scheduler Tests")
class BloodRequestSchedulerTest {

    @Mock
    private BloodRequestRepository bloodRequestRepository;
    @Mock
    private RequestMatchRepository requestMatchRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private BloodRequestScheduler bloodRequestScheduler;

    private BloodRequest overdueRequest;
    private RequestMatch pendingMatch;

    @BeforeEach
    void setUp() {
        User hospitalUser = new User();
        hospitalUser.setEmail("hospital@example.com");

        Hospital hospital = new Hospital();
        hospital.setId(1L);
        hospital.setHospitalName("National Hospital");
        hospital.setUser(hospitalUser);

        overdueRequest = new BloodRequest();
        overdueRequest.setId(777L);
        overdueRequest.setHospital(hospital);
        overdueRequest.setBloodGroup(BloodGroup.A_POSITIVE);
        overdueRequest.setUnitsRequired(2);
        overdueRequest.setUnitsFulfilled(0);
        overdueRequest.setUnitsReserved(1);
        overdueRequest.setStatus(RequestStatus.APPROVED);
        overdueRequest.setRequiredBy(LocalDateTime.now().minusHours(2)); // Overdue 2 hours ago

        pendingMatch = new RequestMatch();
        pendingMatch.setId(888L);
        pendingMatch.setBloodRequest(overdueRequest);
        pendingMatch.setMatchStatus(MatchStatus.PENDING);
    }

    @Test
    @DisplayName("Auto-expires overdue blood requests and transitions unresponded matches to NO_RESPONSE")
    void testProcessExpiredRequests() {
        when(bloodRequestRepository.findByStatusInAndRequiredByBefore(anyCollection(), any(LocalDateTime.class)))
                .thenReturn(List.of(overdueRequest));
        when(requestMatchRepository.findByBloodRequestId(777L)).thenReturn(List.of(pendingMatch));

        int expiredCount = bloodRequestScheduler.processExpiredRequests();

        assertThat(expiredCount).isEqualTo(1);
        // Verify BloodRequest transitioned to EXPIRED and reservations cleared
        assertThat(overdueRequest.getStatus()).isEqualTo(RequestStatus.EXPIRED);
        assertThat(overdueRequest.getUnitsReserved()).isEqualTo(0);
        verify(bloodRequestRepository).save(overdueRequest);

        // Verify pending match transitioned to NO_RESPONSE
        assertThat(pendingMatch.getMatchStatus()).isEqualTo(MatchStatus.NO_RESPONSE);
        verify(requestMatchRepository).save(pendingMatch);

        // Verify audit log recorded
        verify(auditService).logEvent(
                eq("system-scheduler"),
                any(),
                eq("BloodRequest"),
                eq("777"),
                eq("APPROVED"),
                eq("EXPIRED"),
                anyString(),
                eq("127.0.0.1")
        );

        // Verify hospital notified
        verify(notificationService).createNotification(
                eq(overdueRequest.getHospital().getUser()),
                contains("Expired"),
                anyString(),
                eq(NotificationType.BLOOD_REQUEST)
        );
    }

    @Test
    @DisplayName("Returns 0 and takes no action when no requests are overdue")
    void testNoOverdueRequests() {
        when(bloodRequestRepository.findByStatusInAndRequiredByBefore(anyCollection(), any(LocalDateTime.class)))
                .thenReturn(List.of());

        int expiredCount = bloodRequestScheduler.processExpiredRequests();

        assertThat(expiredCount).isEqualTo(0);
        verify(bloodRequestRepository, never()).save(any(BloodRequest.class));
        verify(auditService, never()).logEvent(anyString(), any(), anyString(), anyString(), any(), any(), anyString(), anyString());
    }
}
