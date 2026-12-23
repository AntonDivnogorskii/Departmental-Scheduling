package com.andi.SchedulePlanning.auth;

import com.andi.SchedulePlanning.exception.BusinessRuleException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** NEW: учётные записи и связь с преподавателями. */
@Service
public class Accounts implements ApplicationRunner {
    public record Profile(String name, String login, String role, int teacherId, String subjects) {}
    private record Account(Profile profile, String passwordHash) {}
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(12);
    private final String fallbackHash = passwords.encode(java.util.UUID.randomUUID().toString());

    public Accounts(JdbcTemplate db) { this.db = db; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seed("planirovshik", "planner", "Новожилова Инна Васильевна", "Новожилова И. В.");
        seed("dispetcher", "dispatcher", "Ершова Ольга Владимировна", "Ершова О. В.");
        seed("kornienko", "teacher", "Корниенко И. Г.", "Корниенко И. Г.");
        seed("plonskii", "teacher", "Плонский В. Ю.", "Плонский В. Ю.");
    }

    private void seed(String login, String role, String fullName, String catalogName) {
        if (find(login) != null) return;
        List<Integer> ids = db.queryForList(
                "select id from teacher where full_name in (?, ?) order by id", Integer.class, fullName, catalogName);
        if (ids.size() > 1) throw new IllegalStateException("Дубли преподавателя: " + fullName);
        int teacherId = ids.isEmpty() ? createTeacher(fullName) : ids.getFirst();
        insert(new Profile(fullName, login, role, teacherId, ""), login);
    }

    @Transactional
    public void register(String name, String login, String password, String role, String subjects) {
        if (!"teacher".equals(role)) throw new BusinessRuleException("Регистрация доступна преподавателям", HttpStatus.FORBIDDEN);
        login = normalize(login);
        if (!login.matches("[a-z0-9._-]{3,40}") || !validPassword(password) || password.length() < 8) {
            throw new BusinessRuleException("Введите логин из 3–40 латинских символов и пароль от 8 символов (до 72 байт)", HttpStatus.BAD_REQUEST);
        }
        // Самостоятельная регистрация не присваивает чужой существующий профиль.
        db.execute("lock table teacher in share row exclusive mode");
        if (Boolean.TRUE.equals(db.queryForObject(
                "select exists(select 1 from teacher where lower(full_name) = lower(?))", Boolean.class, name.strip()))) {
            throw new BusinessRuleException("Преподаватель с таким ФИО уже есть в справочнике. Обратитесь к планировщику");
        }
        if (find(login) != null) throw new BusinessRuleException("Логин уже занят");
        insert(new Profile(name.strip(), login, "teacher", createTeacher(name.strip()), subjects.strip()), password);
    }

    public Profile authenticate(String login, String password, String role) {
        if (!validPassword(password) || !Set.of("planner", "dispatcher", "teacher").contains(role)) {
            throw invalidLogin();
        }
        Account account = find(normalize(login));
        boolean valid = passwords.matches(password, account == null ? fallbackHash : account.passwordHash());
        if (!valid || account == null || !account.profile().role().equals(role)) throw invalidLogin();
        return account.profile();
    }

    /** NEW: берём текущую привязку даже в уже открытой сессии. */
    public Profile currentProfile(String login) {
        Account account = find(login);
        if (account == null) throw invalidLogin();
        return account.profile();
    }

    private Account find(String login) {
        return db.query("select login, password_hash, role, full_name, teacher_id, subjects from schedule_account where login = ?",
                (rs, row) -> new Account(new Profile(rs.getString("full_name"), rs.getString("login"),
                        rs.getString("role"), rs.getInt("teacher_id"), rs.getString("subjects")), rs.getString("password_hash")),
                login).stream().findFirst().orElse(null);
    }

    private int createTeacher(String name) {
        return db.queryForObject("insert into teacher(full_name) values (?) returning id", Integer.class, name);
    }

    private void insert(Profile profile, String password) {
        int added = db.update("""
                insert into schedule_account(login, password_hash, role, full_name, teacher_id, subjects)
                values (?, ?, ?, ?, ?, ?) on conflict (login) do nothing
                """, profile.login(), passwords.encode(password), profile.role(), profile.name(), profile.teacherId(), profile.subjects());
        if (added == 0) throw new BusinessRuleException("Логин уже занят");
    }

    private static String normalize(String login) { return login.strip().toLowerCase(Locale.ROOT); }

    private static boolean validPassword(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    private static BusinessRuleException invalidLogin() {
        return new BusinessRuleException("Неверный логин, пароль или роль", HttpStatus.UNAUTHORIZED);
    }
}
