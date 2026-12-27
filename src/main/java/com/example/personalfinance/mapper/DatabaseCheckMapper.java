package com.example.personalfinance.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DatabaseCheckMapper {

    @Select("SELECT DATABASE()")
    String currentDatabase();
}