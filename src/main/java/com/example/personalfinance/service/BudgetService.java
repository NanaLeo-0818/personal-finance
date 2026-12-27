package com.example.personalfinance.service;

import com.example.personalfinance.entity.Budget;
import com.example.personalfinance.entity.Category;
import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.mapper.BudgetMapper;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.mapper.FinanceRecordMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BudgetService {
    private final BudgetMapper budgetMapper;
    private final CategoryMapper categoryMapper;
    private final FinanceRecordMapper recordMapper;

    public BudgetService(BudgetMapper budgetMapper, CategoryMapper categoryMapper,
                         FinanceRecordMapper recordMapper) {
        this.budgetMapper = budgetMapper;
        this.categoryMapper = categoryMapper;
        this.recordMapper = recordMapper;
    }

    public List<BudgetProgress> listProgress(Long userId, YearMonth month) {
        FinanceInput.id(userId);
        Map<Long, String> names = new HashMap<>();
        for (Category category : categoryMapper.findByUserId(userId)) {
            names.put(category.getId(), category.getName());
        }
        Map<Long, BigDecimal> spent = new HashMap<>();
        for (FinanceRecord record : recordMapper.findByMonth(userId, month.atDay(1),
                month.plusMonths(1).atDay(1))) {
            if ("EXPENSE".equals(record.getType())) {
                spent.merge(record.getCategoryId(), record.getAmount(), BigDecimal::add);
            }
        }
        List<BudgetProgress> result = new ArrayList<>();
        for (Budget budget : budgetMapper.findByMonth(userId, month.atDay(1))) {
            BigDecimal used = spent.getOrDefault(budget.getCategoryId(), BigDecimal.ZERO);
            int percent = used.compareTo(budget.getAmount()) >= 0 ? 100 :
                    used.multiply(new BigDecimal("100"))
                            .divide(budget.getAmount(), 0, RoundingMode.DOWN).intValue();
            result.add(new BudgetProgress(budget.getId(),
                    names.getOrDefault(budget.getCategoryId(), "已删除分类"),
                    budget.getAmount(), used, percent,
                    used.compareTo(budget.getAmount()) > 0 ? "已超支" :
                            percent >= 80 ? "接近或达到预算" : "正常"));
        }
        return result;
    }

    public void save(Long userId, Long categoryId, String month, String amount) {
        FinanceInput.id(userId);
        FinanceInput.category(categoryMapper, userId, categoryId, "EXPENSE");
        budgetMapper.upsert(userId, categoryId, FinanceInput.month(month).atDay(1),
                FinanceInput.amount(amount));
    }

    public void delete(Long userId, Long id) {
        FinanceInput.id(userId);
        if (budgetMapper.delete(FinanceInput.id(id), userId) != 1) {
            throw new IllegalArgumentException("预算不存在或无权操作");
        }
    }

    public static class BudgetProgress {
        private final Long id;
        private final String categoryName;
        private final BigDecimal amount;
        private final BigDecimal spent;
        private final int percent;
        private final String status;

        public BudgetProgress(Long id, String categoryName, BigDecimal amount,
                              BigDecimal spent, int percent, String status) {
            this.id = id;
            this.categoryName = categoryName;
            this.amount = amount;
            this.spent = spent;
            this.percent = percent;
            this.status = status;
        }
        public Long getId() { return id; }
        public String getCategoryName() { return categoryName; }
        public BigDecimal getAmount() { return amount; }
        public BigDecimal getSpent() { return spent; }
        public int getPercent() { return percent; }
        public String getStatus() { return status; }
    }
}
