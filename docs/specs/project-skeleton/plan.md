# Project Skeleton Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 建立可构建、可测试、可独立启动并提供健康检查的最小 Spring Boot 骨架。

**Architecture:** 单体应用、单 Maven 模块、按业务分包。当前只建立启动入口、配置与 HTTP 验收测试，业务包随对应功能创建。

**Tech Stack:** JDK 17、Spring Boot 3.5.16、Maven 3.9.11、JUnit 5、Spring Boot Test、Actuator。

## Global Constraints

- 遵循 [spec.md](spec.md) 及根目录 [AGENTS.md](../../../AGENTS.md)。
- 根包名为 `com.lukxo.campusdate`，应用名为 `campus-date`。
- 默认端口为 8080，支持 `SERVER_PORT` 覆盖。
- 仅暴露 Actuator health，不返回内部组件详情。
- 构建、启动与测试不依赖 MySQL、Redis 或 MQ。
- 在当前目录的 `feat/project-skeleton` 分支实施；完成验证后合入 `main` 并推送既有远程仓库。
- 本轮使用内联执行方式，业务功能不在实施范围内。

## 文件职责

| 路径 | 职责 |
| --- | --- |
| `pom.xml` | 版本、依赖、构建插件 |
| `.mvn/wrapper/maven-wrapper.properties`、`mvnw`、`mvnw.cmd` | 固定 Maven 版本并提供跨平台构建入口 |
| `src/main/java/com/lukxo/campusdate/CampusDateApplication.java` | 应用启动入口 |
| `src/main/resources/application.yml` | 应用名、默认端口与健康检查暴露配置 |
| `src/test/java/com/lukxo/campusdate/HealthEndpointTest.java` | 随机端口的真实 HTTP 验收测试 |
| `.gitignore` | 排除构建产物、日志和本地配置 |
| `.gitattributes` | 统一文本换行，并保留 Windows Wrapper 的 CRLF 工作区格式 |
| `README.md` | 环境要求、运行与测试说明 |
| `docs/specs/project-skeleton/verification.md` | 实际红绿测试与最终验收记录 |

## Task 1：建立构建入口与健康检查闭环

**Interfaces:** 消费 JDK 17 和 Maven 仓库；产出 `GET /actuator/health`，成功响应为 HTTP 200、`{"status":"UP"}`。

- [x] **Step 1：建立最小测试工程。** 创建以下 `pom.xml`，起初不引入 Actuator：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.5.16</version>
        <relativePath/>
    </parent>
    <groupId>com.lukxo</groupId>
    <artifactId>campus-date</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>campus-date</name>
    <description>Campus public resource reservation and scheduling platform</description>
    <properties>
        <java.version>17</java.version>
    </properties>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

生成 Apache Maven 官方 only-script Wrapper：

```bash
mvn -B -ntp org.apache.maven.plugins:maven-wrapper-plugin:3.3.4:wrapper -Dmaven=3.9.11 -Dtype=only-script
```

保留标准分发地址；仅当当前网络无法访问标准地址时，执行命令通过 `MVNW_REPOURL=https://maven.aliyun.com/repository/public` 覆盖，不提交个人 Maven 设置。

- [x] **Step 2：编写健康检查失败测试。** 新建 `HealthEndpointTest.java`。临时启动配置只存在于测试源码，确保测试先能启动一个真实 Web 服务，再观察缺少健康检查的 HTTP 404。

```java
package com.lukxo.campusdate;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = HealthEndpointTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthEndpointTest {
    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointReportsUp() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/actuator/health", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().path("status").asText()).isEqualTo("UP");
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class TestApplication {
    }
}
```

- [x] **Step 3：实际观察红灯。** 执行 `./mvnw -B -ntp -Dtest=HealthEndpointTest test`。预期 HTTP 状态断言失败：期望 200，实际 404。依赖下载失败、编译错误或端口冲突均不算有效红灯。
- [x] **Step 4：最小实现转绿。** 在 POM 的 dependencies 中加入以下依赖，再运行同一测试命令，预期 1 个测试通过。

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

- [x] **Step 5：重构到真实启动入口。** 将测试内的临时启动配置提取为 `CampusDateApplication.java`，使用正式启动注解并补充命令行入口：

```java
package com.lukxo.campusdate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CampusDateApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusDateApplication.class, args);
    }
}
```

删除测试中的 `TestApplication`、相关 import 及注解的 classes 参数，使用：

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
```

创建 `application.yml`，显式声明约定：

```yaml
spring:
  application:
    name: campus-date

server:
  port: 8080

management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      show-details: never
      show-components: never
```

再次执行 `./mvnw -B -ntp -Dtest=HealthEndpointTest test`，预期通过，验证测试已使用真实应用启动入口。

- [x] **Step 6：维护忽略规则并提交闭环。** `.gitignore` 保留已有内容并加入 `target/`、`*.log`、`logs/`、`.idea/`、`*.iml`、`.env`、`.env.*` 和 `!.env.example`。执行 `git diff --check`，检查构建产物未跟踪，提交 `feat: bootstrap Spring Boot application with health check`。

## Task 2：补充健康检查的边界验收

**Interfaces:** 消费真实应用与随机端口 TestRestTemplate；验证健康信息范围及未开放路径。

- [x] **Step 1：补充以下测试。** 对已由框架和现有配置满足的行为，明确作为边界回归验证，不伪造一次失败或声称新增红绿循环。

```java
@Test
void healthEndpointDoesNotExposeComponentDetails() {
    ResponseEntity<JsonNode> response = restTemplate.getForEntity("/actuator/health", JsonNode.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().has("components")).isFalse();
    assertThat(response.getBody().has("details")).isFalse();
}

@Test
void environmentEndpointIsNotExposed() {
    ResponseEntity<String> response = restTemplate.getForEntity("/actuator/env", String.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
}

@Test
void undefinedBusinessEndpointReturnsNotFound() {
    ResponseEntity<String> response = restTemplate.getForEntity("/api/not-defined", String.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
}
```

- [x] **Step 2：执行 `./mvnw -B -ntp verify`。** 预期 4 个测试通过，并生成 `target/campus-date-0.0.1-SNAPSHOT.jar`。
- [x] **Step 3：提交 `test: verify health endpoint exposure boundaries`。** 不为已经满足的默认行为增加多余生产代码。

## Task 3：独立运行验收、文档与交付

**Interfaces:** 消费可执行 JAR；产出可复现的运行说明及实际验收记录。

- [x] **Step 1：验收默认配置。** 用 `java -jar target/campus-date-0.0.1-SNAPSHOT.jar` 启动；在 8080 空闲时验证 `/actuator/health` 返回 HTTP 200 和 `{"status":"UP"}`，随后终止本次启动的进程。若端口被占用，记录情况，不终止其他进程。
- [x] **Step 2：验收端口覆盖。** 选择空闲端口，例如 18080，执行 `SERVER_PORT=18080 java -jar target/campus-date-0.0.1-SNAPSHOT.jar`。检查该端口 `/actuator/health` 为 200、`/actuator/env` 为 404，随后终止本次启动的进程。
- [x] **Step 3：验证依赖边界。** 执行 `./mvnw -B -ntp dependency:tree`，检查没有 JDBC、Redis、Redisson、AMQP Starter；测试与独立启动均不提供这些服务的连接信息，不操作用户已有服务。
- [x] **Step 4：更新 README。** 写入 JDK 17 要求、Wrapper 首次联网要求及以下命令，移除“架构尚未确认”的过期说明：

```bash
./mvnw verify
./mvnw spring-boot:run
./mvnw package
java -jar target/campus-date-0.0.1-SNAPSHOT.jar
SERVER_PORT=18080 java -jar target/campus-date-0.0.1-SNAPSHOT.jar
curl http://localhost:8080/actuator/health
```

- [x] **Step 5：编写 verification.md。** 记录实际环境、红灯断言、转绿与重构结果、最终测试数量、独立 JAR 检查、依赖及 Git 忽略检查；不得将未执行检查写为通过。将规格状态更新为已完成并注明对应记录。
- [x] **Step 6：最终核验与提交。** 执行 `./mvnw -B -ntp clean verify` 和 `git diff --check`，检查 `git status --short`，提交 `docs: document skeleton usage and verification results`。
- [x] **Step 7：集成。** 在未出现其他用户修改时，将当前分支快进合入 `main`，推送 `origin/main`，验证本地与远程提交一致。出现并行修改或推送冲突时先检查，不强制覆盖。

## 规格覆盖检查

SK-01 由 Task 1 和 Task 2 覆盖；SK-02、SK-04 由 Task 3 的独立 JAR 验收覆盖；SK-03 由独立启动及依赖检查覆盖；SK-05 由 Task 2 和 Task 3 覆盖；SK-06 由忽略规则与最终 Git 检查覆盖。
