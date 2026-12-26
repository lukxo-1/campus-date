# 接口前缀、双环境配置与本地服务接入规格

状态：已完成实现与验收；最终仅保留两份环境 YAML。实际结果见 [verification.md](verification.md)。

## 一、接口路径

- 在 application-local.yml 与 application-dev.yml 中设置 `server.servlet.context-path: /api`，不编写 Java 前缀配置类。
- Controller 只声明应用内相对路径。所有应用接口位于 `/api` 下，健康检查为 `/api/actuator/health`。
- 无前缀路径与重复前缀路径不提供业务服务。上下文外的 404 由容器返回，不保证采用应用内的统一 JSON 响应。

## 二、环境配置

- 仅保留 `application-local.yml` 与 `application-dev.yml`，删除公共 `application.yml`。
- 启动时通过 `SPRING_PROFILES_ACTIVE=local/dev` 或 `--spring.profiles.active=local/dev` 显式选择环境。
- 两份 YAML 都包含应用标识、端口、前缀、连接与健康检查配置；本地应用日志为 DEBUG，开发为 INFO。
- Maven Surefire 的测试配置默认选择 local，命令行属性允许覆盖。
- application-local.yml 直接保存本机连接信息与明文密码，被 Git 忽略，不提交远程。
- 远程只提交 application-dev.yml，密码使用环境变量占位符。不使用 `.env`、配置导入或额外密码文件。

## 三、本地服务接入

- 持久化使用 MyBatis-Plus 3.5.19 的 Spring Boot 3 Starter，自动引入 JDBC；MySQL 驱动和 Spring Data Redis 的版本由 Spring Boot 管理。
- Mapper 使用 @Mapper 在应用根包下自动发现，不添加重复扫描类或原生 MyBatis Starter。显式启用下划线转驼峰、ASSIGN_ID 主键策略，关闭 MP 启动横幅。
- MySQL 默认连接 `127.0.0.1:3306`，用户名 root，项目数据库 campus_date。
- Redis 默认连接 `127.0.0.1:6379`，数据库编号为 0。
- 本机 Redis 经验证需要认证，使用用户提供且实测有效的凭据，不修改原服务认证设置。
- local 明文密码只保留本机；dev 密码分别通过 MYSQL_PASSWORD、REDIS_PASSWORD 注入，不写入远程仓库。
- dev 主机、端口、数据库与用户名允许环境变量覆盖；local 直接填写本机配置。Redis 连接及命令超时使用有明确单位的 YAML 配置。
- 必要时只创建项目专用空数据库，不设计业务表。Redis 集成测试只使用带 UUID 和过期时间的项目专用键，测试后清理。
- 按用户补充要求接入并配置 MyBatis-Plus；本轮不引入 MQ、Redisson 分布式能力，不提前增加分页、逻辑删除及字段自动填充。

## 四、验收

1. 相对业务路径在统一 `/api` 下可达，既有异常处理与参数校验无回归。
2. 健康检查在 `/api/actuator/health` 返回 UP，旧地址及重复前缀返回 404。
3. 配置加载测试验证仅有两份环境 YAML、两套日志差异及统一前缀。
4. 使用实际 JDBC 与 MyBatis-Plus Mapper 执行只读查询，检查有效 MP 配置；使用实际 Redis 执行临时键读写与清理。
5. 干净构建和独立 JAR 在 local/dev 下运行通过；JAR 不含公共 application.yml、前缀配置类或测试演示端点；远程 Git 不含本地配置。
6. 保留用户原有未提交修改，提交仅包含本次变更；更新 README、开发规范与实际验证记录。
