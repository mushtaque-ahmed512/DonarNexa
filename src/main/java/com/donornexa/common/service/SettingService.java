package com.donornexa.common.service;

import com.donornexa.audit.service.AuditService;
import com.donornexa.entity.Setting;
import com.donornexa.enums.AuditAction;
import com.donornexa.repository.SettingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettingService {

    public static final String KEY_COOLDOWN_DAYS = "cooldown_days";
    public static final int DEFAULT_COOLDOWN_DAYS = 90;

    private final SettingRepository settingRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public int getCooldownDays() {
        return settingRepository.findBySettingKey(KEY_COOLDOWN_DAYS)
                .map(setting -> {
                    try {
                        return Integer.parseInt(setting.getSettingValue());
                    } catch (NumberFormatException e) {
                        log.warn("Invalid cooldown_days value: {}. Using default {}", setting.getSettingValue(), DEFAULT_COOLDOWN_DAYS);
                        return DEFAULT_COOLDOWN_DAYS;
                    }
                })
                .orElse(DEFAULT_COOLDOWN_DAYS);
    }

    @Transactional
    public void updateCooldownDays(int days, String adminUsername, String ipAddress) {
        if (days < 1 || days > 365) {
            throw new IllegalArgumentException("Cooldown interval must be between 1 and 365 days.");
        }

        int previousDays = getCooldownDays();

        Setting setting = settingRepository.findBySettingKey(KEY_COOLDOWN_DAYS)
                .orElseGet(() -> Setting.builder()
                        .settingKey(KEY_COOLDOWN_DAYS)
                        .description("Minimum cooldown interval (in days) required between whole-blood donations")
                        .build());

        setting.setSettingValue(String.valueOf(days));
        Setting saved = settingRepository.save(setting);

        String desc = String.format("Updated donation cooldown period from %d to %d days", previousDays, days);
        auditService.logEvent(
                adminUsername,
                AuditAction.SETTING_UPDATE,
                "SYSTEM_SETTING",
                String.valueOf(saved.getId()),
                String.valueOf(previousDays),
                String.valueOf(days),
                desc,
                ipAddress
        );

        log.info("System Setting 'cooldown_days' updated to {} days by admin '{}'", days, adminUsername);
    }

    @Transactional(readOnly = true)
    public List<Setting> getAllSettings() {
        return settingRepository.findAll();
    }
}
