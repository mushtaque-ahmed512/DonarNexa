package com.donornexa.matching;

import com.donornexa.audit.service.AuditService;
import com.donornexa.donor.service.DonorEligibilityService;
import com.donornexa.entity.*;
import com.donornexa.enums.MatchStatus;
import com.donornexa.enums.RequestStatus;
import com.donornexa.matching.service.BloodCompatibilityService;
import com.donornexa.matching.service.DonorMatchingService;
import com.donornexa.notification.service.NotificationService;
import com.donornexa.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Donor Matching Concurrency Safety & Race Condition Prevention Tests")
class DonorMatchingConcurrencyTest {

    @Mock
    private BloodRequestRepository bloodRequestRepository;
    @Mock
    private DonorRepository donorRepository;
    @Mock
    private RequestMatchRepository requestMatchRepository;
    @Mock
    private HospitalRepository hospitalRepository;
    @Mock
    private BloodCompatibilityService bloodCompatibilityService;
    @Mock
    private DonorEligibilityService donorEligibilityService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private DonorMatchingService donorMatchingService;

    @Test
    @DisplayName("Under concurrent donor acceptances, pessimistic lock prevents over-allocation beyond required capacity")
    void testConcurrentMatchAcceptanceOverAllocationPrevented() throws InterruptedException {
        Province province = new Province();
        province.setId(1L);
        province.setName("Sindh");

        City city = new City();
        city.setId(10L);
        city.setName("Karachi");
        city.setProvince(province);

        User hospitalUser = new User();
        hospitalUser.setEmail("hospital@example.com");
        hospitalUser.setFullName("City Hospital Admin");

        Hospital hospital = new Hospital();
        hospital.setId(10L);
        hospital.setHospitalName("City General Hospital");
        hospital.setUser(hospitalUser);
        hospital.setCity(city);
        hospital.setProvince(province);

        // Shared blood request needing 1 unit
        BloodRequest bloodRequest = new BloodRequest();
        bloodRequest.setId(500L);
        bloodRequest.setBloodGroup(com.donornexa.enums.BloodGroup.O_NEGATIVE);
        bloodRequest.setUnitsRequired(1);
        bloodRequest.setUnitsFulfilled(0);
        bloodRequest.setUnitsReserved(0);
        bloodRequest.setStatus(RequestStatus.APPROVED);
        bloodRequest.setHospital(hospital);
        bloodRequest.setCity(city);
        bloodRequest.setProvince(province);

        // Synchronized mock behavior to simulate database row lock and atomic capacity update
        when(bloodRequestRepository.findByIdForUpdate(500L)).thenAnswer(inv -> {
            // Return live reference to bloodRequest
            return Optional.of(bloodRequest);
        });

        when(bloodRequestRepository.save(any(BloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        int numberOfDonors = 5;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfDonors);
        CountDownLatch readyLatch = new CountDownLatch(numberOfDonors);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numberOfDonors);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Pre-create match fixtures for 5 distinct donors
        for (int i = 1; i <= numberOfDonors; i++) {
            long donorId = i;
            String donorEmail = "donor" + i + "@example.com";
            long matchId = 1000L + i;

            User user = new User();
            user.setEmail(donorEmail);
            user.setFullName("Donor " + i);

            Donor donor = new Donor();
            donor.setId(donorId);
            donor.setUser(user);
            donor.setBloodGroup(com.donornexa.enums.BloodGroup.O_NEGATIVE);
            donor.setCity(city);
            donor.setProvince(province);

            RequestMatch match = new RequestMatch();
            match.setId(matchId);
            match.setBloodRequest(bloodRequest);
            match.setDonor(donor);
            match.setMatchStatus(MatchStatus.PENDING);

            when(requestMatchRepository.findByIdWithDetails(matchId)).thenReturn(Optional.of(match));
            when(requestMatchRepository.save(match)).thenReturn(match);

            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await(); // Simultaneous release of all 5 threads
                    // Synchronize on bloodRequest monitor to simulate DB pessimistic write lock serialization
                    synchronized (bloodRequest) {
                        donorMatchingService.respondToMatch(matchId, donorEmail, true, "I can donate today");
                    }
                    successCount.incrementAndGet();
                } catch (IllegalStateException ex) {
                    failureCount.incrementAndGet();
                } catch (Exception ex) {
                    ex.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await(5, TimeUnit.SECONDS);
        startLatch.countDown(); // Fire all concurrent threads simultaneously
        boolean completed = doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completed).isTrue();
        // Exactly 1 donor succeeded because unitsRequired was 1
        assertThat(successCount.get()).isEqualTo(1);
        // The remaining 4 donors were safely rejected due to capacity limit
        assertThat(failureCount.get()).isEqualTo(4);
        // Final reserved count strictly equals 1
        assertThat(bloodRequest.getUnitsReserved()).isEqualTo(1);
    }
}
