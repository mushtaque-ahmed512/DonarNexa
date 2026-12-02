package com.donornexa.badge;

import com.donornexa.badge.dto.BadgeDTO;
import com.donornexa.badge.service.BadgeService;
import com.donornexa.entity.Donation;
import com.donornexa.entity.Donor;
import com.donornexa.repository.DonationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Gamification Milestone Badges Service Tests")
class BadgeServiceTest {

    @Mock
    private DonationRepository donationRepository;

    @InjectMocks
    private BadgeService badgeService;

    private Donor donor;

    @BeforeEach
    void setUp() {
        donor = new Donor();
        donor.setId(10L);
        donor.setDonationCount(0);
    }

    @Test
    @DisplayName("First-time donor with 0 donations has all milestone badges locked")
    void testZeroDonationsAllLocked() {
        when(donationRepository.findByDonorIdOrderByDonationDateDesc(10L))
                .thenReturn(List.of());

        List<BadgeDTO> badges = badgeService.getBadgesForDonor(donor);
        assertThat(badges).hasSize(3);

        BadgeDTO bronze = badges.stream().filter(b -> b.getId().equals("BADGE_BRONZE")).findFirst().orElseThrow();
        BadgeDTO silver = badges.stream().filter(b -> b.getId().equals("BADGE_SILVER")).findFirst().orElseThrow();
        BadgeDTO gold = badges.stream().filter(b -> b.getId().equals("BADGE_GOLD")).findFirst().orElseThrow();

        assertThat(bronze.isEarned()).isFalse();
        assertThat(silver.isEarned()).isFalse();
        assertThat(gold.isEarned()).isFalse();
    }

    @Test
    @DisplayName("Donor with 1 completed donation unlocks Bronze Lifesaver badge")
    void testOneDonationUnlocksBronze() {
        donor.setDonationCount(1);
        Donation d1 = new Donation();
        d1.setDonationDate(LocalDateTime.now().minusDays(10));

        when(donationRepository.findByDonorIdOrderByDonationDateDesc(10L))
                .thenReturn(List.of(d1));

        List<BadgeDTO> badges = badgeService.getBadgesForDonor(donor);
        BadgeDTO bronze = badges.stream().filter(b -> b.getId().equals("BADGE_BRONZE")).findFirst().orElseThrow();
        BadgeDTO silver = badges.stream().filter(b -> b.getId().equals("BADGE_SILVER")).findFirst().orElseThrow();
        BadgeDTO gold = badges.stream().filter(b -> b.getId().equals("BADGE_GOLD")).findFirst().orElseThrow();

        assertThat(bronze.isEarned()).isTrue();
        assertThat(bronze.getEarnedDate()).isEqualTo(d1.getDonationDate().toLocalDate());
        assertThat(silver.isEarned()).isFalse();
        assertThat(gold.isEarned()).isFalse();
    }

    @Test
    @DisplayName("Donor with 5 completed donations unlocks Bronze and Silver Lifesaver badges")
    void testFiveDonationsUnlocksSilver() {
        donor.setDonationCount(5);
        List<Donation> list = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            Donation d = new Donation();
            d.setDonationDate(LocalDateTime.now().minusMonths(i * 3L));
            list.add(d);
        }

        when(donationRepository.findByDonorIdOrderByDonationDateDesc(10L))
                .thenReturn(list);

        List<BadgeDTO> badges = badgeService.getBadgesForDonor(donor);
        BadgeDTO bronze = badges.stream().filter(b -> b.getId().equals("BADGE_BRONZE")).findFirst().orElseThrow();
        BadgeDTO silver = badges.stream().filter(b -> b.getId().equals("BADGE_SILVER")).findFirst().orElseThrow();
        BadgeDTO gold = badges.stream().filter(b -> b.getId().equals("BADGE_GOLD")).findFirst().orElseThrow();

        assertThat(bronze.isEarned()).isTrue();
        assertThat(silver.isEarned()).isTrue();
        assertThat(gold.isEarned()).isFalse();
    }

    @Test
    @DisplayName("Donor with 10+ completed donations unlocks all 3 badges including Gold Lifesaver")
    void testTenDonationsUnlocksGold() {
        donor.setDonationCount(10);
        List<Donation> list = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            Donation d = new Donation();
            d.setDonationDate(LocalDateTime.now().minusMonths(i * 3L));
            list.add(d);
        }

        when(donationRepository.findByDonorIdOrderByDonationDateDesc(10L))
                .thenReturn(list);

        List<BadgeDTO> badges = badgeService.getBadgesForDonor(donor);
        BadgeDTO bronze = badges.stream().filter(b -> b.getId().equals("BADGE_BRONZE")).findFirst().orElseThrow();
        BadgeDTO silver = badges.stream().filter(b -> b.getId().equals("BADGE_SILVER")).findFirst().orElseThrow();
        BadgeDTO gold = badges.stream().filter(b -> b.getId().equals("BADGE_GOLD")).findFirst().orElseThrow();

        assertThat(bronze.isEarned()).isTrue();
        assertThat(silver.isEarned()).isTrue();
        assertThat(gold.isEarned()).isTrue();
    }
}
