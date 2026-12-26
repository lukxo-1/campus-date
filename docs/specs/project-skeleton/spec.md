# 项目架构与最小骨架规格

状态：用户已确认，骨架已实现并完成构建、测试与独立启动验收。详见 [verification.md](verification.md)。

## 1. 当前迭代目标

为「校园有约」建立可构建、可测试、可启动的后端工程，并确定代码组织方式。
本规格只约束工程基础；注册、登录、资源管理、预约、候补等功能在对应迭代单独讨论。

## 2. 架构选择

推荐：单体应用、单 Maven 模块、按业务分包，业务包内按职责分层。

| 方案 | 特点 | 当前适配情况 |
| --- | --- | --- |
| 单模块单体、按业务分包 | 构建与调试路径短；相关业务代码放在一起 | 推荐，适合当前开发周期和学习目标 |
| 多 Maven 模块单体 | 可以用构建依赖约束模块边界；需要维护模块依赖和公共接口 | 有实际隔离需求时再评估 |
| 微服务 | 服务独立部署；增加服务间调用、部署及一致性问题 | 当前阶段不采用 |

项目初期部署为一个应用进程。以后需要验证分布式锁或多实例消费时，可启动多个相同应用实例，共享外部服务，无须先拆分微服务。

## 3. 技术基线

| 项目 | 本轮建议 |
| --- | --- |
| Java | JDK 17，与本机当前默认开发环境保持一致 |
| Web 框架 | Spring Boot 3.5.16，使用 Spring MVC |
| 构建 | Maven，提供 Maven Wrapper，固定 Maven 3.9.11 |
| 运行状态检查 | Spring Boot Actuator，仅暴露 health，不返回内部组件详情 |
| 测试 | Spring Boot Test、JUnit 5，通过真实 HTTP 验证基础服务行为 |
| 配置 | application.yml；通过环境变量覆盖运行配置 |
| 应用标识 | campus-date |
| 根包名 | com.lukxo.campusdate |

Spring Boot 3.5.16 已在 Maven 仓库镜像的版本元数据中确认存在；实际依赖解析和构建结果在实施时验证。

MySQL、Redis/Redisson、消息队列是后续技术方向，按当前功能需要接入。骨架的启动和测试不要求这些服务在线。
本轮不预装尚未使用的数据库、缓存或 MQ Starter，也不通过关闭自动配置来掩盖缺失的连接配置。

## 4. 代码组织约定

先按业务聚合代码，在每个业务包内按需创建以下职责：

- controller：HTTP 入参、调用服务和返回响应。
- service：当前业务用例的编排，以及需要的事务边界。
- mapper：数据库读写，接入持久化时再创建。
- model：当前业务使用的数据对象，按需区分请求、响应和持久化对象。

业务包在功能进入迭代时创建。本轮只创建启动类及其必要配置与测试。
跨业务交互优先通过明确的服务接口或业务事件，避免随意操作其他业务的 Mapper。
真正出现复用时再提取公共代码，暂不建立通用 BaseController、BaseService 或通用业务实体父类。

## 5. 本轮骨架目录

```text
campus-date/
├── AGENTS.md
├── README.md
├── .gitignore
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw
├── mvnw.cmd
├── pom.xml
├── docs/specs/project-skeleton/
│   ├── spec.md
│   └── plan.md
└── src/
    ├── main/
    │   ├── java/com/lukxo/campusdate/CampusDateApplication.java
    │   └── resources/application.yml
    └── test/
        └── java/com/lukxo/campusdate/HealthEndpointTest.java
```

上图是本轮目标产物清单。实施计划在规格确认后编写；业务目录不会提前占位。

## 6. 运行与边界行为

- 默认以 8080 端口启动 HTTP 服务，通过 `SERVER_PORT` 支持端口覆盖。
- `GET /actuator/health` 在服务就绪后返回 HTTP 200，响应包含 `status: UP`。
- HTTP 测试使用随机端口，避免占用或依赖开发环境的固定端口。
- 未配置数据库、Redis、MQ 时，骨架仍可正常启动，健康检查不声称检查了这些外部服务。
- 未定义的业务路径保持 HTTP 404，不添加虚构的注册或预约占位接口。
- 本轮只开放健康检查，不开放其他 Actuator HTTP 端点。

## 7. 验收场景

| 编号 | 场景 | 预期结果 |
| --- | --- | --- |
| SK-01 | 使用 JDK 17，首次执行 `./mvnw verify` | Wrapper 下载所需构建工具和依赖后，测试及打包通过；首次下载需要网络 |
| SK-02 | 启动打包后的应用，访问健康检查 | 返回 HTTP 200，JSON 中 status 为 UP |
| SK-03 | 本地没有启动 MySQL、Redis 或 MQ | 应用启动与 HTTP 测试均不依赖这些外部服务 |
| SK-04 | 通过 SERVER_PORT 指定其他端口启动 | 服务在指定端口提供健康检查 |
| SK-05 | 请求未开放的 `/actuator/env` | 返回 HTTP 404 |
| SK-06 | 检查 Git 跟踪内容 | 包含构建入口、必要源码、测试、规格与运行说明；不包含 target、日志或敏感本地配置 |

## 8. 开发与验证方式

- 遵守根目录 AGENTS.md 中的 SDD、TDD 和 Git 约定。
- 当前规格确认后，再编写只覆盖骨架的实施计划。
- 以可观察的启动及 HTTP 行为作为测试重点，业务行为遵循红—绿—重构，保留实际执行记录。
- 骨架验收时记录构建命令、测试结果、打包运行与 HTTP 检查结果。
- README 提供环境要求、测试、打包和启动命令。
- 规格与实现通过 Git 管理，提交范围保持明确；不将尚未实现的能力描述为完成。
