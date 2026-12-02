package com.donornexa.publicapi.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Public emergency requisition DTO for public live coordination board.
 * Strict Privacy Protection: Zero patient names, phone numbers, or private medical details are exposed.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicEmergencyDTO {
    private Long requestId;
    private String hospitalName;
    private String cityName;
    private String bloodGroup;
    private String bloodGroupDisplay;
    private int unitsRequired;
    private int unitsFulfilled;
    private int unitsNeeded;
    private String urgency;
    private LocalDateTime requiredBy;
    private long remainingSeconds;
}
