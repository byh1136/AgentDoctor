# AgentDoctor 设计文档

**日期**：2026-12-05
**状态**：已批准（待实现）
**版本**：0.1.0
**项目路径**：`D:\code\AgentDoctor`

---

## 1. 背景与目标

### 1.1 背景

同时使用多个 AI 编程 Agent（Claude Code、Codex、OpenCode 等）时，它们的配置分散在不同目录、不同格式里：

- Claude Code：`~/.claude/` + `~/.claude.json`
- Codex：`~/.codex/`
- OpenCode：`~/.config/opencode/`

用户很难在一个地方看清自己到底配了什么，尤其容易出现：

- 同一个 skill 被复制到多个 Agent，改了一处、另一处没生效
- 同名 MCP 在不同 Agent 里配置不一致
- 规则文件（CLAUDE.md / AGENTS.md）散落各处
- 不清楚某个 Agent 到底有没有 hook / 插件

### 1.2 目标

做一个**只读**的桌面查看器，把三个 Agent 的五类配置聚合到一个界面：

1. 一眼看清每个 Agent 的 skills、MCP、全局规则、插件、hook
2. 点开任一条目能预览文件原文
3. 标出重复 skill 和冲突 MCP
4. 可导出 JSON，便于分享和 diff

### 1.3 非目标（明确不做）

- ❌ 不修改、不写入任何 Agent 配置文件
- ❌ 不做 skill / MCP 的安装、卸载、同步
- ❌ 不扫描项目级配置（留到第二版）
- ❌ 不做安全审计、风险评分（留到第二版）
- ❌ 不联网、不上传任何数据
- ❌ 不做多语言切换（第一版仅中文）

---

## 2. 用户与核心场景

**目标用户**：同时使用 2 个以上 AI 编程 Agent 的个人开发者。

**核心场景**：

| 场景 | 用户问题 | 对应功能 |
|------|---------|---------|
| 盘点 | 我到底配了哪些 MCP / skill？ | 按 Agent 展示五类配置 |
| 排重 | 哪个 skill 在多个 Agent 里重复了？ | 重复检测 |
| 排错 | 同名 MCP 的配置为什么不一样？ | MCP 冲突检测 |
| 查证 | 这个规则文件里写了什么？ | 点击预览原文 |
| 留档 | 把当前环境保存下来对比 | JSON 导出 |

---

## 3. 功能需求

| 编号 | 需求 | 优先级 |
|------|------|--------|
| FR-1 | 检测三个 Agent 是否安装（全局目录是否存在） | P0 |
| FR-2 | 扫描 skills、MCP、全局规则、插件、hook 五类配置 | P0 |
| FR-3 | 按 Agent 展示：左侧 Agent 列表，右侧分类 Tab | P0 |
| FR-4 | 点击条目预览文件原文（只读） | P0 |
| FR-5 | 重复 skill 与冲突 MCP 检测 | P1 |
| FR-6 | 导出 JSON 报告 | P1 |
| FR-7 | 重新扫描 | P0 |
| FR-8 | 关键词过滤 Agent / 条目 | P2 |

优先级说明：P0 为第一版必须，P1 为第一版争取完成，P2 可延后。

---

## 4. 非功能需求

| 编号 | 需求 |
|------|------|
| NFR-1 | **只读**：任何代码路径都不得写入 Agent 配置目录 |
| NFR-2 | **本地**：无网络请求 |
| NFR-3 | 冷启动 ≤ 3 秒（JVM + JavaFX） |
| NFR-4 | 三个 Agent 扫描 ≤ 2 秒（本机配置规模） |
| NFR-5 | 单个文件解析失败只记录 issue，不中断整体扫描 |
| NFR-6 | 界面中文，路径与命令使用等宽字体 |
| NFR-7 | Windows 10/11 可运行；代码不绑定平台，便于后续跨平台 |

---

## 5. 总体架构

### 5.1 模块划分

```
AgentDoctor/
├─ pom.xml                  父 POM（packaging=pom，聚合 core + ui）
├─ core/                    纯 Java，无 JavaFX 依赖
│   └─ src/main/java/dev/agentdoctor/core/
│       ├─ model/           AgentEnv、Skill、McpServer、ConfigFile、Plugin、Hook、ScanIssue
│       ├─ scanner/         AgentScanner 接口、ClaudeScanner、CodexScanner、OpencodeScanner、ScannerRegistry
│       ├─ detect/          DuplicateDetector、McpConflictDetector
│       ├─ export/          JsonExporter
│       └─ service/         ScanService
└─ ui/                      JavaFX
    └─ src/main/java/dev/agentdoctor/ui/
        ├─ MainApp.java
        ├─ view/            MainView、AgentListPane、DetailPane、CategoryTabs、PreviewPane
        └─ resources/       app.css、icons/
```

### 5.2 数据流

```
MainApp 启动
  → ScanService.scanAll()
      → 对每个 AgentScanner 调 isInstalled(home)
      → 已安装的调 scan(home) → AgentEnv
  → DetectService 汇总 findings
  → MainView 渲染 AgentEnv 列表
  → 用户点击条目 → PreviewPane 读取文件原文
  → 用户点击“导出 JSON” → JsonExporter 写文件
```

### 5.3 核心接口

```java
public interface AgentScanner {
    String agentId();                       // "claude" | "codex" | "opencode"
    String displayName();                   // "Claude Code"
    boolean isInstalled(Path home);
    AgentEnv scan(Path home) throws ScanException;
}
```

```java
public final class ScanService {
    public List<AgentEnv> scanAll(Path home);           // 逐个扫描，异常隔离
}
```

```java
public final class DetectService {
    public Findings detect(List<AgentEnv> agents);
}
```

### 5.4 错误处理

- 目录不存在：`installed=false`，不抛异常
- 文件不存在：跳过该配置项
- JSON / TOML 解析失败：捕获异常，生成 `ScanIssue(agentId, file, message)`，继续扫描其他文件
- 权限拒绝（`AccessDeniedException`）：记录 issue，不崩溃

---

## 6. 数据模型

```java
public record AgentEnv(
    String agentId,
    String displayName,
    Path root,
    boolean installed,
    List<Skill> skills,
    List<McpServer> mcpServers,
    List<ConfigFile> rules,
    List<Plugin> plugins,
    List<Hook> hooks,
    List<ScanIssue> issues
) {}

public record Skill(String name, String description, Path path) {}

public record McpServer(
    String name,
    String transport,      // "stdio" | "http" | "sse" | "unknown"
    String command,        // stdio 用，可能为 null
    String url,            // http/sse 用，可能为 null
    Path sourceFile
) {}

public record ConfigFile(String name, Path path, long sizeBytes, Instant modifiedAt) {}

public record Plugin(String name, String source, Path path) {}

public record Hook(String event, String matcher, String command, Path sourceFile) {}

public record ScanIssue(String agentId, Path file, String message) {}
```

```java
public record Findings(
    List<DuplicateSkill> duplicateSkills,
    List<McpConflict> mcpConflicts
) {}

public record DuplicateSkill(String name, List<String> agentIds) {}
public record McpConflict(String name, Map<String, String> definitionByAgent) {}
```

**设计约束**：

- 所有模型不可变（record）
- `Path` 使用绝对路径，展示时替换 home 为 `~`
- 五类列表永不为 null，空用 `List.of()`

---

## 7. Scanner 设计

### 7.1 能力矩阵（基于本机实测）

| 类别 | Claude Code | Codex | OpenCode |
|------|-------------|-------|----------|
| Skills | `~/.claude/skills/*/SKILL.md` | `~/.codex/skills/`（存在则扫描） | `~/.config/opencode/skills/*/SKILL.md` |
| MCP | `~/.claude.json` → 顶层 `mcpServers` | `~/.codex/config.toml` → `[mcp_servers.*]` | `~/.config/opencode/opencode.json` → `mcp` |
| 全局规则 | `~/.claude/CLAUDE.md` | `~/.codex/AGENTS.md` | `~/.config/opencode/AGENTS.md` |
| 插件 | `~/.claude/plugins/`（marketplaces / store） | `config.toml` → `[plugins."name@marketplace"]` | `opencode.json` → `plugins` + `~/.config/opencode/plugins/` |
| Hook | `~/.claude/settings.json` → `hooks`（19 类事件） | `~/.codex/hooks.json` → `hooks` + `config.toml` → `[hooks.state]` | **不支持** |

> 注：Codex 的 hook 配置同时出现在 `hooks.json` 和 `config.toml` 的 `[hooks.state]`；第一版以 `hooks.json` 为主，`config.toml` 的 `[hooks.state]` 只做存在性提示。

### 7.2 各 Scanner 细节

#### ClaudeScanner

| 项 | 来源 | 解析方式 |
|----|------|---------|
| Skills | `~/.claude/skills/*/SKILL.md` | 读 frontmatter 的 `name`、`description` |
| MCP | `~/.claude.json` 的 `mcpServers` | Jackson 解析；键为名称，值取 `command` / `args` / `url` / `type` |
| 规则 | `~/.claude/CLAUDE.md` | 只记录文件元信息 |
| 插件 | `~/.claude/plugins/` 子目录 | 目录名作为插件名；`store/`、`marketplaces/` 单独标注 |
| Hook | `~/.claude/settings.json` 的 `hooks` | 遍历事件键，提取 `matcher` 和 `command` |

#### CodexScanner

| 项 | 来源 | 解析方式 |
|----|------|---------|
| Skills | `~/.codex/skills/` | 若目录存在，扫描子目录 / SKILL.md |
| MCP | `config.toml` 的 `[mcp_servers.*]` | tomlj 解析；取 `command` / `args` / `url` |
| 规则 | `~/.codex/AGENTS.md` | 只记录元信息 |
| 插件 | `config.toml` 的 `[plugins."name@marketplace"]` | 键名拆成 name + marketplace |
| Hook | `~/.codex/hooks.json` 的 `hooks` | Jackson 解析；取事件、matcher、command |

#### OpencodeScanner

| 项 | 来源 | 解析方式 |
|----|------|---------|
| Skills | `~/.config/opencode/skills/*/SKILL.md` | 读 frontmatter |
| MCP | `opencode.json` 的 `mcp` | Jackson 解析；兼容 `command` 数组与远程 `url` |
| 规则 | `~/.config/opencode/AGENTS.md` | 只记录元信息 |
| 插件 | `opencode.json` 的 `plugins` + `plugins/` 目录 | 配置项与目录项合并，去重 |
| Hook | — | 固定返回空列表，UI 显示“该 Agent 不支持 hook” |

### 7.3 安装检测

| Agent | 判定已安装 |
|-------|-----------|
| Claude Code | `~/.claude` 目录存在 |
| Codex | `~/.codex` 目录存在 |
| OpenCode | `~/.config/opencode` 目录存在 |

未安装的 Agent 仍出现在左侧列表，标记为“未检测到”，右侧显示空状态。

---

## 8. 检测规则

### 8.1 重复 skill

- 以 `Skill.name()` 为键分组
- 出现在 ≥ 2 个 Agent 中即为重复
- 输出：`DuplicateSkill(name, [agentIds])`
- 不比较内容差异（第一版只报“重复”，不判断是否一致）

### 8.2 MCP 冲突

- 以 `McpServer.name()` 为键分组
- 出现在 ≥ 2 个 Agent 中，且 `command`/`url` 的归一化值不完全相同 → 冲突
- 归一化：trim、忽略大小写、忽略路径分隔符差异
- 输出：`McpConflict(name, Map<agentId, 定义摘要>)`

### 8.3 不做的检测

- 不检测配置漂移（需要历史快照，第二版）
- 不检测安全风险（需要规则库，第二版）

---

## 9. UI 设计

### 9.1 整体布局

```
┌──────────────────────────────────────────────────────┐
│ 顶栏：品牌 | 搜索 | 重新扫描 | 导出 JSON              │
├───────────────┬──────────────────────────────────────┤
│ 左栏           │ 主区                                 │
│ ● Claude Code │   Agent 头部（名称、路径、状态）      │
│ ● Codex       │   5 个指标卡                         │
│ ● OpenCode    │   Tab: MCP / Skills / 规则 / 插件 / Hook│
│ ○ 未检测到     │   内容区（表格 / 卡片 / 列表）        │
│               │   右侧详情抽屉（预览原文）            │
├───────────────┴──────────────────────────────────────┤
│ 状态栏：扫描时间 | 统计 | 版本                        │
└──────────────────────────────────────────────────────┘
```

### 9.2 组件

| 组件 | 实现 | 说明 |
|------|------|------|
| 顶栏 | `HBox` | 品牌、搜索框、重新扫描、导出按钮 |
| 左栏 | `ListView<AgentEnv>` + 自定义 cell | 状态点、名称、配置数 |
| Agent 头部 | `VBox` | 名称、路径、状态徽章 |
| 指标卡 | `HBox` × 5 | Skills / MCP / 规则 / 插件 / Hook 计数 |
| 分类 | `TabPane` | 五个 Tab，未支持的类别显示空状态 |
| MCP 列表 | `TableView<McpServer>` | 名称 / 传输 / 命令 / 状态 |
| Skills | `FlowPane` 卡片 | 名称、描述、来源 |
| 规则 / 插件 / Hook | `ListView` 或 `TableView` | 名称、路径、详情 |
| 预览抽屉 | 右侧 `TextArea`（只读、等宽） | 点击条目后显示文件原文 |
| 状态栏 | `HBox` | 扫描时间、统计、版本 |

### 9.3 交互

| 操作 | 行为 |
|------|------|
| 点击左侧 Agent | 右侧切换到该 Agent 的全部配置 |
| 切换 Tab | 显示对应类别 |
| 点击条目 | 右侧/底部预览抽屉显示文件原文（最大 1 MB，超出截断提示） |
| 点击“重新扫描” | 后台线程重新扫描，完成后刷新界面，按钮显示进度 |
| 点击“导出 JSON” | `FileChooser` 选择保存位置，写 JSON |
| 搜索框 | 过滤左侧 Agent 名称 |

### 9.4 视觉

- 深色主题，强调色 `#C9F26B`
- 背景 `#0A0C0E`，面板 `#0F1216`，边框 `#232A31`
- 路径、命令、计数使用等宽字体（`JetBrains Mono` 或系统 `Consolas`）
- 中文使用系统字体（`Microsoft YaHei UI` / `PingFang SC`）
- JavaFX CSS 文件：`ui/src/main/resources/app.css`

### 9.5 空状态与异常

- Agent 未安装：显示“未检测到该 Agent”，给出路径
- 类别不支持：显示“该 Agent 不支持此类配置”
- 扫描 issue：在状态栏显示“N 个文件解析失败”，点击查看详情

---

## 10. JSON 导出

### 10.1 文件结构

```json
{
  "schemaVersion": 1,
  "app": { "name": "AgentDoctor", "version": "0.1.0" },
  "scannedAt": "2026-12-05T11:30:00+08:00",
  "host": { "os": "windows", "home": "C:\\Users\\Admin" },
  "agents": [
    {
      "id": "claude",
      "displayName": "Claude Code",
      "root": "C:\\Users\\Admin\\.claude",
      "installed": true,
      "skills": [ { "name": "brainstorming", "description": "...", "path": "..." } ],
      "mcpServers": [ { "name": "github", "transport": "stdio", "command": "...", "url": null, "sourceFile": "..." } ],
      "rules": [ { "name": "CLAUDE.md", "path": "...", "sizeBytes": 4300, "modifiedAt": "..." } ],
      "plugins": [],
      "hooks": [],
      "issues": []
    }
  ],
  "findings": {
    "duplicateSkills": [ { "name": "pdf", "agents": ["claude", "opencode"] } ],
    "mcpConflicts": [ { "name": "github", "definitions": { "claude": "...", "codex": "..." } } ]
  }
}
```

### 10.2 约束

- 使用 Jackson，字段顺序固定
- `Path` 序列化为字符串
- 时间使用 ISO-8601
- 不导出文件原文（只导出元信息），避免报告过大和泄露内容

---

## 11. 打包与发布

### 11.1 构建

```bash
mvn -q clean package
```

产物：

- `core/target/core-0.1.0.jar`
- `ui/target/ui-0.1.0.jar`

### 11.2 打包

| 形态 | 命令 | 产物 |
|------|------|------|
| 绿色版 | `jpackage --type app-image` | `AgentDoctor/` 目录，内含 `AgentDoctor.exe` + 运行时 |
| 安装包 | `jpackage --type exe` | `AgentDoctor-0.1.0.exe` 安装向导（需 WiX Toolset） |

JavaFX 打包注意事项：

- 使用 Maven Shade 打 fat jar，或 `--module-path` 指定 JavaFX 模块
- 运行时包含：`java.base`、`java.desktop`、`javafx.controls`、`javafx.graphics`、`javafx.base`
- 图标：`ui/src/main/resources/icons/app.ico`

### 11.3 发布检查

- [ ] 绿色版和安装包都能启动
- [ ] 未签名 exe 的 SmartScreen 提示已在 README 说明
- [ ] Release 附 SHA256
- [ ] README 写明支持矩阵

---

## 12. 测试策略

### 12.1 单元测试（core）

- 每个 Scanner 用 fixture 目录测试：
  - `core/src/test/resources/fixtures/claude/`
  - `core/src/test/resources/fixtures/codex/`
  - `core/src/test/resources/fixtures/opencode/`
- 覆盖：正常解析、文件缺失、格式错误、空配置
- 检测逻辑：重复 skill、MCP 冲突的边界用例（1 个 Agent、2 个 Agent、3 个 Agent）

### 12.2 集成测试

- `ScanService` 对 fixture 根目录跑一遍，断言 AgentEnv 数量与字段

### 12.3 手动验收

- 在本机真实环境跑，核对五个 Tab 的内容与文件一致
- 点击预览，确认显示原文
- 导出 JSON，确认可被 `jq` 解析

### 12.4 只读验证

- 扫描前后对 `~/.claude`、`~/.codex`、`~/.config/opencode` 做文件哈希对比，确认无变化

---

## 13. 里程碑

| 里程碑 | 内容 | 预计 |
|--------|------|------|
| M1 | 父 POM + core/ui 骨架、模型、接口 | 1 天 |
| M2 | 三个 Scanner + fixture 单测 | 3~4 天 |
| M3 | 重复/冲突检测 + JSON 导出 + 单测 | 1~2 天 |
| M4 | JavaFX 界面（左栏、Tab、表格、预览） | 4~5 天 |
| M5 | 打包（绿色版 + 安装包）、README、Release | 1~2 天 |

**合计约 2 周**（按每天 4~6 小时有效开发估算）。

---

## 14. 风险与对策

| 风险 | 影响 | 对策 |
|------|------|------|
| jpackage 打包 JavaFX 配置复杂 | 卡在发布 | 先参考 `maven-jpackage-template`，或用 fat jar + `--module-path` |
| 未签名 exe 被 SmartScreen / 杀软拦截 | 用户不敢用 | README 说明 + 提供 SHA256；后续可考虑签名 |
| JavaFX 中文显示异常 | 界面发虚 | 显式设置 `Microsoft YaHei UI`，CSS 指定 `-fx-font-family` |
| 各 Agent 配置格式随版本变化 | Scanner 失效 | Scanner 做防御式解析，解析失败记 issue；README 注明支持版本 |
| 扫描大目录慢 | 启动卡顿 | 扫描放后台线程；限制预览文件大小 1 MB |
| Codex TOML 解析库兼容性 | MCP 读不到 | 用 tomlj；先只读，不写回 |

---

## 15. 目录结构（目标）

```
AgentDoctor/
├─ .gitignore
├─ README.md
├─ LICENSE
├─ pom.xml
├─ core/
│   ├─ pom.xml
│   └─ src/
│       ├─ main/java/dev/agentdoctor/core/
│       │   ├─ model/
│       │   ├─ scanner/
│       │   ├─ detect/
│       │   ├─ export/
│       │   └─ service/
│       └─ test/
│           ├─ java/dev/agentdoctor/core/
│           └─ resources/fixtures/
├─ ui/
│   ├─ pom.xml
│   └─ src/main/
│       ├─ java/dev/agentdoctor/ui/
│       └─ resources/
└─ docs/
    └─ superpowers/specs/
        └─ 2026-12-05-agentdoctor-design.md
```

---

## 附录 A：配置位置速查（本机实测）

| Agent | 全局目录 | MCP 位置 | 规则文件 | Hook 位置 |
|-------|---------|---------|---------|-----------|
| Claude Code | `~/.claude/` | `~/.claude.json` → `mcpServers` | `~/.claude/CLAUDE.md` | `~/.claude/settings.json` → `hooks` |
| Codex | `~/.codex/` | `~/.codex/config.toml` → `[mcp_servers.*]` | `~/.codex/AGENTS.md` | `~/.codex/hooks.json` |
| OpenCode | `~/.config/opencode/` | `opencode.json` → `mcp` | `~/.config/opencode/AGENTS.md` | 不支持 |

## 附录 B：术语

| 术语 | 含义 |
|------|------|
| Agent | AI 编程助手（Claude Code、Codex、OpenCode） |
| Skill | Agent 的可复用能力包，通常含 `SKILL.md` |
| MCP | Model Context Protocol，Agent 连接外部工具/数据的协议 |
| 全局规则 | Agent 每次会话都加载的指令文件（CLAUDE.md / AGENTS.md） |
| 插件 | Agent 的扩展包（plugin） |
| Hook | 在特定事件前后触发的脚本（如 PreToolUse） |
