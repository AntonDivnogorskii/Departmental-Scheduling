package com.andi.SchedulePlanning.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Форма обучения: очная / заочная. */
public enum StudyForm implements DbValueEnum {
    FULL_TIME("full_time"),
    PART_TIME("part_time");

    private final String dbValue;

    StudyForm(String dbValue) {
        this.dbValue = dbValue;
    }

    @Override
    public String getDbValue() {
        return dbValue;
    }

    @Converter
    public static class DbConverter implements AttributeConverter<StudyForm, String> {
        @Override
        public String convertToDatabaseColumn(StudyForm value) {
            return value == null ? null : value.getDbValue();
        }

        @Override
        public StudyForm convertToEntityAttribute(String dbData) {
            return DbValueEnum.fromDbValue(StudyForm.class, dbData);
        }
    }
}
