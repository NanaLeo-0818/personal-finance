package com.example.personalfinance.config;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

public final class MonthSelection {
    private MonthSelection() { }

    public static YearMonth parse(String raw) {
        try {
            return raw == null || raw.isBlank() ? YearMonth.now() : YearMonth.parse(raw);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "月份格式应为 YYYY-MM");
        }
    }
}
