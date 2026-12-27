package com.example.personalfinance.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
import java.util.UUID;

public class LoginInterceptor implements HandlerInterceptor {

    private static final Set<String> SAFE_METHODS =
            Set.of("GET", "HEAD", "OPTIONS");

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        response.setHeader("Cache-Control", "no-store");

        HttpSession session = request.getSession();
        String csrfToken = (String) session.getAttribute("csrfToken");

        if (csrfToken == null) {
            csrfToken = UUID.randomUUID().toString();
            session.setAttribute("csrfToken", csrfToken);
        }

        String path = request.getServletPath();
        if (path == null || path.isEmpty()) {
            path = request.getRequestURI().substring(request.getContextPath().length());
        }
        boolean publicPage =
                "/login".equals(path) || "/register".equals(path);

        if (!publicPage
                && !(session.getAttribute("userId") instanceof Long)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        if (!SAFE_METHODS.contains(request.getMethod())) {
            String submittedToken = request.getParameter("_csrf");

            if (submittedToken == null
                    || !MessageDigest.isEqual(
                    csrfToken.getBytes(StandardCharsets.UTF_8),
                    submittedToken.getBytes(StandardCharsets.UTF_8))) {

                response.setStatus(403);
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write(
                        "页面校验失败，请重新打开页面后重试。");
                return false;
            }
        }

        return true;
    }
}
