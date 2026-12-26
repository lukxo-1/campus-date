# 项目骨架测试与验收记录

## 验证环境

- 日期：2026-12-26。
- 系统：macOS，arm64。
- Java：Azul OpenJDK 17.0.20.1。
- 构建：Maven Wrapper 固定 Maven 3.9.11，Spring Boot 3.5.16。
- 构建使用本机已有 Maven 依赖缓存和个人 settings 中的阿里云 central 镜像；未将个人设置写入仓库。

## TDD 过程

健康检查使用真实 HTTP 测试，未 Mock Web 层。

| 阶段 | 操作与实际结果 |
| --- | --- |
| 红 | 先建立测试专用 Web 启动配置，不引入 Actuator，执行 `./mvnw -B -ntp -Dtest=HealthEndpointTest test`；1 个测试、1 个断言失败、0 个错误，期望 HTTP 200，实际 HTTP 404 |
| 绿 | 仅加入 Actuator Starter，再运行相同命令；1 个测试通过 |
| 重构 | 将测试专用启动配置提取为正式 CampusDateApplication，测试改为从应用根包发现正式入口，添加 application.yml；同一测试再次通过 |
| 边界回归 | 补充健康信息隐藏、非开放 Actuator 路径及未定义业务路径的测试；这些行为已由框架和现有配置满足，如实记录为回归验证，不声称经历新的红绿循环 |

## 自动化测试

执行 `./mvnw -B -ntp verify`：构建成功，4 个测试通过，0 个失败、0 个错误、0 个跳过，生成可执行 JAR。

最终再次执行 `./mvnw -B -ntp clean verify`：删除旧构建产物后重新编译、测试及打包成功，仍为 4 个测试通过、0 个失败、0 个错误、0 个跳过。

| 测试 | 结果 |
| --- | --- |
| healthEndpointReportsUp | HTTP 200，响应 status 为 UP |
| healthEndpointDoesNotExposeComponentDetails | 响应不含 components 或 details |
| environmentEndpointIsNotExposed | `/actuator/env` 返回 HTTP 404 |
| undefinedBusinessEndpointReturnsNotFound | `/api/not-defined` 返回 HTTP 404 |

测试期间 JVM 输出了 class-data sharing 提示：`Sharing is only supported for boot loader classes because bootstrap classpath has been appended`。测试正常完成；未为隐藏提示而修改业务配置或禁用 JVM 功能。

## 独立 JAR 运行

通过子进程运行 `java -jar target/campus-date-0.0.1-SNAPSHOT.jar`，等待健康检查就绪后发起真实 HTTP 请求。

| 启动方式 | 实际端口 | health | env | 未定义业务路径 |
| --- | --- | --- | --- | --- |
| 默认启动 | 8080 | 200，`{"status":"UP"}` | 404 | 404 |
| 设置 SERVER_PORT=18080 | 18080 | 200，`{"status":"UP"}` | 404 | 404 |

两个本次启动的进程均在验收后终止，未停止或修改用户原有服务。

## 依赖和仓库检查

- `./mvnw -v` 确认 Wrapper 实际使用 Maven 3.9.11 和 JDK 17。
- `./mvnw -B -ntp dependency:tree -DoutputFile=target/dependency-tree.txt` 执行成功；检查依赖树，只有 Web、Actuator 和 Test 三个直接 Starter，没有 JDBC、Redis、Redisson 或 AMQP Starter，也没有相关客户端连接依赖。
- 启动与测试均未提供数据库、Redis 或 MQ 连接配置；结合依赖树确认当前骨架不依赖这些服务，而非声称外部服务均已停止。
- `sh -n mvnw` 通过；Windows Wrapper 为官方生成文件，未在 Windows 环境实际执行。
- 官方 Windows Wrapper 初始 CRLF 在 Git 差异检查中被识别为行尾空白；新增 `.gitattributes` 并规范化索引后，`git diff --cached --check` 通过。
- `git check-ignore target/surefire-reports .env logs/app.log` 确认构建产物、环境配置和日志已忽略。
- `git ls-files` 检查未跟踪 target、日志、个人 Maven 设置或本地环境配置。

## 规格验收对应

| 规格 | 证据 |
| --- | --- |
| SK-01 | Wrapper 版本检查与实际 verify 构建；本机已有缓存，未声称在全空缓存环境验证过首次下载 |
| SK-02 | 独立 JAR 在 8080 的 HTTP 200 与 UP 响应 |
| SK-03 | 无外部服务连接依赖和配置的构建、测试与独立启动 |
| SK-04 | 独立 JAR 使用 SERVER_PORT=18080 后，在 18080 响应 |
| SK-05 | 自动化测试和两次独立启动的 env HTTP 404 |
| SK-06 | Git 跟踪内容及忽略规则检查 |

## 集成与项目目录整理

- 骨架从 `feat/project-skeleton` 快进合入 `main`，合入后 `./mvnw -B -ntp verify` 通过；提交 `84d4205` 已推送至 `origin/main`，通过 `git ls-remote` 核对一致。
- 按用户要求，将完整仓库从 `/Users/pp/ai-coding/` 迁入 `/Users/pp/ai-coding/campus-date/`，包含 `.git`、源码、文档、构建入口及 target；上级原有 `.workbuddy` 与 `.DS_Store` 保留。
- 迁移后 Git 识别的仓库路径为 `/Users/pp/ai-coding/campus-date`，原有提交历史、main 分支和 origin 地址均正常。
- 在新目录再次执行 `./mvnw -B -ntp clean verify`，4 个测试全部通过并完成打包。README 和 AGENTS.md 已说明新的工程根目录。
