package com.donornexa.hospital;

import com.donornexa.audit.service.AuditService;
import com.donornexa.bloodrequest.dto.CreateBloodRequestDTO;
import com.donornexa.entity.BloodRequest;
import com.donornexa.entity.City;
import com.donornexa.entity.Hospital;
import com.donornexa.entity.Province;
import com.donornexa.enums.BloodGroup;
import com.donornexa.enums.RequestStatus;
import com.donornexa.enums.RequestUrgency;
import com.donornexa.hospital.service.HospitalBloodRequestService;
import com.donornexa.notification.service.NotificationService;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.CityRepository;
import com.donornexa.repository.HospitalRepository;
import com.donornexa.repository.ProvinceRepository;
import com.donornexa.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Hospital Anti-Misuse & Trust Score Tests")
class HospitalAntiMisuseTest {

    @Mock
    private BloodRequestRepository bloodRequestRepository;
    @Mock
    private HospitalRepository hospitalRepository;
    @Mock
    private ProvinceRepository provinceRepository;
    @Mock
    private CityRepository cityRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private HospitalBloodRequestService hospitalBloodRequestService;

    private Hospital verifiedHospital;
    private Province province;
    private City city;

    @BeforeEach
    void setUp() {
        province = new Province();
        province.setId(1L);
        province.setName("Sindh");

        city = new City();
        city.setId(10L);
        city.setName("Karachi");
        city.setProvince(province);

        verifiedHospital = new Hospital();
        verifiedHospital.setId(5L);
        verifiedHospital.setHospitalName("Karachi General Hospital");
        verifiedHospital.setVerified(true);
        verifiedHospital.setTrustScore(100);
        verifiedHospital.setProvince(province);
        verifiedHospital.setCity(city);
    }

    @Test
    @DisplayName("Allows creation of CRITICAL request when hospital has fewer than 3 active critical requests")
    void testCreateCriticalRequestAllowed() {
        when(hospitalRepository.findByUserEmailWithDetails("hospital@test.com"))
                .thenReturn(Optional.of(verifiedHospital));
        when(provinceRepository.findById(1L)).thenReturn(Optional.of(province));
        when(cityRepository.findById(10L)).thenReturn(Optional.of(city));
        when(bloodRequestRepository.countByHospitalIdAndUrgencyAndStatusIn(eq(5L), eq(RequestUrgency.CRITICAL), anyCollection()))
                .thenReturn(2L); // 2 active, 3rd allowed

        CreateBloodRequestDTO dto = new CreateBloodRequestDTO();
        dto.setBloodGroup(BloodGroup.O_NEGATIVE);
        dto.setUnitsRequired(2);
        dto.setUrgency(RequestUrgency.CRITICAL);
        dto.setRequiredBy(LocalDateTime.now().plusHours(4));
        dto.setProvinceId(1L);
        dto.setCityId(10L);

        when(bloodRequestRepository.save(any(BloodRequest.class))).thenAnswer(invocation -> {
            BloodRequest br = invocation.getArgument(0);
            br.setId(101L);
            return br;
        });

        BloodRequest created = hospitalBloodRequestService.createRequest("hospital@test.com", dto);
        assertThat(created).isNotNull();
        assertThat(created.getUrgency()).isEqualTo(RequestUrgency.CRITICAL);
    }

    @Test
    @DisplayName("Blocks creation of 4th simultaneous active CRITICAL request with IllegalStateException")
    void testCreateCriticalRequestBlockedAtQuota() {
        when(hospitalRepository.findByUserEmailWithDetails("hospital@test.com"))
                .thenReturn(Optional.of(verifiedHospital));
        when(provinceRepository.findById(1L)).thenReturn(Optional.of(province));
        when(cityRepository.findById(10L)).thenReturn(Optional.of(city));
        when(bloodRequestRepository.countByHospitalIdAndUrgencyAndStatusIn(eq(5L), eq(RequestUrgency.CRITICAL), anyCollection()))
                .thenReturn(3L); // Already at maximum allowed limit (3)

        CreateBloodRequestDTO dto = new CreateBloodRequestDTO();
        dto.setBloodGroup(BloodGroup.O_NEGATIVE);
        dto.setUnitsRequired(1);
        dto.setUrgency(RequestUrgency.CRITICAL);
        dto.setRequiredBy(LocalDateTime.now().plusHours(2));
        dto.setProvinceId(1L);
        dto.setCityId(10L);

        assertThatThrownBy(() -> hospitalBloodRequestService.createRequest("hospital@test.com", dto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot create more than 3 simultaneous active CRITICAL blood requests");

        verify(bloodRequestRepository, never()).save(any(BloodRequest.class));
    }

    @Test
    @DisplayName("Hospital-initiated cancellation applies 5-point trust score penalty and records audit event")
    void testCancelRequestAppliesTrustScorePenalty() {
        BloodRequest req = new BloodRequest();
        req.setId(201L);
        req.setHospital(verifiedHospital);
        req.setStatus(RequestStatus.APPROVED);

        when(hospitalRepository.findByUserEmailWithDetails("hospital@test.com"))
                .thenReturn(Optional.of(verifiedHospital));
        when(bloodRequestRepository.findByIdWithDetails(201L)).thenReturn(Optional.of(req));
        when(bloodRequestRepository.save(any(BloodRequest.class))).thenReturn(req);

        assertThat(verifiedHospital.getTrustScore()).isEqualTo(100);

        hospitalBloodRequestService.cancelRequest(201L, "hospital@test.com");

        // Verify trust score decremented by 5 points (100 -> 95)
        assertThat(verifiedHospital.getTrustScore()).isEqualTo(95);
        verify(hospitalRepository).save(verifiedHospital);

        // Verify audit event logged
        verify(auditService, atLeastOnce()).logEvent(
                eq("hospital@test.com"),
                any(),
                anyString(),
                anyString(),
                any(),
                any(),
                anyString(),
                any()
        );
    }
}
