package com.andi.SchedulePlanning.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Причина, по которой день не учебный. */
public enum NonStudyReason implements DbValueEnum {
    WEEKEND("weekend"),
    HOLIDAY("holiday"),
    VACATION("vacation"),
    OTHER("other");

    private final String dbValue;

    NonStudyReason(String dbValue) {
        this.dbValue = dbValue;
    }

    @Override
    public String getDbValue() {
        return dbValue;
    }

    @Converter
    public static class DbConverter implements AttributeConverter<NonStudyReason, String> {
        @Override
        public String convertToDatabaseColumn(NonStudyReason value) {
            return value == null ? null : value.getDbValue();
        }

        @Override
        public NonStudyReason convertToEntityAttribute(String dbData) {
            return DbValueEnum.fromDbValue(NonStudyReason.class, dbData);
        }
    }
}
