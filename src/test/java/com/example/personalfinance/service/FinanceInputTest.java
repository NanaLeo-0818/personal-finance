package com.example.personalfinance.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class FinanceInputTest {

    // 测试合法金额
    @Test
    void testValidAmount() {
        assertEquals(new BigDecimal("30.00"),
                FinanceInput.amount("30"));
        assertEquals(new BigDecimal("12.35"),
                FinanceInput.amount("12.35"));
    }

    // 测试非法金额
    @Test
    void testInvalidAmount() {
        String[] amounts = {
                "-10", "0", "", "abc", "12.345"
        };

        for (String amount : amounts) {
            assertThrows(IllegalArgumentException.class,
                    () -> FinanceInput.amount(amount));
        }
    }

    // 测试金额的边界值
    @Test
    void testAmountBoundary() {
        assertEquals(new BigDecimal("0.01"),
                FinanceInput.amount("0.01"));

        assertEquals(new BigDecimal("9999999999.99"),
                FinanceInput.amount("9999999999.99"));

        assertThrows(IllegalArgumentException.class,
                () -> FinanceInput.amount("10000000000"));
    }

    // 测试收支类型
    @Test
    void testRecordType() {
        assertEquals("INCOME",
                FinanceInput.type("INCOME"));
        assertEquals("EXPENSE",
                FinanceInput.type("EXPENSE"));

        assertThrows(IllegalArgumentException.class,
                () -> FinanceInput.type("OTHER"));
    }

    // 测试非法日期
    @Test
    void testInvalidDate() {
        assertThrows(IllegalArgumentException.class,
                () -> FinanceInput.date("2026-02-30"));

        assertThrows(IllegalArgumentException.class,
                () -> FinanceInput.date(""));
    }
}