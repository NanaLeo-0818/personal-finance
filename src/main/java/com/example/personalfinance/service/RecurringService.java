package com.example.personalfinance.service;

import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.entity.RecurringRule;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.mapper.FinanceRecordMapper;
import com.example.personalfinance.mapper.RecurringRuleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class RecurringService {
    private final RecurringRuleMapper ruleMapper;
    private final FinanceRecordMapper recordMapper;
    private final CategoryMapper categoryMapper;

    public RecurringService(RecurringRuleMapper ruleMapper, FinanceRecordMapper recordMapper,
                            CategoryMapper categoryMapper) {
        this.ruleMapper = ruleMapper;
        this.recordMapper = recordMapper;
        this.categoryMapper = categoryMapper;
    }

    public List<RecurringRule> list(Long userId) {
        return ruleMapper.findByUser(FinanceInput.id(userId));
    }

    public void create(Long userId, Long categoryId, String type, String amount,
                       Integer dayOfMonth, String startMonth, String remark) {
        FinanceInput.id(userId);
        FinanceInput.type(type);
        FinanceInput.category(categoryMapper, userId, categoryId, type);
        if (dayOfMonth == null || dayOfMonth < 1 || dayOfMonth > 31) {
            throw new IllegalArgumentException("每月日期应在1～31之间");
        }
        RecurringRule rule = new RecurringRule();
        rule.setUserId(userId);
        rule.setCategoryId(categoryId);
        rule.setType(type);
        rule.setAmount(FinanceInput.amount(amount));
        rule.setDayOfMonth(dayOfMonth);
        rule.setStartMonth(FinanceInput.month(startMonth).atDay(1));
        rule.setRemark(FinanceInput.remark(remark));
        if (ruleMapper.insert(rule) != 1) throw new IllegalStateException("固定收支保存失败");
    }

    @Transactional
    public int generateDue(Long userId, LocalDate today) {
        FinanceInput.id(userId);
        YearMonth month = YearMonth.from(today);
        int count = 0;
        for (RecurringRule rule : ruleMapper.findDueForUpdate(userId, month.atDay(1))) {
            LocalDate dueDate = month.atDay(Math.min(rule.getDayOfMonth(), month.lengthOfMonth()));
            if (dueDate.isAfter(today)) continue;

            FinanceRecord record = new FinanceRecord();
            record.setUserId(userId);
            record.setCategoryId(rule.getCategoryId());
            record.setType(rule.getType());
            record.setAmount(rule.getAmount());
            record.setRecordDate(dueDate);
            record.setRemark(rule.getRemark());
            record.setSource("RECURRING");
            if (recordMapper.insert(record) != 1
                    || ruleMapper.markGenerated(rule.getId(), userId, month.atDay(1)) != 1) {
                throw new IllegalStateException("固定收支生成失败");
            }
            count++;
        }
        return count;
    }

    @Transactional
    public void toggle(Long userId, Long id) {
        RecurringRule rule = ruleMapper.findOwnedForUpdate(FinanceInput.id(id), FinanceInput.id(userId));
        if (rule == null) throw new IllegalArgumentException("固定收支不存在或无权操作");
        if (ruleMapper.setActive(id, userId, !Boolean.TRUE.equals(rule.getActive())) != 1) {
            throw new IllegalStateException("固定收支状态保存失败");
        }
    }

    @Transactional
    public void delete(Long userId, Long id) {
        RecurringRule rule = ruleMapper.findOwnedForUpdate(FinanceInput.id(id), FinanceInput.id(userId));
        if (rule == null) throw new IllegalArgumentException("固定收支不存在或无权操作");
        if (ruleMapper.delete(id, userId) != 1) {
            throw new IllegalStateException("固定收支删除失败");
        }
    }
}
