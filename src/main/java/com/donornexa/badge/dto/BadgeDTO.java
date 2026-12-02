package com.donornexa.badge.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Encapsulates voluntary donor milestone recognition awards.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BadgeDTO {
    private String id;
    private String name;
    private String tier;
    private String description;
    private int minDonations;
    private boolean earned;
    private LocalDate earnedDate;
    private String badgeClass;
    private String iconClass;
}
