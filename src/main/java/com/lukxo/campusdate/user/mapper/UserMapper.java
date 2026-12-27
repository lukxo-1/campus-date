package com.lukxo.campusdate.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lukxo.campusdate.user.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;

/** 用户数据访问入口，仅操作 Entity，不接收请求 DTO 或返回接口 VO。 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {
}
