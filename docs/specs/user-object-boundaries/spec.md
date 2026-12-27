# 注册对象职责与注释重构

状态：已按用户明确提出的对象分层、普通类与中文注释要求完成重构，回归通过。

## 范围与命名

| 原类型 | 重构后类型 | 职责 |
| --- | --- | --- |
| user.model.AppUser | user.entity.UserEntity | 映射 app_user 表，只用于持久化 |
| user.model.RegisterRequest | user.dto.UserRegisterDTO | 接收注册输入及校验约束 |
| user.model.RegisteredUser | user.vo.UserRegisterVO | 返回安全的注册结果，不暴露密码字段 |

Controller 接收 DTO，Service 编排 DTO 到 Entity 的显式映射，Mapper 操作 Entity，Service 返回 VO，Controller 使用 ApiResponse 包装 VO。
保留现有接口字段、状态码、验证规则、表结构和 BCrypt 行为，不增加对象转换框架或重复的基础类。

按用户补充偏好，生产和测试对象统一使用普通 Java 类及成员变量，配合 Lombok；不使用 record。UserRegisterVO 保留只读字段和构造方法，测试用 ValidationRequest 也改为普通类，JSON 字段不变。

## 注释要求

- 核心类注明职责及使用边界，公开用例方法说明输入输出和关键异常。
- 持久化字段说明主键策略、密码哈希性质及时间维护方。
- 请求密码字段说明仅作输入与校验，不允许直接序列化到响应或日志。
- 注释解释预查询与唯一索引的分工、BCrypt 参数、码点和字节长度差异以及安全错误转换。
- 不给普通赋值和显然可读的代码逐行重复说明。

## 实施与验收

1. 运行现有测试建立通过的基线。
2. 移动并重命名三个类型，同步生产和测试引用，删除空 model 包。
3. 增加必要的中文 JavaDoc 与关键逻辑注释，将职责约定写入 AGENTS.md 和 README。
4. 不新增业务行为，本轮属于 TDD 的重构阶段，使用既有测试证明行为保持一致，不伪造新红灯。
5. 执行 clean verify，检查旧类型引用和构建产物；只提交本轮文件，保留用户已有修改与被忽略的本地配置。

## 实际验收

- 2026-12-27，重构前执行 `./mvnw -B -ntp test`：85 个测试全部通过。
- 完成类型移动、普通类替换及注释后执行 `./mvnw -B -ntp clean verify`：85 个测试，0 个失败、0 个错误、0 个跳过，打包成功。
- 测试覆盖真实 MySQL、密码校验、并发唯一性、JSON 字段及参数校验，重构没有变更接口行为或数据库结构。
- 生产与测试源码不再使用 record，原 user.model 引用已移除。JAR 只包含新 Entity、DTO、VO，UserRegisterVO 不再继承 java.lang.Record。
- 中文注释覆盖对象边界、敏感字段、主键与时间维护、密码组合约束、并发唯一性、错误分类及密码编码器。
- 保留原有 ApiResponse.java、HealthEndpointTest.java 两处用户未提交修改；application-local.yml 继续被 Git 忽略。
