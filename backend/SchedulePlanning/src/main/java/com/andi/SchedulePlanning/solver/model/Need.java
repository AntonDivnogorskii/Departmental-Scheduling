package com.andi.SchedulePlanning.solver.model;

/**
 * Требование занятия к оборудованию.
 *
 * @param equipment номер оборудования (позиция в списке оборудования задачи)
 * @param required  true: обязательное (жёсткое), false: желательное (мягкое)
 */
public record Need(int equipment, int quantity, boolean required) {
}