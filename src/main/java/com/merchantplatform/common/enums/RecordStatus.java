package com.merchantplatform.common.enums;

/**
 * Status values the application writes to simple reference and profile records
 * (roles, permissions, customers). The schema has no CHECK constraint on these columns,
 * so this enum is what limits the values.
 */
public enum RecordStatus {
    ACTIVE,
    INACTIVE
}
