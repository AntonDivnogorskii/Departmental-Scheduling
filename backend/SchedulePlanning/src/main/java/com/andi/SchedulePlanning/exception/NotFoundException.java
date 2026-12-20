package com.andi.SchedulePlanning.exception;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    /** Пример: NotFoundException.of("Преподаватель", 5) -> «Не найдено: Преподаватель (id=5)». */
    public static NotFoundException of(String entity, Object id) {
        return new NotFoundException("Не найдено: " + entity + " (id=" + id + ")");
    }
}
