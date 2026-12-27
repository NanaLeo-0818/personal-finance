package com.example.personalfinance.config;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class SessionUser {
    private SessionUser() { }

    public static Long requireId(HttpSession session) {
        Object value = session.getAttribute("userId");
        if (value instanceof Long id && id > 0) return id;
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
    }
}
