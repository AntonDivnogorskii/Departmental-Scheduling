package com.andi.SchedulePlanning.entity;

import com.andi.SchedulePlanning.entity.enums.NonStudyReason;
import com.andi.SchedulePlanning.entity.enums.PeriodType;
import com.andi.SchedulePlanning.entity.enums.WeekType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

/** Одна дата календаря семестра. Первичный ключ: сама дата. */
@Entity
@Table(name = "calendar_day")
@Getter @Setter @NoArgsConstructor
public class CalendarDay {

    @Id
    @Column(name = "day_date")
    private LocalDate date;

    @Column(name = "is_study_day", nullable = false)
    private boolean studyDay;

    @Convert(converter = NonStudyReason.DbConverter.class)
    @Column(name = "non_study_reason")
    private NonStudyReason nonStudyReason;

    @Convert(converter = WeekType.DbConverter.class)
    @Column(name = "week_type", nullable = false)
    private WeekType weekType;

    @Convert(converter = PeriodType.DbConverter.class)
    @Column(name = "period_type", nullable = false)
    private PeriodType periodType = PeriodType.SEMESTER;

    /** Для рабочей субботы: на какой день недели (1-5) она похожа. null: обычный день. */
    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "works_as_day")
    private Integer worksAsDay;

    @Column(name = "note")
    private String note;

    /** День недели, по которому в этот день идут пары (1-6). */
    public int effectiveDayOfWeek() {
        return worksAsDay != null ? worksAsDay : date.getDayOfWeek().getValue();
    }
}
