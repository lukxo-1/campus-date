package com.lukxo.campusdate.config.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ServiceProbeMapper {

    @Select("SELECT DATABASE()")
    String selectCurrentDatabase();
}
