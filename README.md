# AgentDoctor

> 一个只读的 AI Coding Agent 环境查看器：把 Claude Code、Codex、OpenCode 的 skills、MCP、全局规则、插件和 hook 聚合到一个界面里看清楚。

**状态**：设计阶段（v0.1.0 开发中）

## 它解决什么问题

同时使用多个 AI 编程 Agent 时，配置分散在 `~/.claude/`、`~/.codex/`、`~/.config/opencode/` 等目录，格式各不相同。AgentDoctor 把这些配置汇总到一个桌面界面里，帮助你回答：

- 我到底配了哪些 MCP？分别配在哪？
- 同一个 skill 在几个 Agent 里重复了？
- 哪些规则文件存在、哪些缺失？
- 哪个 Agent 的 hook / 插件配置长什么样？

## 设计原则

- **只读**：不修改任何 Agent 的配置文件，零写入风险
- **本地**：不联网、不上传任何数据
- **可导出**：扫描结果可导出 JSON，便于分享和 diff

## 关于未签名 exe

本项目暂未购买代码签名证书。首次运行或安装时，Windows SmartScreen 可能提示「Windows 已保护你的电脑」，点击「更多信息 → 仍要运行」即可。源码完全公开，可自行编译校验。

## 第一版范围

- 支持 Agent：Claude Code、Codex、OpenCode
- 扫描范围：仅全局目录
- 配置类别：skills、MCP、全局规则、插件、hook
- 界面语言：中文

## 技术栈

- Java 21
- JavaFX 21
- Maven（多模块：`core` + `ui`）
- Jackson（JSON）、tomlj（TOML）

## 构建

需要 JDK 21、Maven。

```bash
mvn -q -DskipTests package
```

### 绿色版

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-green.ps1
```

产物：`dist/AgentDoctor/AgentDoctor.exe`

## 安装包

需要额外安装 [WiX Toolset 3.x](https://wixtoolset.org/) 并加入 PATH。

```powershell
powershell -ExecutionPolicy Bypass -File scripts/build-installer.ps1
```

产物：`dist/AgentDoctor-0.1.0.exe`

## 发布检查

- [ ] 绿色版和安装包都能启动
- [ ] README 写明未签名 exe 可能触发 SmartScreen
- [ ] Release 附 SHA256：`Get-FileHash dist/AgentDoctor-0.1.0.exe -Algorithm SHA256`
- [ ] 标注支持的 Agent 版本

## 文档

- [设计文档](docs/superpowers/specs/2026-12-05-agentdoctor-design.md)

## 许可证

MIT
