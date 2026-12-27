package com.example.personalfinance.mapper;

import com.example.personalfinance.entity.Category;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CategoryMapper {

    @Select("SELECT id, user_id, name, type FROM categories "
            + "WHERE user_id = #{userId} ORDER BY type, id DESC")
    List<Category> findByUserId(@Param("userId") Long userId);

    @Select("SELECT id, user_id, name, type FROM categories "
            + "WHERE id = #{id} AND user_id = #{userId}")
    Category findOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT id, user_id, name, type FROM categories "
            + "WHERE id = #{id} AND user_id = #{userId} FOR UPDATE")
    Category findByIdAndUserId(@Param("id") Long id,
                              @Param("userId") Long userId);

    @Insert("INSERT INTO categories (user_id, name, type) "
            + "VALUES (#{userId}, #{name}, #{type})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Category category);

    @Update("UPDATE categories SET name = #{name} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int updateName(@Param("id") Long id,
                   @Param("userId") Long userId,
                   @Param("name") String name);

    @Delete("DELETE FROM categories WHERE id = #{id} AND user_id = #{userId}")
    int deleteByIdAndUserId(@Param("id") Long id,
                            @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM information_schema.TABLES "
            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'records'")
    int recordsTableExists();

    @Select("SELECT COUNT(*) "
            + "FROM information_schema.KEY_COLUMN_USAGE k "
            + "JOIN information_schema.REFERENTIAL_CONSTRAINTS r "
            + "ON r.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA "
            + "AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME "
            + "AND r.TABLE_NAME = k.TABLE_NAME "
            + "WHERE k.TABLE_SCHEMA = DATABASE() "
            + "AND k.TABLE_NAME = 'records' "
            + "AND k.COLUMN_NAME = 'category_id' "
            + "AND k.REFERENCED_TABLE_SCHEMA = DATABASE() "
            + "AND k.REFERENCED_TABLE_NAME = 'categories' "
            + "AND k.REFERENCED_COLUMN_NAME = 'id' "
            + "AND r.DELETE_RULE IN ('RESTRICT', 'NO ACTION')")
    int hasRestrictRecordForeignKey();
}
