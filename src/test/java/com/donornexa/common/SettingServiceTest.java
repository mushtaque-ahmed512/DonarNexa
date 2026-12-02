package com.donornexa.common;

import com.donornexa.audit.service.AuditService;
import com.donornexa.common.service.SettingService;
import com.donornexa.donor.dto.DonorEligibilityResult;
import com.donornexa.donor.service.DonorEligibilityService;
import com.donornexa.entity.City;
import com.donornexa.entity.Donor;
import com.donornexa.entity.Province;
import com.donornexa.entity.Setting;
import com.donornexa.entity.User;
import com.donornexa.enums.AccountStatus;
import com.donornexa.enums.DonorAvailability;
import com.donornexa.enums.Gender;
import com.donornexa.repository.SettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Dynamic System Settings & Cooldown Configuration Tests")
class SettingServiceTest {

    @Mock
    private SettingRepository settingRepository;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private SettingService settingService;

    @Test
    @DisplayName("Returns default 90 days cooldown when no setting row exists")
    void testGetDefaultCooldown() {
        when(settingRepository.findBySettingKey(SettingService.KEY_COOLDOWN_DAYS)).thenReturn(Optional.empty());

        int days = settingService.getCooldownDays();
        assertThat(days).isEqualTo(90);
    }

    @Test
    @DisplayName("Successfully updates cooldown setting and logs audit event")
    void testUpdateCooldownSetting() {
        Setting existing = Setting.builder()
                .id(1L)
                .settingKey(SettingService.KEY_COOLDOWN_DAYS)
                .settingValue("90")
                .build();

        when(settingRepository.findBySettingKey(SettingService.KEY_COOLDOWN_DAYS)).thenReturn(Optional.of(existing));
        when(settingRepository.save(any(Setting.class))).thenAnswer(inv -> inv.getArgument(0));

        settingService.updateCooldownDays(60, "admin@donornexa.com", "192.168.1.1");

        assertThat(existing.getSettingValue()).isEqualTo("60");
        verify(settingRepository).save(existing);
        verify(auditService).logEvent(
                eq("admin@donornexa.com"),
                any(),
                eq("SYSTEM_SETTING"),
                anyString(),
                anyString(),
                anyString(),
                contains("60 days"),
                eq("192.168.1.1")
        );
    }

    @Test
    @DisplayName("Rejects invalid cooldown values (< 1 or > 365) with IllegalArgumentException")
    void testRejectInvalidCooldown() {
        assertThatThrownBy(() -> settingService.updateCooldownDays(0, "admin", "127.0.0.1"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> settingService.updateCooldownDays(400, "admin", "127.0.0.1"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("DonorEligibilityService reflects dynamic cooldown from SettingService")
    void testDonorEligibilityWithDynamicSetting() {
        when(settingRepository.findBySettingKey(SettingService.KEY_COOLDOWN_DAYS))
                .thenReturn(Optional.of(Setting.builder().settingKey(SettingService.KEY_COOLDOWN_DAYS).settingValue("60").build()));

        DonorEligibilityService eligibilityService = new DonorEligibilityService(settingService);
        assertThat(eligibilityService.getEffectiveCooldownDays()).isEqualTo(60L);

        User user = new User();
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEnabled(true);

        Province province = new Province();
        province.setName("Sindh");

        City city = new City();
        city.setName("Karachi");
        city.setProvince(province);

        Donor donor = new Donor();
        donor.setUser(user);
        donor.setDateOfBirth(LocalDate.now().minusYears(25));
        donor.setWeight(BigDecimal.valueOf(65.0));
        donor.setGender(Gender.MALE);
        donor.setProvince(province);
        donor.setCity(city);
        donor.setAvailability(DonorAvailability.AVAILABLE);
        // Last donated 70 days ago: under 90-day rule this would be ineligible, but under 60-day rule it is ELIGIBLE!
        donor.setLastDonationDate(LocalDate.now().minusDays(70));

        DonorEligibilityResult result = eligibilityService.evaluateEligibility(donor);
        assertThat(result.isCooldownEligible()).isTrue();
        assertThat(result.isEligible()).isTrue();
    }
}
