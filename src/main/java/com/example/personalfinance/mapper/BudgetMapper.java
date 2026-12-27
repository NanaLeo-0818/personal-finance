package com.example.personalfinance.mapper;

import com.example.personalfinance.entity.Budget;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface BudgetMapper {
    @Select("SELECT id, user_id, category_id, budget_month, amount FROM budgets "
            + "WHERE user_id = #{userId} AND budget_month = #{month} ORDER BY id")
    List<Budget> findByMonth(@Param("userId") Long userId, @Param("month") LocalDate month);

    @Insert("INSERT INTO budgets (user_id, category_id, budget_month, amount) "
            + "VALUES (#{userId}, #{categoryId}, #{month}, #{amount}) "
            + "ON DUPLICATE KEY UPDATE amount = #{amount}")
    int upsert(@Param("userId") Long userId, @Param("categoryId") Long categoryId,
               @Param("month") LocalDate month, @Param("amount") BigDecimal amount);

    @Delete("DELETE FROM budgets WHERE id = #{id} AND user_id = #{userId}")
    int delete(@Param("id") Long id, @Param("userId") Long userId);
}
