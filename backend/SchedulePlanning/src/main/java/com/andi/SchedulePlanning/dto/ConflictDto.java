package com.andi.SchedulePlanning.dto;

/**
 * Один конфликт. hard = true: жёсткое ограничение нарушено, hard = false: желательное (мягкое).
 * otherLessonId: другое занятие, с которым пересечение (если применимо).
 */
public record ConflictDto(
        ConflictType type,
        boolean hard,
        String message,
        Integer otherLessonId) {

    public static ConflictDto ofHard(ConflictType type, String message, Integer otherLessonId) {
        return new ConflictDto(type, true, message, otherLessonId);
    }

    public static ConflictDto ofSoft(ConflictType type, String message, Integer otherLessonId) {
        return new ConflictDto(type, false, message, otherLessonId);
    }
}