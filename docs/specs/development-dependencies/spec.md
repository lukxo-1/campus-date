# 开发辅助依赖接入规格

状态：按用户明确提出的 Lombok、Hutool 接入要求完成接入与验证。

## 目标与范围

为当前最小工程加入 Lombok 和 Hutool，简化后续开发。本轮只调整依赖及相关构建配置，具体通用业务代码另行讨论和定义规格。

## 接入约定

- Lombok 使用 Spring Boot 父 POM 管理的版本，声明为可选依赖，用于编译期生成样板代码。
- Spring Boot 打包插件显式排除 Lombok，使可执行 JAR 不携带该编译期工具。
- Hutool 使用 `cn.hutool:hutool-all:5.8.48`，通过 POM 属性统一固定版本，供后续功能按需使用。
- 保留现有 Web、Actuator、Test 依赖；本轮不接入数据库、Redis 或 MQ。
- POM 项目描述使用专业中文，类名、依赖坐标和配置键遵循生态惯例保留英文。

## 验收标准

1. `./mvnw -B -ntp clean verify` 通过，现有 4 个 HTTP 测试无回归。
2. Maven 依赖树正确解析 Lombok 与 Hutool 的版本。
3. 可执行 JAR 中包含 Hutool，不包含 Lombok。
4. README 同步说明新增依赖和用途。

本轮未新增业务行为，采用构建、现有回归测试、依赖解析与打包检查进行验证，不为第三方工具内部功能编写重复测试；后续新增通用代码遵循 TDD。

## 实际验证记录

- `./mvnw -B -ntp clean verify`：构建成功，4 个 HTTP 测试全部通过，0 个失败、0 个错误、0 个跳过。
- `./mvnw -B -ntp help:evaluate -Dexpression=lombok.version -q -DforceStdout`：父 POM 管理的 Lombok 版本为 `1.18.46`。
- `./mvnw -B -ntp dependency:tree -Dincludes=org.projectlombok:lombok,cn.hutool:hutool-all`：检查 Lombok 与 Hutool 的实际依赖解析版本。
- 使用 ZIP 目录检查可执行 JAR，确认包含 `BOOT-INF/lib/hutool-all-5.8.48.jar`，且不包含 Lombok JAR。
