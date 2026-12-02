package com.donornexa.publicapi.controller;

import com.donornexa.entity.BloodRequest;
import com.donornexa.enums.RequestStatus;
import com.donornexa.publicapi.dto.PublicEmergencyDTO;
import com.donornexa.publicapi.dto.PublicStatsDTO;
import com.donornexa.repository.BloodRequestRepository;
import com.donornexa.repository.DonorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Public REST API providing live platform aggregates and active emergency alerts
 * without requiring user authentication.
 *
 * CRITICAL PRIVACY ASSURANCE:
 * In compliance with medical privacy laws and CEP specifications, patient names,
 * phone numbers, and clinical diagnostic notes are strictly redacted from public output.
 */
@Slf4j
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicApiController {

    private final BloodRequestRepository bloodRequestRepository;
    private final DonorRepository donorRepository;

    private static final Set<RequestStatus> ACTIVE_STATUSES = Set.of(
            RequestStatus.APPROVED,
            RequestStatus.MATCHING_IN_PROGRESS,
            RequestStatus.MATCHING,
            RequestStatus.PARTIALLY_FULFILLED
    );

    @GetMapping("/stats")
    public ResponseEntity<PublicStatsDTO> getPlatformStats() {
        long activeRequests = bloodRequestRepository.countByStatusIn(ACTIVE_STATUSES);
        long registeredDonors = donorRepository.count();
        long fulfilledUnits = bloodRequestRepository.sumTotalUnitsFulfilled();
        long livesSaved = fulfilledUnits * 3; // Standard WHO estimation: 1 whole blood unit saves up to 3 lives

        PublicStatsDTO stats = PublicStatsDTO.builder()
                .activeRequests(activeRequests)
                .registeredDonors(registeredDonors)
                .fulfilledUnits(fulfilledUnits)
                .livesSaved(livesSaved)
                .build();

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/emergencies")
    public ResponseEntity<List<PublicEmergencyDTO>> getActiveEmergencies() {
        LocalDateTime now = LocalDateTime.now();
        List<BloodRequest> activeRequests = bloodRequestRepository.findByStatusInWithDetails(ACTIVE_STATUSES);

        List<PublicEmergencyDTO> emergencies = activeRequests.stream()
                .filter(req -> req.getRequiredBy() != null && req.getRequiredBy().isAfter(now))
                .sorted(Comparator
                        .comparing((BloodRequest req) -> req.getUrgency() != null ? req.getUrgency().ordinal() : 99)
                        .reversed()
                        .thenComparing(BloodRequest::getRequiredBy))
                .map(req -> {
                    long remainingSeconds = Math.max(0, Duration.between(now, req.getRequiredBy()).getSeconds());
                    int needed = Math.max(0, req.getUnitsRequired() - (req.getUnitsFulfilled() != null ? req.getUnitsFulfilled() : 0));

                    return PublicEmergencyDTO.builder()
                            .requestId(req.getId())
                            .hospitalName(req.getHospital() != null ? req.getHospital().getHospitalName() : "Partner Hospital")
                            .cityName(req.getHospital() != null && req.getHospital().getCity() != null ? req.getHospital().getCity().getName() : "Pakistan")
                            .bloodGroup(req.getBloodGroup() != null ? req.getBloodGroup().name() : "")
                            .bloodGroupDisplay(req.getBloodGroup() != null ? req.getBloodGroup().getDisplayName() : "")
                            .unitsRequired(req.getUnitsRequired())
                            .unitsFulfilled(req.getUnitsFulfilled() != null ? req.getUnitsFulfilled() : 0)
                            .unitsNeeded(needed)
                            .urgency(req.getUrgency() != null ? req.getUrgency().name() : "NORMAL")
                            .requiredBy(req.getRequiredBy())
                            .remainingSeconds(remainingSeconds)
                            .build();
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(emergencies);
    }
}
