package com.lukxo.campusdate.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lukxo.campusdate.user.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户数据访问入口，基础 CRUD 复用 MyBatis-Plus。
 * 自定义复杂 SQL 写在 mapper/user/UserMapper.xml，XML 语句 id 与此接口的方法名对应。
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {
}
