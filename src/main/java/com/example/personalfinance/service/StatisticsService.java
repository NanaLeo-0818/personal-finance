package com.example.personalfinance.service;

import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.mapper.FinanceRecordMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatisticsService {
    private final FinanceRecordMapper recordMapper;

    public StatisticsService(FinanceRecordMapper recordMapper) {
        this.recordMapper = recordMapper;
    }

    public Dashboard dashboard(Long userId, YearMonth month) {
        FinanceInput.id(userId);
        List<FinanceRecord> current = records(userId, month);
        List<FinanceRecord> previous = records(userId, month.minusMonths(1));
        BigDecimal income = total(current, "INCOME");
        BigDecimal expense = total(current, "EXPENSE");
        BigDecimal previousIncome = total(previous, "INCOME");
        BigDecimal previousExpense = total(previous, "EXPENSE");

        List<String> days = new ArrayList<>();
        List<BigDecimal> dailyIncome = new ArrayList<>();
        List<BigDecimal> dailyExpense = new ArrayList<>();
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            days.add(day + "日");
            dailyIncome.add(BigDecimal.ZERO);
            dailyExpense.add(BigDecimal.ZERO);
        }

        Map<String, BigDecimal> categoryAmounts = new LinkedHashMap<>();
        for (FinanceRecord record : current) {
            int index = record.getRecordDate().getDayOfMonth() - 1;
            if ("INCOME".equals(record.getType())) {
                dailyIncome.set(index, dailyIncome.get(index).add(record.getAmount()));
            } else {
                dailyExpense.set(index, dailyExpense.get(index).add(record.getAmount()));
                categoryAmounts.merge(record.getCategoryName(), record.getAmount(), BigDecimal::add);
            }
        }
        List<CategoryTotal> ranking = categoryAmounts.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .map(entry -> new CategoryTotal(entry.getKey(), entry.getValue()))
                .toList();

        return new Dashboard(income, expense, income.subtract(expense), previousIncome,
                previousExpense, income.subtract(previousIncome),
                expense.subtract(previousExpense), days, dailyIncome, dailyExpense, ranking);
    }

    private List<FinanceRecord> records(Long userId, YearMonth month) {
        return recordMapper.findByMonth(userId, month.atDay(1), month.plusMonths(1).atDay(1));
    }

    private static BigDecimal total(List<FinanceRecord> records, String type) {
        return records.stream().filter(record -> type.equals(record.getType()))
                .map(FinanceRecord::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record CategoryTotal(String name, BigDecimal amount) { }
    public record Dashboard(BigDecimal income, BigDecimal expense, BigDecimal balance,
                            BigDecimal previousIncome, BigDecimal previousExpense,
                            BigDecimal incomeDifference, BigDecimal expenseDifference,
                            List<String> days, List<BigDecimal> dailyIncome,
                            List<BigDecimal> dailyExpense, List<CategoryTotal> ranking) { }
}
