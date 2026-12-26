# 双环境配置、本地服务与 MyBatis-Plus 验收记录

## 最终实现

- 日期：2026-12-26；macOS arm64、JDK 17、Maven Wrapper 3.9.11、Spring Boot 3.5.16。
- 工作区仅有 application-local.yml、application-dev.yml，两者均设置 `/api` 上下文路径；无公共 application.yml 或 Java 前缀配置类。
- local 直接填写本机连接与密码，Git 忽略且不上传；远程只提交 dev，密码使用环境变量占位符。
- 已删除本轮中间创建的 `.env` 和 `.env.example`，两份 YAML 均无外部文件导入。
- 接入 MyBatis-Plus 3.5.19 的 Spring Boot 3 Starter，自动提供 JDBC；同时接入 MySQL 驱动及 Spring Data Redis，无重复 MyBatis Starter，无 MQ。
- MP Mapper 在应用根包下通过 @Mapper 自动发现；两份配置均显式启用下划线转驼峰、ASSIGN_ID 主键策略并关闭 MP 横幅。

## 本地服务与实际数据操作

- MySQL 本机版本 8.4.10，给定凭据可连接；仅创建项目专用空 campus_date 数据库，没有创建业务表。
- Redis 初次无认证访问返回 NOAUTH；经用户补充凭据后认证 PING 返回 PONG，未修改认证设置。
- JDBC 执行只读 SELECT DATABASE(), 1；测试专用 MP Mapper 执行只读 SELECT DATABASE()。
- Redis 使用 campus-date:integration: 加 UUID 的唯一测试键，设置 30 秒 TTL，写入、读取后在 finally 清理，不操作其他项目数据。

## 测试驱动证据

| 阶段 | 实际结果 |
| --- | --- |
| YAML 前缀红灯 | 配置测试期望 /api 但实际缺失，绝对健康路径期望 200 但实际 404，共 2 个断言失败 |
| 仅两份 YAML 红灯 | 断言公共 application.yml 不存在时，该文件仍存在，测试失败 |
| 前缀及环境转绿 | 删除公共文件，保留两套完整配置，统一 context-path 和环境加载测试通过 |
| MySQL 红灯 | 连接测试因 Unknown database campus_date 断言失败；创建项目空数据库后通过 |
| MP 有效配置红灯 | 真实 Mapper 查询已通过，配置检查因 MP 横幅默认开启而断言失败；显式配置后通过 |
| 完整回归 | 最终 clean verify 通过，无失败、错误或跳过 |

原有框架默认已满足的驼峰映射、主键策略和 @Mapper 自动发现，通过真实有效配置和查询验证，不将其描述为新的失败测试。

## 最终测试结果

`./mvnw -B -ntp clean verify`：50 个测试、0 个失败、0 个错误、0 个跳过，打包成功。

| 测试组 | 数量 |
| --- | --- |
| 统一响应 | 6 |
| 错误码 | 2 |
| 异常类型 | 9 |
| 真实 HTTP 与路径边界 | 21 |
| 原骨架健康检查 | 4 |
| 双环境配置加载 | 4 |
| JDBC、Redis、MP 查询与有效配置 | 4 |

测试默认由 Maven Surefire 选择 local，需要本机服务和本地配置。TestRestTemplate 的相对请求自动包含 context-path；对外前缀契约另用绝对 URI 验证。

## 独立运行与打包边界

- local 独立运行时不提供密码环境变量，直接使用本机 YAML。
- dev 独立运行时通过 MYSQL_PASSWORD、REDIS_PASSWORD 环境变量提供凭据。
- 两者都在 `/api/actuator/health` 返回 HTTP 200 和精确 UP 响应，包含真实 MySQL、Redis 连通性检查。
- 旧健康地址、重复 /api 前缀、测试演示接口均返回 404；本轮启动进程在验收后停止。
- 本地构建 JAR 包含两份工作区配置，但不含测试 Mapper、测试接口、Java 前缀配置类或 MQ；该含 local 的 JAR 属于被忽略的本机构建产物，不上传 Git。
- 远程提交只包含 dev 配置；local 未被 Git 跟踪并命中忽略规则，且此前未提交过。
- 保留原有 ApiResponse.java 和 HealthEndpointTest.java 两处用户未提交修改，不纳入本轮提交。
- 历史迭代文档中的旧健康路径及服务独立性描述保留为历史记录，当前行为以 README 和本规格为准。

## Git 集成

已快进合入 main 并推送提交 fc7689b。远程提交的资源目录仅含 application-dev.yml；application-local.yml 未跟踪且被忽略。用户原有两处未提交修改仍保留。
