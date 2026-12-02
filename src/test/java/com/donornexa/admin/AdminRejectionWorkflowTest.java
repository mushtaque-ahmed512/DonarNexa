package com.donornexa.admin;

import com.donornexa.admin.service.AdminBloodRequestService;
import com.donornexa.audit.service.AuditService;
import com.donornexa.common.enums.Role;
import com.donornexa.entity.*;
import com.donornexa.enums.*;
import com.donornexa.hospital.dto.HospitalVerificationActionDTO;
import com.donornexa.hospital.exception.HospitalNotFoundException;
import com.donornexa.hospital.exception.HospitalOperationException;
import com.donornexa.hospital.service.HospitalVerificationService;
import com.donornexa.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Rigorous integration testing for Administrative Rejection Workflows
 * covering Hospitals and Blood Requests as required by CEP Master Prompt Section 4.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Phase 4 & 5 — Administrative Rejection Comprehensive Verification Tests")
class AdminRejectionWorkflowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private HospitalVerificationService hospitalVerificationService;
    @Autowired private AdminBloodRequestService adminBloodRequestService;
    @Autowired private UserRepository userRepository;
    @Autowired private HospitalRepository hospitalRepository;
    @Autowired private BloodRequestRepository bloodRequestRepository;
    @Autowired private RequestMatchRepository requestMatchRepository;
    @Autowired private DonorRepository donorRepository;
    @Autowired private ProvinceRepository provinceRepository;
    @Autowired private CityRepository cityRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    private static final String ADMIN_EMAIL = "admin.rejection.test@donornexa.com";
    private Province province;
    private City city;

    @BeforeEach
    void setUp() {
        province = provinceRepository.findByName("Sindh").orElseGet(() -> {
            Province p = new Province();
            p.setName("Sindh");
            return provinceRepository.save(p);
        });

        city = cityRepository.findByName("Karachi").stream().findFirst().orElseGet(() -> {
            City c = new City();
            c.setName("Karachi");
            c.setProvince(province);
            return cityRepository.save(c);
        });

        userRepository.findByEmail(ADMIN_EMAIL).orElseGet(() -> {
            User admin = new User();
            admin.setEmail(ADMIN_EMAIL);
            admin.setFullName("Audit Rejection Admin");
            admin.setPhoneNumber("03998877665");
            admin.setPasswordHash("$2a$10$e8Z4z61gCslV1bI3wO5B9.fKj2X1f7B9xO7iC9V8E3eXyR0B6xVae");
            admin.setRole(Role.ADMIN);
            admin.setAccountStatus(AccountStatus.ACTIVE);
            admin.setEnabled(true);
            return userRepository.save(admin);
        });
    }

    private Hospital createPendingHospital(String regPrefix) {
        String uniqueEmail = "hosp." + regPrefix + "@hospital.org";
        User user = new User();
        user.setEmail(uniqueEmail);
        user.setFullName("Hospital Facility " + regPrefix);
        user.setPhoneNumber("0300" + (int)(Math.random() * 8999999 + 1000000));
        user.setPasswordHash("$2a$10$e8Z4z61gCslV1bI3wO5B9.fKj2X1f7B9xO7iC9V8E3eXyR0B6xVae");
        user.setRole(Role.HOSPITAL);
        user.setAccountStatus(AccountStatus.PENDING_VERIFICATION);
        user.setEnabled(false);
        user = userRepository.save(user);

        Hospital hospital = new Hospital();
        hospital.setUser(user);
        hospital.setHospitalName("City General " + regPrefix);
        hospital.setRegistrationNumber("REG-" + regPrefix);
        hospital.setProvince(province);
        hospital.setCity(city);
        hospital.setVerified(false);
        hospital.setRejectionReason(null);
        return hospitalRepository.save(hospital);
    }

    @Test
    @DisplayName("1. Successful Hospital Rejection via Service updates DB, status, and audit log")
    @Transactional
    void testSuccessfulHospitalRejection() {
        Hospital hospital = createPendingHospital("SUCC-REJ");
        HospitalVerificationActionDTO dto = new HospitalVerificationActionDTO();
        dto.setAction("REJECT");
        dto.setRejectionReason("Licence verification failed against healthcare commission records.");

        Hospital updated = hospitalVerificationService.verifyHospital(hospital.getId(), dto, ADMIN_EMAIL);

        assertNotNull(updated);
        assertFalse(updated.getVerified());
        assertEquals("Licence verification failed against healthcare commission records.", updated.getRejectionReason());
        assertEquals(com.donornexa.hospital.dto.HospitalVerificationStatus.REJECTED, updated.getVerificationStatus());
        assertEquals(AccountStatus.INACTIVE, updated.getUser().getAccountStatus());
        assertFalse(updated.getUser().getEnabled());

        // Verify audit log
        List<AuditLog> logs = auditLogRepository.findByEntityNameAndEntityId("Hospital", String.valueOf(hospital.getId()));
        assertFalse(logs.isEmpty());
        assertTrue(logs.stream().anyMatch(l -> l.getAction() == AuditAction.VERIFY && l.getDescription().contains("REJECTED")));
    }

    @Test
    @DisplayName("2. Rejection of nonexistent hospital throws HospitalNotFoundException")
    void testRejectNonexistentHospital() {
        HospitalVerificationActionDTO dto = new HospitalVerificationActionDTO();
        dto.setAction("REJECT");
        dto.setRejectionReason("Invalid entity");

        assertThrows(HospitalNotFoundException.class, () ->
                hospitalVerificationService.verifyHospital(999999L, dto, ADMIN_EMAIL));
    }

    @Test
    @DisplayName("3. Repeated rejection of already REJECTED hospital throws HospitalOperationException")
    @Transactional
    void testRepeatedHospitalRejectionThrows() {
        Hospital hospital = createPendingHospital("REPEAT-REJ");
        HospitalVerificationActionDTO dto = new HospitalVerificationActionDTO();
        dto.setAction("REJECT");
        dto.setRejectionReason("First rejection note.");

        hospitalVerificationService.verifyHospital(hospital.getId(), dto, ADMIN_EMAIL);

        // Attempting to reject again
        assertThrows(HospitalOperationException.class, () ->
                hospitalVerificationService.verifyHospital(hospital.getId(), dto, ADMIN_EMAIL));
    }

    @Test
    @DisplayName("4. Rejection of already VERIFIED hospital throws HospitalOperationException")
    @Transactional
    void testRejectAlreadyApprovedHospitalThrows() {
        Hospital hospital = createPendingHospital("APP-THEN-REJ");
        HospitalVerificationActionDTO approveDto = new HospitalVerificationActionDTO();
        approveDto.setAction("APPROVE");
        hospitalVerificationService.verifyHospital(hospital.getId(), approveDto, ADMIN_EMAIL);

        // Now attempt to reject
        HospitalVerificationActionDTO rejectDto = new HospitalVerificationActionDTO();
        rejectDto.setAction("REJECT");
        rejectDto.setRejectionReason("Cannot reject approved hospital directly.");

        assertThrows(HospitalOperationException.class, () ->
                hospitalVerificationService.verifyHospital(hospital.getId(), rejectDto, ADMIN_EMAIL));
    }

    @Test
    @DisplayName("5. Rejection without rejection reason throws HospitalOperationException")
    @Transactional
    void testHospitalRejectionMissingReasonThrows() {
        Hospital hospital = createPendingHospital("NO-REASON");
        HospitalVerificationActionDTO dto = new HospitalVerificationActionDTO();
        dto.setAction("REJECT");
        dto.setRejectionReason(""); // Blank reason

        assertThrows(HospitalOperationException.class, () ->
                hospitalVerificationService.verifyHospital(hospital.getId(), dto, ADMIN_EMAIL));
    }

    @Test
    @DisplayName("6. Hospital Rejection HTTP Endpoint with CSRF succeeds and redirects")
    @WithMockUser(username = "admin@donornexa.com", roles = {"ADMIN"})
    void testHospitalRejectionHttpEndpointWithCsrf() throws Exception {
        Hospital hospital = createPendingHospital("HTTP-REJ");

        mockMvc.perform(post("/admin/hospitals/{id}/verify", hospital.getId())
                        .with(csrf())
                        .param("action", "REJECT")
                        .param("rejectionReason", "Formal rejection reason via web interface."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/hospitals/" + hospital.getId()))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("7. Non-admin user cannot reject hospital (HTTP 403 Forbidden)")
    @WithMockUser(username = "donor@portal.com", roles = {"DONOR"})
    void testNonAdminCannotRejectHospital() throws Exception {
        Hospital hospital = createPendingHospital("UNAUTH-REJ");

        mockMvc.perform(post("/admin/hospitals/{id}/verify", hospital.getId())
                        .with(csrf())
                        .param("action", "REJECT")
                        .param("rejectionReason", "Malicious donor attempt."))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("8. Successful Blood Request Rejection transitions status and cancels active matches")
    @Transactional
    void testSuccessfulBloodRequestRejection() {
        Hospital hospital = createPendingHospital("BR-HOSP");
        hospital.setVerified(true);
        hospitalRepository.save(hospital);

        BloodRequest request = new BloodRequest();
        request.setHospital(hospital);
        request.setBloodGroup(BloodGroup.O_POSITIVE);
        request.setUnitsRequired(3);
        request.setUnitsFulfilled(0);
        request.setUrgency(RequestUrgency.URGENT);
        request.setStatus(RequestStatus.PENDING_ADMIN_APPROVAL);
        request.setProvince(province);
        request.setCity(city);
        request.setHospitalNotes("Emergency surgical requirement");
        request = bloodRequestRepository.save(request);

        // Create an associated match
        User donorUser = new User();
        donorUser.setEmail("matchdonor." + System.nanoTime() + "@donor.org");
        donorUser.setFullName("Match Candidate");
        donorUser.setPhoneNumber("0344" + (System.nanoTime() % 8999999 + 1000000));
        donorUser.setPasswordHash("$2a$10$e8Z4z61gCslV1bI3wO5B9.fKj2X1f7B9xO7iC9V8E3eXyR0B6xVae");
        donorUser.setRole(Role.DONOR);
        donorUser.setAccountStatus(AccountStatus.ACTIVE);
        donorUser.setEnabled(true);
        donorUser = userRepository.save(donorUser);

        Donor donor = new Donor();
        donor.setUser(donorUser);
        donor.setBloodGroup(BloodGroup.O_POSITIVE);
        donor.setGender(Gender.MALE);
        donor.setDateOfBirth(LocalDate.of(1995, 5, 10));
        donor.setAvailability(DonorAvailability.AVAILABLE);
        donor.setVerified(true);
        donor.setProvince(province);
        donor.setCity(city);
        donor = donorRepository.save(donor);

        RequestMatch match = new RequestMatch();
        match.setBloodRequest(request);
        match.setDonor(donor);
        match.setMatchStatus(MatchStatus.INVITED);
        match.setNotified(true);
        match = requestMatchRepository.save(match);

        // Reject request
        BloodRequest rejected = adminBloodRequestService.rejectBloodRequest(request.getId(),
                "Clinical protocol documentation incomplete.", ADMIN_EMAIL);

        assertEquals(RequestStatus.REJECTED, rejected.getStatus());
        assertEquals("Clinical protocol documentation incomplete.", rejected.getAdminNotes());

        // Verify match was transitioned safely to CANCELLED
        RequestMatch updatedMatch = requestMatchRepository.findById(match.getId()).orElseThrow();
        assertEquals(MatchStatus.CANCELLED, updatedMatch.getMatchStatus());

        // Verify audit log
        List<AuditLog> auditLogs = auditLogRepository.findByEntityNameAndEntityId("BloodRequest", String.valueOf(request.getId()));
        assertFalse(auditLogs.isEmpty());
        assertTrue(auditLogs.stream().anyMatch(l -> l.getDescription().contains("REJECTED")));
    }

    @Test
    @DisplayName("9. Rejection of nonexistent blood request throws NoSuchElementException")
    void testRejectNonexistentBloodRequest() {
        assertThrows(NoSuchElementException.class, () ->
                adminBloodRequestService.rejectBloodRequest(999999L, "Missing record", ADMIN_EMAIL));
    }

    @Test
    @DisplayName("10. Rejection of already FULFILLED blood request throws IllegalStateException")
    @Transactional
    void testRejectFulfilledBloodRequestThrows() {
        Hospital hospital = createPendingHospital("FULFILLED-HOSP");
        BloodRequest request = new BloodRequest();
        request.setHospital(hospital);
        request.setBloodGroup(BloodGroup.A_POSITIVE);
        request.setUnitsRequired(1);
        request.setUnitsFulfilled(1);
        request.setUrgency(RequestUrgency.NORMAL);
        request.setStatus(RequestStatus.FULFILLED);
        request.setProvince(province);
        request.setCity(city);
        request = bloodRequestRepository.save(request);

        Long reqId = request.getId();
        assertThrows(IllegalStateException.class, () ->
                adminBloodRequestService.rejectBloodRequest(reqId, "Invalid rejection on fulfilled", ADMIN_EMAIL));
    }

    @Test
    @DisplayName("11. Blood Request Rejection HTTP Endpoint with CSRF succeeds and redirects")
    @WithMockUser(username = "admin@donornexa.com", roles = {"ADMIN"})
    void testBloodRequestRejectionHttpEndpointWithCsrf() throws Exception {
        Hospital hospital = createPendingHospital("HTTP-BR-HOSP");
        BloodRequest request = new BloodRequest();
        request.setHospital(hospital);
        request.setBloodGroup(BloodGroup.B_POSITIVE);
        request.setUnitsRequired(2);
        request.setUnitsFulfilled(0);
        request.setUrgency(RequestUrgency.URGENT);
        request.setStatus(RequestStatus.PENDING_ADMIN_APPROVAL);
        request.setProvince(province);
        request.setCity(city);
        request = bloodRequestRepository.save(request);

        mockMvc.perform(post("/admin/blood-requests/{id}/reject", request.getId())
                        .with(csrf())
                        .param("rejectionReason", "Rejected due to invalid clinical ward referral.")
                        .param("redirectUrl", "/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"))
                .andExpect(flash().attributeExists("successMessage"));

        BloodRequest updated = bloodRequestRepository.findById(request.getId()).orElseThrow();
        assertEquals(RequestStatus.REJECTED, updated.getStatus());
    }
}
