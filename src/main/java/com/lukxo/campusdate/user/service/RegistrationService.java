package com.lukxo.campusdate.user.service;

import com.lukxo.campusdate.common.exception.BusinessException;
import com.lukxo.campusdate.user.dto.UserRegisterDTO;
import com.lukxo.campusdate.user.vo.UserRegisterVO;

/** 学生注册业务契约，调用方依赖本接口，不依赖具体持久化与密码编码实现。 */
public interface RegistrationService {

    /**
     * 创建学生账号；调用方应先完成 DTO 的 Bean Validation。
     *
     * @param request 已通过格式和确认密码校验的注册输入
     * @return 不含密码与哈希的注册结果
     * @throws BusinessException 用户名或学号已占用时抛出；数据库唯一索引兜底处理并发竞争
     */
    UserRegisterVO register(UserRegisterDTO request);
}
