package com.andi.SchedulePlanning.solver.model;

/**
 * Аудитория в задаче.
 *
 * @param index         номер аудитории (позиция в Problem.rooms)
 * @param id            идентификатор в БД
 * @param stationaryQty стационарное оборудование: количество по номеру оборудования
 */
public record RoomInfo(int index, int id, String label, int capacity, int roomTypeId, int[] stationaryQty) {
}