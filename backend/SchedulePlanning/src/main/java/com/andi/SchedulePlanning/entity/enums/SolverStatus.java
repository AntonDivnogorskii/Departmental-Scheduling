package com.andi.SchedulePlanning.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Статус запуска расчёта. */
public enum SolverStatus implements DbValueEnum {
    RUNNING("running"),
    FINISHED("finished"),
    FAILED("failed");

    private final String dbValue;

    SolverStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    @Override
    public String getDbValue() {
        return dbValue;
    }

    @Converter
    public static class DbConverter implements AttributeConverter<SolverStatus, String> {
        @Override
        public String convertToDatabaseColumn(SolverStatus value) {
            return value == null ? null : value.getDbValue();
        }

        @Override
        public SolverStatus convertToEntityAttribute(String dbData) {
            return DbValueEnum.fromDbValue(SolverStatus.class, dbData);
        }
    }
}
