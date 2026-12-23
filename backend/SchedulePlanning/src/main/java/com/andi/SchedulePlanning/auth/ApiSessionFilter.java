package com.andi.SchedulePlanning.auth;

import jakarta.servlet.FilterChain;
import com.andi.SchedulePlanning.repository.SolverRunRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Set;

/** NEW: проверка сеанса, CSRF и права на операции API. */
@Component
public class ApiSessionFilter extends OncePerRequestFilter {
    public static final String PROFILE = "schedule.profile";
    public static final String CSRF = "schedule.csrf";
    private static final Set<String> TEACHER_READ = Set.of(
            "groups", "disciplines", "rooms", "lesson-types", "time-slots", "calendar",
            "auth/me", "auth/lessons", "auth/workloads", "auth/runs");
    private static final Set<String> PLANNER_WRITE = Set.of(
            "buildings", "calendar", "disciplines", "equipment", "groups", "lesson-types", "lessons",
            "room-types", "rooms", "solver-runs", "teachers", "time-slots",
            "room-unavailabilities", "teacher-unavailabilities");

    private final SolverRunRepository runs;

    public ApiSessionFilter(SolverRunRepository runs) { this.runs = runs; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        String method = request.getMethod();
        if (!path.startsWith("/api/") || "OPTIONS".equals(method)) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("Cache-Control", "no-store");
        boolean read = "GET".equals(method) || "HEAD".equals(method);
        HttpSession session = request.getSession(false);
        if (!read) {
            Object token = session == null ? null : session.getAttribute(CSRF);
            if (token == null || !token.equals(request.getHeader("X-CSRF-Token"))) {
                response.sendError(403);
                return;
            }
        }
        if ((read && path.equals("/api/auth/csrf")) || ("POST".equals(method)
                && (path.equals("/api/auth/login") || path.equals("/api/auth/register")))) {
            chain.doFilter(request, response);
            return;
        }
        Accounts.Profile profile = session == null ? null : (Accounts.Profile) session.getAttribute(PROFILE);
        if (profile == null) {
            response.sendError(401);
            return;
        }
        String resource = path.substring(5);
        String root = resource.split("/", 2)[0];
        boolean allowed = switch (profile.role()) {
            case "planner" -> read || "teacher-accounts".equals(root) || PLANNER_WRITE.contains(root); // NEW
            case "dispatcher" -> read ? dispatcherRead(request, resource, root) : "workloads".equals(root);
            case "teacher" -> read && TEACHER_READ.contains(resource);
            default -> false;
        };
        if (allowed || ("POST".equals(method) && path.equals("/api/auth/logout"))) chain.doFilter(request, response);
        else response.sendError(403);
    }

    private boolean dispatcherRead(HttpServletRequest request, String resource, String root) {
        if ("solver-runs".equals(root) || "teacher-accounts".equals(root)) return false;
        if (!"lessons".equals(root)) return true;
        return "lessons".equals(resource) && runs.findByApprovedTrue()
                .map(run -> run.getId().toString().equals(request.getParameter("runId"))).orElse(false);
    }
}
