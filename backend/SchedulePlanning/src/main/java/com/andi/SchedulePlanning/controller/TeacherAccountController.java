package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.exception.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** NEW: привязка учётной записи к карточке преподавателя планировщиком. */
@RestController
@RequestMapping("/api/teacher-accounts")
@RequiredArgsConstructor
public class TeacherAccountController {
    public record TeacherAccount(String login, String fullName, int teacherId) {}
    public record Binding(int teacherId) {}

    private final JdbcTemplate db;

    @GetMapping
    public List<TeacherAccount> list() {
        return db.query("""
                select login, full_name, teacher_id from schedule_account
                where role = 'teacher' order by full_name, login
                """, (rs, row) -> new TeacherAccount(rs.getString(1), rs.getString(2), rs.getInt(3)));
    }

    @PutMapping("/{login}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void bind(@PathVariable String login, @RequestBody Binding target) {
        db.execute("lock table schedule_account in share row exclusive mode");
        if (!Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from teacher where id = ?)",
                Boolean.class, target.teacherId()))) {
            throw new BusinessRuleException("Карточка преподавателя не найдена", HttpStatus.NOT_FOUND);
        }
        if (Boolean.TRUE.equals(db.queryForObject("""
                select exists(select 1 from schedule_account where teacher_id = ? and login <> ?)
                """, Boolean.class, target.teacherId(), login))) {
            throw new BusinessRuleException("К этой карточке уже привязана другая учётная запись");
        }
        if (db.update("update schedule_account set teacher_id = ? where login = ? and role = 'teacher'",
                target.teacherId(), login) == 0) {
            throw new BusinessRuleException("Учётная запись преподавателя не найдена", HttpStatus.NOT_FOUND);
        }
    }
}
