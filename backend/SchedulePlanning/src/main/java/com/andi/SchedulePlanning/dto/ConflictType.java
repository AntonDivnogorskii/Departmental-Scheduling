package com.andi.SchedulePlanning.dto;

/** Вид конфликта при постановке занятия. */
public enum ConflictType {
    TEACHER_BUSY,         // преподаватель уже ведёт другое занятие в это время
    GROUP_BUSY,           // у группы (потока) уже есть занятие в это время
    ROOM_BUSY,            // аудитория занята другим занятием
    TEACHER_UNAVAILABLE,  // преподаватель недоступен (teacher_unavailability)
    ROOM_UNAVAILABLE,     // аудитория недоступна (room_unavailability)
    NOT_STUDY_DAY,        // дата не учебная по календарю
    SLOT_DAY_MISMATCH,    // день недели слота не совпадает с днём по календарю (с учётом рабочей субботы)
    ROOM_CAPACITY,        // аудитория меньше, чем суммарная численность групп
    ROOM_TYPE,            // тип аудитории не подходит под требование нагрузки
    EQUIPMENT             // не хватает оборудования (жёсткий, если требование обязательное)
}