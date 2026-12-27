package com.lukxo.campusdate.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户持久化实体，对应 app_user 表。
 *
 * <p>仅在持久化与业务处理内部使用，接口返回应转换为 VO，避免泄漏数据库字段。</p>
 */
@Getter
@Setter
@TableName("app_user")
public class UserEntity {

    /** 主键由 MyBatis-Plus 生成，数据库列不自增。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String username;
    /** 学号按字符串保存以保留前导零，数据库独立唯一索引保证一人一号。 */
    private String studentNo;

    /** BCrypt 哈希而非明文；JsonIgnore 是防止意外序列化的额外保护。 */
    @JsonIgnore
    private String passwordHash;

    /** 创建与修改时间由数据库默认值及 ON UPDATE 规则维护。 */
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
