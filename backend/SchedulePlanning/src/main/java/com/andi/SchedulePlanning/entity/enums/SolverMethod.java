package com.andi.SchedulePlanning.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Метод построения расписания. */
public enum SolverMethod implements DbValueEnum {
    BACKTRACKING("backtracking"),
    BACKTRACKING_TABU("backtracking_tabu"),
    GENETIC("genetic");

    private final String dbValue;

    SolverMethod(String dbValue) {
        this.dbValue = dbValue;
    }

    @Override
    public String getDbValue() {
        return dbValue;
    }

    @Converter
    public static class DbConverter implements AttributeConverter<SolverMethod, String> {
        @Override
        public String convertToDatabaseColumn(SolverMethod value) {
            return value == null ? null : value.getDbValue();
        }

        @Override
        public SolverMethod convertToEntityAttribute(String dbData) {
            return DbValueEnum.fromDbValue(SolverMethod.class, dbData);
        }
    }
}
