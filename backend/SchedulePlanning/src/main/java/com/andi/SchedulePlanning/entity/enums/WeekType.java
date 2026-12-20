package com.andi.SchedulePlanning.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Чётность недели. */
public enum WeekType implements DbValueEnum {
    EVEN("even"),
    ODD("odd");

    private final String dbValue;

    WeekType(String dbValue) {
        this.dbValue = dbValue;
    }

    @Override
    public String getDbValue() {
        return dbValue;
    }

    @Converter
    public static class DbConverter implements AttributeConverter<WeekType, String> {
        @Override
        public String convertToDatabaseColumn(WeekType value) {
            return value == null ? null : value.getDbValue();
        }

        @Override
        public WeekType convertToEntityAttribute(String dbData) {
            return DbValueEnum.fromDbValue(WeekType.class, dbData);
        }
    }
}