package com.donornexa.admin.controller;

import com.donornexa.common.service.SettingService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller displaying and managing platform configuration and system parameters for administrators,
 * including editable blood donation cooldown period as required by CEP specifications.
 */
@Slf4j
@Controller
@RequestMapping("/admin/settings")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminSettingsController {

    private final Environment environment;
    private final SettingService settingService;

    @GetMapping
    public String viewSettings(Model model) {
        Map<String, String> systemParams = new LinkedHashMap<>();
        systemParams.put("Platform Name", "DonorNexa — Smart Emergency Blood-Donor Coordination Portal");
        systemParams.put("Platform Slogan", "Connecting Donors. Bridging Lives. Saving Hope.");
        systemParams.put("Application Version", "Phase 9 — Complete Administration Module");
        systemParams.put("Java Runtime", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        systemParams.put("Operating System", System.getProperty("os.name") + " (" + System.getProperty("os.arch") + ")");
        systemParams.put("Active Spring Profile(s)", String.join(", ", environment.getActiveProfiles()));
        systemParams.put("Database Dialect", "Hibernate MySQL 8.0 Dialect / H2 (Test)");
        systemParams.put("Authentication Strategy", "Spring Security Form-Based Session Authentication");
        systemParams.put("Password Hash Function", "BCrypt Strong Password Encoder (Cost factor: 10)");
        systemParams.put("Cross-Site Request Forgery (CSRF)", "Enabled (Standard Token Verification)");
        systemParams.put("Server Session Policy", "Stateful Monolithic Sessions with Secure HTTP-Only Cookies");

        model.addAttribute("systemParams", systemParams);
        model.addAttribute("cooldownDays", settingService.getCooldownDays());
        return "admin/settings";
    }

    @PostMapping("/cooldown")
    public String updateCooldownDays(@RequestParam("cooldownDays") int cooldownDays,
                                     @AuthenticationPrincipal UserDetails userDetails,
                                     HttpServletRequest request,
                                     RedirectAttributes redirectAttributes) {
        try {
            String adminUsername = userDetails != null ? userDetails.getUsername() : "system-admin";
            String ipAddress = request.getRemoteAddr();
            settingService.updateCooldownDays(cooldownDays, adminUsername, ipAddress);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donation cooldown interval successfully updated to " + cooldownDays + " days.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Failed to update cooldown setting", ex);
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred while updating the cooldown setting.");
        }
        return "redirect:/admin/settings";
    }
}
