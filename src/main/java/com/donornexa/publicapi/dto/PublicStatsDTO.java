package com.donornexa.publicapi.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Public high-level platform statistics DTO for unauthenticated visitors and dashboards.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicStatsDTO {
    private long activeRequests;
    private long registeredDonors;
    private long fulfilledUnits;
    private long livesSaved;
}
