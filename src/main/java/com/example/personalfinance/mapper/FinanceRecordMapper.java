package com.example.personalfinance.mapper;

import com.example.personalfinance.entity.FinanceRecord;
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
public interface FinanceRecordMapper {
    @Select({"<script>",
            "SELECT r.id, r.user_id, r.category_id, c.name AS category_name,",
            "r.type, r.amount, r.record_date, r.remark, r.source",
            "FROM records r JOIN categories c ON c.id = r.category_id",
            "WHERE r.user_id = #{userId} AND r.record_date &gt;= #{start}",
            "AND r.record_date &lt; #{end}",
            "<if test='type != null'>AND r.type = #{type}</if>",
            "<if test='categoryId != null'>AND r.category_id = #{categoryId}</if>",
            "ORDER BY r.record_date DESC, r.id DESC",
            "</script>"})
    List<FinanceRecord> findFiltered(@Param("userId") Long userId,
                                     @Param("start") LocalDate start,
                                     @Param("end") LocalDate end,
                                     @Param("type") String type,
                                     @Param("categoryId") Long categoryId);

    @Select("SELECT r.id, r.user_id, r.category_id, c.name AS category_name, "
            + "r.type, r.amount, r.record_date, r.remark, r.source "
            + "FROM records r JOIN categories c ON c.id = r.category_id "
            + "WHERE r.user_id = #{userId} AND r.record_date >= #{start} "
            + "AND r.record_date < #{end} ORDER BY r.record_date DESC, r.id DESC")
    List<FinanceRecord> findByMonth(@Param("userId") Long userId,
                                    @Param("start") LocalDate start,
                                    @Param("end") LocalDate end);

    @Select("SELECT id, user_id, category_id, type, amount, record_date, remark, source "
            + "FROM records WHERE id = #{id} AND user_id = #{userId} FOR UPDATE")
    FinanceRecord findOwnedForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT id, user_id, category_id, type, amount, record_date, remark, source "
            + "FROM records WHERE id = #{id} AND user_id = #{userId}")
    FinanceRecord findOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Insert("INSERT INTO records (user_id, category_id, type, amount, record_date, remark, source) "
            + "VALUES (#{userId}, #{categoryId}, #{type}, #{amount}, #{recordDate}, #{remark}, #{source})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(FinanceRecord record);

    @Update("UPDATE records SET category_id = #{categoryId}, type = #{type}, "
            + "amount = #{amount}, record_date = #{recordDate}, remark = #{remark} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int update(FinanceRecord record);

    @Delete("DELETE FROM records WHERE id = #{id} AND user_id = #{userId}")
    int delete(@Param("id") Long id, @Param("userId") Long userId);
}
