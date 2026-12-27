package com.example.personalfinance.service;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.mapper.CategoryMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

final class FinanceInput {
    private FinanceInput() { }

    static Long id(Long value) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("编号无效，请刷新页面重试");
        }
        return value;
    }

    static String type(String value) {
        if (!"INCOME".equals(value) && !"EXPENSE".equals(value)) {
            throw new IllegalArgumentException("请选择正确的收支类型");
        }
        return value;
    }

    static Category category(CategoryMapper mapper, Long userId, Long categoryId,
                             String type) {
        Category category = mapper.findOwned(id(categoryId), id(userId));
        if (category == null || !category.getType().equals(type)) {
            throw new IllegalArgumentException("分类不存在，或与收支类型不匹配");
        }
        return category;
    }

    static BigDecimal amount(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (!text.matches("(?:0|[1-9][0-9]{0,9})(?:\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("金额需大于0，最多10位整数和2位小数");
        }
        BigDecimal amount = new BigDecimal(text).setScale(2);
        if (amount.signum() <= 0 || amount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("金额需大于0，且不超过9999999999.99");
        }
        return amount;
    }

    static YearMonth month(String raw) {
        try {
            return raw == null || raw.isBlank() ? YearMonth.now() : YearMonth.parse(raw);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("月份格式应为 YYYY-MM");
        }
    }

    static LocalDate date(String raw) {
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("请选择有效日期");
        }
    }

    static String remark(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (value.length() > 255) {
            throw new IllegalArgumentException("备注最多255个字符");
        }
        return value;
    }
}
