package com.andi.SchedulePlanning.entity.enums;

/** Enum, который хранится в БД текстом (значение из CHECK-ограничения). */
public interface DbValueEnum {

    String getDbValue();

    static <E extends Enum<E> & DbValueEnum> E fromDbValue(Class<E> type, String value) {
        if (value == null) {
            return null;
        }
        for (E constant : type.getEnumConstants()) {
            if (constant.getDbValue().equals(value)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("Неизвестное значение '" + value + "' для " + type.getSimpleName());
    }
}
