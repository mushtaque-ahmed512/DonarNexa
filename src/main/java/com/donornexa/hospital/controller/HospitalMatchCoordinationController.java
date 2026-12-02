package com.donornexa.hospital.controller;

import com.donornexa.audit.service.AuditService;
import com.donornexa.entity.Donation;
import com.donornexa.entity.Donor;
import com.donornexa.entity.RequestMatch;
import com.donornexa.enums.AuditAction;
import com.donornexa.enums.MatchStatus;
import com.donornexa.hospital.exception.HospitalOperationException;
import com.donornexa.hospital.service.HospitalDonationService;
import com.donornexa.repository.RequestMatchRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Controller managing the operational donor assignment lifecycle:
 * scheduling donation appointments, logging donor arrival, marking donation in progress,
 * and hospital confirmation of actual collected units.
 */
@Slf4j
@Controller
@RequestMapping("/hospital/matches")
@PreAuthorize("hasRole('HOSPITAL')")
@RequiredArgsConstructor
public class HospitalMatchCoordinationController {

    private final HospitalDonationService hospitalDonationService;
    private final RequestMatchRepository requestMatchRepository;
    private final AuditService auditService;

    @PostMapping("/{id}/schedule")
    public String scheduleAppointment(
            @PathVariable("id") Long matchId,
            @RequestParam("appointmentTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime appointmentTime,
            @RequestParam(value = "appointmentNotes", required = false) String appointmentNotes,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        String email = userDetails.getUsername();
        try {
            RequestMatch scheduled = hospitalDonationService.scheduleMatchAppointment(
                    email, matchId, appointmentTime, appointmentNotes);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Appointment scheduled with donor " + scheduled.getDonor().getUser().getFullName() + " for "
                            + scheduled.getScheduledAppointmentTime().toString().replace('T', ' ') + ".");
        } catch (AccessDeniedException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (HospitalOperationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Failed to schedule appointment for match #{}: {}", matchId, ex.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to schedule appointment: " + ex.getMessage());
        }

        return redirectUrl != null && !redirectUrl.isBlank() ? "redirect:" + redirectUrl : "redirect:/hospital/dashboard";
    }

    @PostMapping("/{id}/mark-arrived")
    public String markArrived(
            @PathVariable("id") Long matchId,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        String email = userDetails.getUsername();
        try {
            RequestMatch match = hospitalDonationService.markMatchArrived(email, matchId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donor " + match.getDonor().getUser().getFullName() + " marked as ARRIVED at hospital.");
        } catch (Exception ex) {
            log.error("Failed to mark donor arrived for match #{}: {}", matchId, ex.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + ex.getMessage());
        }

        return redirectUrl != null && !redirectUrl.isBlank() ? "redirect:" + redirectUrl : "redirect:/hospital/dashboard";
    }

    @PostMapping("/{id}/mark-in-progress")
    public String markInProgress(
            @PathVariable("id") Long matchId,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        String email = userDetails.getUsername();
        try {
            RequestMatch match = hospitalDonationService.markMatchInProgress(email, matchId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donation session for donor " + match.getDonor().getUser().getFullName() + " is now IN PROGRESS.");
        } catch (Exception ex) {
            log.error("Failed to mark donation in progress for match #{}: {}", matchId, ex.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + ex.getMessage());
        }

        return redirectUrl != null && !redirectUrl.isBlank() ? "redirect:" + redirectUrl : "redirect:/hospital/dashboard";
    }

    @PostMapping("/{id}/mark-no-show")
    public String markNoShow(
            @PathVariable("id") Long matchId,
            @RequestParam(value = "reason", required = false) String reason,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        String email = userDetails.getUsername();
        try {
            RequestMatch match = hospitalDonationService.markMatchNoShow(email, matchId, reason);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donor " + match.getDonor().getUser().getFullName() + " marked as NO SHOW.");
        } catch (Exception ex) {
            log.error("Failed to mark no show for match #{}: {}", matchId, ex.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + ex.getMessage());
        }

        return redirectUrl != null && !redirectUrl.isBlank() ? "redirect:" + redirectUrl : "redirect:/hospital/dashboard";
    }

    @PostMapping("/{id}/confirm")
    public String confirmDonation(
            @PathVariable("id") Long matchId,
            @RequestParam(value = "unitsDonated", defaultValue = "1") Integer unitsDonated,
            @RequestParam(value = "notes", required = false) String notes,
            @RequestParam(value = "addToInventory", defaultValue = "true") boolean addToInventory,
            @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        String email = userDetails.getUsername();
        try {
            Donation donation = hospitalDonationService.confirmMatchDonation(
                    email, matchId, unitsDonated, notes, addToInventory);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Donation confirmed successfully! Recorded " + donation.getUnitsDonated()
                            + " unit(s) of " + donation.getDonor().getBloodGroup().name().replace('_', ' ')
                            + " blood. Hospital inventory and request fulfillment updated.");
        } catch (HospitalOperationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (Exception ex) {
            log.error("Failed to confirm donation for match #{}: {}", matchId, ex.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Confirmation failed: " + ex.getMessage());
        }

        return redirectUrl != null && !redirectUrl.isBlank() ? "redirect:" + redirectUrl : "redirect:/hospital/dashboard";
    }

    /**
     * Reveals donor contact details to the healthcare facility for an accepted match
     * while logging a strict privacy audit trail.
     */
    @PostMapping("/{id}/reveal-contact")
    @ResponseBody
    public ResponseEntity<Map<String, String>> revealDonorContact(
            @PathVariable("id") Long matchId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request) {

        String email = userDetails.getUsername();
        RequestMatch match = requestMatchRepository.findByIdWithDetails(matchId)
                .orElseThrow(() -> new NoSuchElementException("Match record not found with ID: " + matchId));

        if (!match.getBloodRequest().getHospital().getUser().getEmail().equalsIgnoreCase(email.trim())) {
            throw new AccessDeniedException("Access denied: You do not own this coordination record.");
        }

        if (match.getMatchStatus() != MatchStatus.ACCEPTED) {
            throw new IllegalStateException("Donor contact details can only be revealed after donor has accepted the match.");
        }

        Donor donor = match.getDonor();
        String ipAddress = request.getRemoteAddr();

        // Audit Trail: Record REVEAL_CONTACT event
        String revealDesc = String.format("Hospital '%s' accessed contact details for Donor '%s' on accepted Match #%d for Blood Request #%d",
                match.getBloodRequest().getHospital().getHospitalName(),
                donor.getUser().getFullName(),
                matchId,
                match.getBloodRequest().getId());
        auditService.logEvent(
                email,
                AuditAction.REVEAL_CONTACT,
                "Donor",
                String.valueOf(donor.getId()),
                null,
                null,
                revealDesc,
                ipAddress
        );

        Map<String, String> contactInfo = new HashMap<>();
        contactInfo.put("fullName", donor.getUser().getFullName());
        contactInfo.put("phoneNumber", donor.getUser().getPhoneNumber());
        contactInfo.put("email", donor.getUser().getEmail());
        contactInfo.put("city", donor.getCity() != null ? donor.getCity().getName() : "");
        contactInfo.put("address", donor.getCompleteAddress() != null ? donor.getCompleteAddress() : "");

        return ResponseEntity.ok(contactInfo);
    }
}
