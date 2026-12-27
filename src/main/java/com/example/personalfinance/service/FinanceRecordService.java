package com.example.personalfinance.service;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.mapper.FinanceRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;

@Service
public class FinanceRecordService {
    private final FinanceRecordMapper recordMapper;
    private final CategoryMapper categoryMapper;

    public FinanceRecordService(FinanceRecordMapper recordMapper, CategoryMapper categoryMapper) {
        this.recordMapper = recordMapper;
        this.categoryMapper = categoryMapper;
    }

    public List<FinanceRecord> list(Long userId, YearMonth month, String type, Long categoryId) {
        FinanceInput.id(userId);
        if (type != null && !type.isBlank()) FinanceInput.type(type);
        else type = null;
        if (categoryId != null) {
            Category category = categoryMapper.findOwned(FinanceInput.id(categoryId), userId);
            if (category == null || (type != null && !type.equals(category.getType()))) {
                throw new IllegalArgumentException("分类不存在，或与收支类型不匹配");
            }
        }
        return recordMapper.findFiltered(userId, month.atDay(1), month.plusMonths(1).atDay(1),
                type, categoryId);
    }

    public List<FinanceRecord> listMonth(Long userId, YearMonth month) {
        FinanceInput.id(userId);
        return recordMapper.findByMonth(userId, month.atDay(1), month.plusMonths(1).atDay(1));
    }

    public FinanceRecord findOwned(Long userId, Long id) {
        FinanceInput.id(userId);
        FinanceRecord record = recordMapper.findOwned(FinanceInput.id(id), userId);
        if (record == null) throw new IllegalArgumentException("账单不存在或无权操作");
        return record;
    }

    @Transactional
    public void create(Long userId, Long categoryId, String type, String amount,
                       String date, String remark) {
        FinanceRecord record = validated(userId, categoryId, type, amount, date, remark);
        record.setSource("MANUAL");
        if (recordMapper.insert(record) != 1) throw new IllegalStateException("账单保存失败");
    }

    @Transactional
    public void update(Long userId, Long id, Long categoryId, String type, String amount,
                       String date, String remark) {
        FinanceRecord existing = recordMapper.findOwnedForUpdate(FinanceInput.id(id), FinanceInput.id(userId));
        if (existing == null) throw new IllegalArgumentException("账单不存在或无权操作");
        FinanceRecord record = validated(userId, categoryId, type, amount, date, remark);
        record.setId(id);
        if (recordMapper.update(record) != 1) throw new IllegalStateException("账单保存失败");
    }

    @Transactional
    public void delete(Long userId, Long id) {
        FinanceRecord existing = recordMapper.findOwnedForUpdate(FinanceInput.id(id), FinanceInput.id(userId));
        if (existing == null) throw new IllegalArgumentException("账单不存在或无权操作");
        if (recordMapper.delete(id, userId) != 1) throw new IllegalStateException("账单删除失败");
    }

    private FinanceRecord validated(Long userId, Long categoryId, String type, String amount,
                                    String date, String remark) {
        FinanceInput.id(userId);
        FinanceInput.type(type);
        FinanceInput.category(categoryMapper, userId, categoryId, type);
        FinanceRecord record = new FinanceRecord();
        record.setUserId(userId);
        record.setCategoryId(categoryId);
        record.setType(type);
        record.setAmount(FinanceInput.amount(amount));
        record.setRecordDate(FinanceInput.date(date));
        record.setRemark(FinanceInput.remark(remark));
        return record;
    }
}
