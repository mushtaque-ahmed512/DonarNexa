package com.donornexa.badge.service;

import com.donornexa.badge.dto.BadgeDTO;
import com.donornexa.entity.Donation;
import com.donornexa.entity.Donor;
import com.donornexa.repository.DonationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Service evaluating donor milestone achievements:
 * - Bronze Lifesaver (1st donation)
 * - Silver Lifesaver (5th donation)
 * - Gold Lifesaver (10th donation)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BadgeService {

    private final DonationRepository donationRepository;

    @Transactional(readOnly = true)
    public List<BadgeDTO> getBadgesForDonor(Donor donor) {
        if (donor == null) {
            return List.of();
        }

        List<Donation> donations = donationRepository.findByDonorIdOrderByDonationDateDesc(donor.getId());
        int donorCount = donor.getDonationCount() != null ? donor.getDonationCount() : 0;
        int totalDonations = Math.max(donorCount, donations.size());

        // Sort donations chronologically to determine milestone achievement dates
        List<Donation> chronological = donations.stream()
                .filter(d -> d.getDonationDate() != null)
                .sorted(Comparator.comparing(Donation::getDonationDate))
                .toList();

        LocalDate bronzeDate = chronological.size() >= 1 ? chronological.get(0).getDonationDate().toLocalDate() : null;
        LocalDate silverDate = chronological.size() >= 5 ? chronological.get(4).getDonationDate().toLocalDate() : null;
        LocalDate goldDate = chronological.size() >= 10 ? chronological.get(9).getDonationDate().toLocalDate() : null;

        List<BadgeDTO> badges = new ArrayList<>();

        // 1. Bronze Badge (1st donation)
        boolean hasBronze = totalDonations >= 1;
        badges.add(BadgeDTO.builder()
                .id("BADGE_BRONZE")
                .name("Bronze Lifesaver")
                .tier("BRONZE")
                .description("Awarded for completing your first whole-blood donation and saving lives.")
                .minDonations(1)
                .earned(hasBronze)
                .earnedDate(hasBronze ? (bronzeDate != null ? bronzeDate : donor.getLastDonationDate()) : null)
                .badgeClass("bg-warning-subtle text-dark border border-warning")
                .iconClass("bi-award")
                .build());

        // 2. Silver Badge (5th donation)
        boolean hasSilver = totalDonations >= 5;
        badges.add(BadgeDTO.builder()
                .id("BADGE_SILVER")
                .name("Silver Lifesaver")
                .tier("SILVER")
                .description("Awarded for sustained commitment with 5 completed blood donations.")
                .minDonations(5)
                .earned(hasSilver)
                .earnedDate(hasSilver ? (silverDate != null ? silverDate : donor.getLastDonationDate()) : null)
                .badgeClass("bg-secondary-subtle text-secondary-emphasis border border-secondary")
                .iconClass("bi-award-fill")
                .build());

        // 3. Gold Badge (10th donation)
        boolean hasGold = totalDonations >= 10;
        badges.add(BadgeDTO.builder()
                .id("BADGE_GOLD")
                .name("Gold Lifesaver")
                .tier("GOLD")
                .description("Elite recognition for extraordinary dedication with 10+ completed donations.")
                .minDonations(10)
                .earned(hasGold)
                .earnedDate(hasGold ? (goldDate != null ? goldDate : donor.getLastDonationDate()) : null)
                .badgeClass("bg-warning text-dark border border-dark fw-bold")
                .iconClass("bi-trophy-fill")
                .build());

        return badges;
    }
}
