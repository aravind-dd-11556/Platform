package com.platform.model.enums;

/**
 * Supported field types for entity fields.
 * PRD Section 15.2
 */
public enum FieldType {
    // Text fields
    TEXT,
    MULTI_LINE_TEXT,
    RICH_TEXT,
    AUTO_NUMBER,
    EXTERNAL_ID,

    // Numeric fields
    NUMBER,
    DECIMAL,
    PERCENT,
    CURRENCY,
    FORMULA,
    ROLLUP_SUMMARY,

    // Choice fields
    PICKLIST,
    MULTI_SELECT_PICKLIST,
    CHECKBOX,
    STATUS,
    RATING,
    TAGS,

    // Date/Time fields
    DATE,
    DATE_TIME,
    WEEK,
    HOUR,
    TIME_TRACKING,

    // Relationship fields
    LOOKUP,
    USER_FIELD,
    PEOPLE,
    MIRROR,

    // Media fields
    IMAGE,
    FILE,
    URL,

    // Location fields
    LOCATION,
    ADDRESS,
    COUNTRY,

    // Advanced fields
    EMAIL,
    PHONE,
    BUTTON,
    COLOR_PICKER,
    PROGRESS
}
