package com.donornexa.audit.service;

import com.donornexa.entity.AuditLog;
import com.donornexa.entity.User;
import com.donornexa.enums.AuditAction;
import com.donornexa.repository.AuditLogRepository;
import com.donornexa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Centralized, immutable Audit Service for DonorNexa.
 * Records clinical transitions, institutional authorizations, and administrative actions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    /**
     * Record an audit event with full old and new value tracking and client IP.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog logEvent(User actor,
                             AuditAction action,
                             String entityName,
                             String entityId,
                             String oldValue,
                             String newValue,
                             String description,
                             String ipAddress) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setActor(actor);
            auditLog.setAction(action != null ? action : AuditAction.STATUS_CHANGE);
            auditLog.setEntityName(entityName);
            auditLog.setEntityId(entityId);
            auditLog.setOldValue(oldValue);
            auditLog.setNewValue(newValue);
            auditLog.setDescription(description);
            auditLog.setIpAddress(ipAddress != null && !ipAddress.isBlank() ? ipAddress.trim() : "127.0.0.1");
            auditLog.setCreatedAt(LocalDateTime.now());

            AuditLog saved = auditLogRepository.save(auditLog);
            log.info("Audit logged: action={}, entity={}:{}, actor={}", action, entityName, entityId,
                    actor != null ? actor.getEmail() : "SYSTEM");
            return saved;
        } catch (Exception ex) {
            log.error("Failed to persist audit log entry: {}", ex.getMessage(), ex);
            return null;
        }
    }

    /**
     * Overload accepting actor email and default localhost IP.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog logEvent(String actorEmail,
                             AuditAction action,
                             String entityName,
                             String entityId,
                             String oldValue,
                             String newValue,
                             String description) {
        return logEvent(actorEmail, action, entityName, entityId, oldValue, newValue, description, "127.0.0.1");
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog logEvent(String actorEmail,
                             AuditAction action,
                             String entityName,
                             String entityId,
                             String oldValue,
                             String newValue,
                             String description,
                             String ipAddress) {
        User actor = null;
        if (actorEmail != null && !actorEmail.isBlank()) {
            actor = userRepository.findByEmail(actorEmail.toLowerCase().trim()).orElse(null);
        }
        return logEvent(actor, action, entityName, entityId, oldValue, newValue, description, ipAddress);
    }

    /**
     * Simplified overload for basic state changes.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog logEvent(User actor,
                             AuditAction action,
                             String entityName,
                             String entityId,
                             String description) {
        return logEvent(actor, action, entityName, entityId, null, null, description, "127.0.0.1");
    }
}
