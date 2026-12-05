# AgentDoctor

> 一个只读的 AI Coding Agent 环境查看器：把 Claude Code、Codex、OpenCode 的 skills、MCP、全局规则、插件和 hook 聚合到一个界面里。

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## 为什么

同时使用多个 AI 编程 Agent 时，配置分散在不同目录、不同格式里：

- Claude Code：`~/.claude/` + `~/.claude.json`
- Codex：`~/.codex/`
- OpenCode：`~/.config/opencode/`

AgentDoctor 把这些配置汇总到一个桌面界面，帮助你回答：

- 我到底配了哪些 MCP？分别配在哪？
- 同一个 skill 在几个 Agent 里重复了？
- 哪些规则文件存在、哪些缺失？
- 哪个 Agent 的 hook / 插件配置长什么样？

## 特性

- **只读**：不修改任何 Agent 配置，零写入风险
- **本地**：不联网、不上传任何数据
- **五类配置**：skills、MCP、全局规则、插件、hook
- **原文预览**：点击任一条目即可查看文件内容
- **重复与冲突检测**：标出重复的 skill 和配置不一致的 MCP
- **MCP 连通性检测**：手动触发，真实启动 stdio 进程或请求 HTTP 端点，区分 `ready` / `需要授权` / `unreachable` / `已禁用`
- **JSON 导出**：扫描结果可保存、分享、diff

## 支持的 Agent

| Agent | Skills | MCP | 全局规则 | 插件 | Hook |
|-------|:------:|:---:|:--------:|:----:|:----:|
| Claude Code | ✓ | ✓ | ✓ | ✓ | ✓ |
| Codex | ✓ | ✓ | ✓ | ✓ | ✓ |
| OpenCode | ✓ | ✓ | ✓ | ✓ | — |

> 当前只扫描全局配置，项目级配置将在后续版本支持。

## 下载与运行

从 [Releases](https://github.com/byh1136/AgentDoctor/releases) 下载最新的 `AgentDoctor-*-windows-x64.zip`，解压后双击 `AgentDoctor.exe`。

首次运行如果遇到 Windows SmartScreen 提示，点击「更多信息 → 仍要运行」。本项目未购买代码签名证书，源码完全公开，可自行编译校验。

## 使用

1. 启动后自动扫描本机的 Agent
2. 左侧选择 Agent，右侧查看五类配置
3. 点击 MCP 行、skill 卡片或规则 / 插件 / hook 条目，右侧显示文件原文
4. 在 MCP 页签点击「检测连通性」，实际探测每个已启用 MCP 是否可用
5. 点击「重新扫描」刷新，点击「导出 JSON」保存报告

> 连通性检测会执行 MCP 的启动命令（使用配置中的环境变量，工作目录为系统临时目录），因此默认不自动运行。配置里存在某个 MCP 只代表「已配置」，不代表它能启动；`已禁用` 的条目不会被探测。

## 构建

需要 JDK 21 和 Maven。

```bash
mvn -q -DskipTests package
```

### 绿色版

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-green.ps1
```

产物：`dist/AgentDoctor-local/AgentDoctor/AgentDoctor.exe`。后续本地重新打包会复用并更新这个目录。

### 安装包

需要额外安装 [WiX Toolset 3.x](https://wixtoolset.org/) 并加入 PATH。

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-installer.ps1
```

产物：`dist/AgentDoctor-0.1.0.exe`

## 技术栈

Java 21、JavaFX 21、Maven、Jackson、tomlj。

## 许可证

[MIT](LICENSE)
