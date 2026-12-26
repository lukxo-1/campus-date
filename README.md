# 校园有约（campus-date）

面向体育场馆、实验室等校园公共资源的预约与调度平台。

项目处于开发初期，采用增量迭代、渐进明细和及时设计的方式，按功能纵向切片推进。具体功能在对应迭代中讨论、定义规格并实现。

## 技术方向

Spring Boot、MySQL、Redis/Redisson 与消息队列。具体版本及组件选型随当前迭代确认。

## 开发方式

- **SDD（规格驱动开发）**：先明确当前功能的业务规则与验收标准。
- **TDD（测试驱动开发）**：按“红—绿—重构”逐步实现业务行为。
- **Git 版本管理**：同步管理规格、测试和代码的演进。

完整开发约定见 [AGENTS.md](AGENTS.md)。

当前讨论中的[项目架构与最小骨架规格](docs/specs/project-skeleton/spec.md)为待确认草案，尚未进入代码实现。

## 项目仓库

[lukxo-1/campus-date](https://github.com/lukxo-1/campus-date)
