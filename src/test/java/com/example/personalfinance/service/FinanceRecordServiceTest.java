package com.example.personalfinance.service;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.mapper.FinanceRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinanceRecordServiceTest {

    private FinanceRecordMapper recordMapper;
    private CategoryMapper categoryMapper;
    private FinanceRecordService service;

    @BeforeEach
    void setUp() {
        recordMapper = mock(FinanceRecordMapper.class);
        categoryMapper = mock(CategoryMapper.class);
        service = new FinanceRecordService(
                recordMapper, categoryMapper);
    }

    // 测试正常新增账单
    @Test
    void testCreateRecord() {
        Category category = new Category();
        category.setType("EXPENSE");

        when(categoryMapper.findOwned(2L, 1L))
                .thenReturn(category);
        when(recordMapper.insert(any(FinanceRecord.class)))
                .thenReturn(1);

        service.create(1L, 2L, "EXPENSE", "30",
                "2026-12-28", "食堂午餐");

        ArgumentCaptor<FinanceRecord> captor =
                ArgumentCaptor.forClass(FinanceRecord.class);

        verify(recordMapper).insert(captor.capture());

        FinanceRecord record = captor.getValue();

        assertEquals(new BigDecimal("30.00"),
                record.getAmount());
        assertEquals(1L, record.getUserId());
        assertEquals("MANUAL", record.getSource());
    }

    // 测试收支类型与分类不一致
    @Test
    void testCategoryTypeMismatch() {
        Category category = new Category();
        category.setType("INCOME");

        when(categoryMapper.findOwned(2L, 1L))
                .thenReturn(category);

        assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, 2L,
                        "EXPENSE", "30",
                        "2026-12-28", ""));

        verify(recordMapper, never()).insert(any());
    }

    // 测试使用不属于当前用户的分类
    @Test
    void testUnauthorizedCategory() {
        when(categoryMapper.findOwned(2L, 1L))
                .thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, 2L,
                        "EXPENSE", "30",
                        "2026-12-28", ""));

        verify(recordMapper, never()).insert(any());
    }

    // 测试非法修改账单
    @Test
    void testUnauthorizedUpdate() {
        when(recordMapper.findOwnedForUpdate(5L, 1L))
                .thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, 5L, 2L,
                        "EXPENSE", "35",
                        "2026-12-28", ""));

        verify(recordMapper, never()).update(any());
    }

    // 测试非法删除账单
    @Test
    void testUnauthorizedDelete() {
        when(recordMapper.findOwnedForUpdate(5L, 1L))
                .thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> service.delete(1L, 5L));

        verify(recordMapper, never())
                .delete(anyLong(), anyLong());
    }
}