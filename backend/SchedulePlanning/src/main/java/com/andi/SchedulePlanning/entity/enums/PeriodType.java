package com.andi.SchedulePlanning.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Период календаря: семестр или сессия. */
public enum PeriodType implements DbValueEnum {
    SEMESTER("semester"),
    SESSION("session");

    private final String dbValue;

    PeriodType(String dbValue) {
        this.dbValue = dbValue;
    }

    @Override
    public String getDbValue() {
        return dbValue;
    }

    @Converter
    public static class DbConverter implements AttributeConverter<PeriodType, String> {
        @Override
        public String convertToDatabaseColumn(PeriodType value) {
            return value == null ? null : value.getDbValue();
        }

        @Override
        public PeriodType convertToEntityAttribute(String dbData) {
            return DbValueEnum.fromDbValue(PeriodType.class, dbData);
        }
    }
}
