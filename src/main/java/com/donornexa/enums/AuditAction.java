package com.donornexa.enums;

/**
 * Represents the type of action recorded in the audit log.
 * Stored as a STRING in the database.
 */
public enum AuditAction {
    CREATE,
    UPDATE,
    DELETE,
    LOGIN,
    LOGOUT,
    VERIFY,
    STATUS_CHANGE,
    DONATION_RECORDED,
    INVENTORY_UPDATE,
    REVEAL_CONTACT,
    TRUST_SCORE_UPDATE,
    EXPIRE_REQUEST,
    SETTING_UPDATE
}
