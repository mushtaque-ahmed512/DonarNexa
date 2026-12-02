package com.donornexa.publicapi;

import com.donornexa.entity.BloodRequest;
import com.donornexa.entity.City;
import com.donornexa.entity.Hospital;
import com.donornexa.enums.BloodGroup;
import com.donornexa.enums.RequestStatus;
import com.donornexa.enums.RequestUrgency;
import com.donornexa.publicapi.controller.PublicApiController;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.DonorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Public REST API & Privacy Protection Tests")
class PublicApiControllerTest {

    private MockMvc mockMvc;

    @Mock
    private BloodRequestRepository bloodRequestRepository;

    @Mock
    private DonorRepository donorRepository;

    @InjectMocks
    private PublicApiController publicApiController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(publicApiController).build();
    }

    @Test
    @DisplayName("GET /api/public/stats returns platform telemetry aggregates")
    void testGetPlatformStats() throws Exception {
        when(bloodRequestRepository.countByStatusIn(anyCollection())).thenReturn(5L);
        when(donorRepository.count()).thenReturn(32L);
        when(bloodRequestRepository.sumTotalUnitsFulfilled()).thenReturn(11L);

        mockMvc.perform(get("/api/public/stats"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.activeRequests").value(5))
                .andExpect(jsonPath("$.registeredDonors").value(32))
                .andExpect(jsonPath("$.fulfilledUnits").value(11))
                .andExpect(jsonPath("$.livesSaved").value(33)); // 11 * 3
    }

    @Test
    @DisplayName("GET /api/public/emergencies enforces strict patient privacy redaction")
    void testGetActiveEmergenciesPrivacyEnforcement() throws Exception {
        City city = new City();
        city.setName("Karachi");

        Hospital hospital = new Hospital();
        hospital.setHospitalName("Aga Khan University Hospital");
        hospital.setCity(city);

        BloodRequest req = new BloodRequest();
        req.setId(101L);
        req.setHospital(hospital);
        req.setBloodGroup(BloodGroup.O_NEGATIVE);
        req.setUnitsRequired(2);
        req.setUnitsFulfilled(0);
        req.setUnitsReserved(1);
        req.setUrgency(RequestUrgency.CRITICAL);
        req.setStatus(RequestStatus.APPROVED);
        req.setRequiredBy(LocalDateTime.now().plusHours(4));
        req.setHospitalNotes("Confidential clinical internal diagnosis");

        when(bloodRequestRepository.findByStatusInWithDetails(anyCollection()))
                .thenReturn(List.of(req));

        mockMvc.perform(get("/api/public/emergencies"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].requestId").value(101))
                .andExpect(jsonPath("$[0].hospitalName").value("Aga Khan University Hospital"))
                .andExpect(jsonPath("$[0].cityName").value("Karachi"))
                .andExpect(jsonPath("$[0].bloodGroup").value("O_NEGATIVE"))
                .andExpect(jsonPath("$[0].bloodGroupDisplay").value("O-"))
                .andExpect(jsonPath("$[0].urgency").value("CRITICAL"))
                .andExpect(jsonPath("$[0].unitsRequired").value(2))
                .andExpect(jsonPath("$[0].unitsNeeded").value(2))
                .andExpect(jsonPath("$[0].remainingSeconds", greaterThan(0))
                // Strict Privacy Verification: ensure sensitive patient information is NOT exposed
                ).andExpect(jsonPath("$[0].patientName").doesNotExist())
                .andExpect(jsonPath("$[0].patientContact").doesNotExist())
                .andExpect(jsonPath("$[0].hospitalNotes").doesNotExist())
                .andExpect(jsonPath("$[0].adminNotes").doesNotExist());
    }
}
