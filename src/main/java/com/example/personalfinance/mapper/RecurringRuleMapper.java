package com.example.personalfinance.mapper;

import com.example.personalfinance.entity.RecurringRule;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface RecurringRuleMapper {
    @Select("SELECT q.id, q.user_id, q.category_id, c.name AS category_name, q.type, "
            + "q.amount, q.day_of_month, q.start_month, q.last_generated_month, q.remark, q.active "
            + "FROM recurring_rules q JOIN categories c ON c.id = q.category_id "
            + "WHERE q.user_id = #{userId} ORDER BY q.active DESC, q.id DESC")
    List<RecurringRule> findByUser(@Param("userId") Long userId);

    @Select("SELECT id, user_id, category_id, type, amount, day_of_month, start_month, "
            + "last_generated_month, remark, active FROM recurring_rules "
            + "WHERE user_id = #{userId} AND active = 1 AND start_month <= #{month} "
            + "AND (last_generated_month IS NULL OR last_generated_month < #{month}) FOR UPDATE")
    List<RecurringRule> findDueForUpdate(@Param("userId") Long userId,
                                          @Param("month") LocalDate month);

    @Select("SELECT id, user_id, category_id, type, amount, day_of_month, start_month, "
            + "last_generated_month, remark, active FROM recurring_rules "
            + "WHERE id = #{id} AND user_id = #{userId} FOR UPDATE")
    RecurringRule findOwnedForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    @Insert("INSERT INTO recurring_rules (user_id, category_id, type, amount, day_of_month, "
            + "start_month, remark, active) VALUES (#{userId}, #{categoryId}, #{type}, "
            + "#{amount}, #{dayOfMonth}, #{startMonth}, #{remark}, 1)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(RecurringRule rule);

    @Update("UPDATE recurring_rules SET last_generated_month = #{month} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int markGenerated(@Param("id") Long id, @Param("userId") Long userId,
                      @Param("month") LocalDate month);

    @Update("UPDATE recurring_rules SET active = #{active} WHERE id = #{id} AND user_id = #{userId}")
    int setActive(@Param("id") Long id, @Param("userId") Long userId,
                  @Param("active") boolean active);

    @Delete("DELETE FROM recurring_rules WHERE id = #{id} AND user_id = #{userId}")
    int delete(@Param("id") Long id, @Param("userId") Long userId);
}
