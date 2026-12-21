package com.andi.SchedulePlanning.service;

import com.andi.SchedulePlanning.dto.CalendarDayDto;
import com.andi.SchedulePlanning.entity.CalendarDay;
import com.andi.SchedulePlanning.entity.enums.PeriodType;
import com.andi.SchedulePlanning.exception.BusinessRuleException;
import com.andi.SchedulePlanning.exception.NotFoundException;
import com.andi.SchedulePlanning.repository.CalendarDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CalendarService {

    private final CalendarDayRepository repository;

    /** from и to не указаны: весь календарь; иначе нужны обе границы (включительно). */
    public List<CalendarDayDto> findAll(LocalDate from, LocalDate to) {
        List<CalendarDay> days;
        if (from == null && to == null) {
            days = repository.findAllByOrderByDateAsc();
        } else if (from != null && to != null) {
            if (to.isBefore(from)) {
                throw new BusinessRuleException("Конец периода раньше его начала", HttpStatus.BAD_REQUEST);
            }
            days = repository.findAllByDateBetweenOrderByDateAsc(from, to);
        } else {
            throw new BusinessRuleException("Укажите обе границы периода: from и to", HttpStatus.BAD_REQUEST);
        }
        return days.stream().map(CalendarDayDto::from).toList();
    }

    public CalendarDayDto get(LocalDate date) {
        return CalendarDayDto.from(getEntity(date));
    }

    public CalendarDay getEntity(LocalDate date) {
        return repository.findById(date)
                .orElseThrow(() -> new NotFoundException("В календаре нет даты " + date));
    }

    @Transactional
    public CalendarDayDto create(CalendarDayDto dto) {
        if (repository.existsById(dto.date())) {
            throw new BusinessRuleException("Дата " + dto.date() + " уже есть в календаре");
        }
        CalendarDay day = new CalendarDay();
        day.setDate(dto.date());
        apply(day, dto);
        return CalendarDayDto.from(repository.save(day));
    }

    /**
     * Изменение дня: например, объявить праздник или рабочую субботу.
     * Когда появится солвер, здесь будет запускаться оперативный пересчёт расписания.
     */
    @Transactional
    public CalendarDayDto update(LocalDate date, CalendarDayDto dto) {
        if (!date.equals(dto.date())) {
            throw new BusinessRuleException(
                    "Дата в адресе и в теле запроса не совпадает", HttpStatus.BAD_REQUEST);
        }
        CalendarDay day = getEntity(date);
        apply(day, dto);
        return CalendarDayDto.from(day);
    }

    @Transactional
    public void delete(LocalDate date) {
        repository.delete(getEntity(date));
        repository.flush();
    }

    /** Те же правила, что у CHECK-ограничений таблицы calendar_day, но с понятными сообщениями. */
    private void apply(CalendarDay day, CalendarDayDto dto) {
        if (dto.studyDay() && dto.nonStudyReason() != null) {
            throw new BusinessRuleException(
                    "У учебного дня не может быть причины нерабочего дня", HttpStatus.BAD_REQUEST);
        }
        if (!dto.studyDay() && dto.nonStudyReason() == null) {
            throw new BusinessRuleException(
                    "Для нерабочего дня укажите причину: выходной, праздник, каникулы или другое",
                    HttpStatus.BAD_REQUEST);
        }
        if (dto.worksAsDay() != null && !dto.studyDay()) {
            throw new BusinessRuleException(
                    "Замена дня недели (worksAsDay) возможна только для учебного дня", HttpStatus.BAD_REQUEST);
        }
        day.setStudyDay(dto.studyDay());
        day.setNonStudyReason(dto.nonStudyReason());
        day.setWeekType(dto.weekType());
        day.setPeriodType(dto.periodType() != null ? dto.periodType() : PeriodType.SEMESTER);
        day.setWorksAsDay(dto.worksAsDay());
        day.setNote(dto.note());
    }
}