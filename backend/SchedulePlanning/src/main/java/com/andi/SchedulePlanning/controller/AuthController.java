package com.andi.SchedulePlanning.controller;

import com.andi.SchedulePlanning.auth.Accounts;
import com.andi.SchedulePlanning.auth.ApiSessionFilter;
import com.andi.SchedulePlanning.dto.LessonDto;
import com.andi.SchedulePlanning.dto.SolverRunDto;
import com.andi.SchedulePlanning.dto.WorkloadDto;
import com.andi.SchedulePlanning.repository.SolverRunRepository;
import com.andi.SchedulePlanning.service.LessonService;
import com.andi.SchedulePlanning.service.SolverRunService;
import com.andi.SchedulePlanning.service.WorkloadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** NEW: вход, регистрация и опубликованное расписание текущего пользователя. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    public record Login(@NotBlank @Size(max=40) String login, @NotBlank @Size(max=72) String password,
                        @NotBlank String role) {}
    public record Registration(@NotBlank @Size(max=255) String name, @NotBlank @Size(max=40) String login,
                               @NotBlank @Size(max=72) String password, @NotBlank String role,
                               @NotBlank @Size(max=500) String subjects) {}

    private final Accounts accounts;
    private final SolverRunRepository runs;
    private final SolverRunService runService;
    private final LessonService lessons;
    private final WorkloadService workloads;

    @GetMapping("/csrf")
    public Map<String, String> csrf(HttpSession session) {
        synchronized (session) {
            String token = (String) session.getAttribute(ApiSessionFilter.CSRF);
            if (token == null) {
                token = UUID.randomUUID().toString();
                session.setAttribute(ApiSessionFilter.CSRF, token);
            }
            return Map.of("token", token);
        }
    }

    @PostMapping("/login")
    public Accounts.Profile login(@RequestBody @Valid Login input, HttpServletRequest request) {
        Accounts.Profile user = accounts.authenticate(input.login(), input.password(), input.role());
        request.changeSessionId();
        HttpSession session = request.getSession();
        session.setAttribute(ApiSessionFilter.PROFILE, user);
        session.removeAttribute(ApiSessionFilter.CSRF);
        return user;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@RequestBody @Valid Registration input) {
        accounts.register(input.name(), input.login(), input.password(), input.role(), input.subjects());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpSession session) { session.invalidate(); }

    @GetMapping("/me")
    public Accounts.Profile me(HttpSession session) {
        // NEW: планировщик может перепривязать аккаунт во время сеанса.
        Accounts.Profile cached = (Accounts.Profile) session.getAttribute(ApiSessionFilter.PROFILE);
        return accounts.currentProfile(cached.login());
    }

    @GetMapping("/runs")
    public List<SolverRunDto> published() {
        return runs.findByApprovedTrue().map(run -> List.of(runService.get(run.getId()))).orElseGet(List::of);
    }

    @GetMapping("/workloads")
    public List<WorkloadDto> myWorkloads(HttpSession session) {
        return workloads.findAll(me(session).teacherId(), null);
    }

    @GetMapping("/lessons")
    public List<LessonDto> myLessons(HttpSession session, @RequestParam LocalDate from, @RequestParam LocalDate to) {
        int teacherId = me(session).teacherId();
        return runs.findByApprovedTrue()
                .map(run -> lessons.findAll(run.getId(), from, to, teacherId, null, null))
                .orElseGet(List::of);
    }
}
