package dev.agentdoctor.ui.view;

import java.util.List;
import java.util.Locale;

/** Short, human-readable explanations for configuration entries. */
public final class ItemDescriptionCatalog {

    private ItemDescriptionCatalog() {
    }

    public record Description(String category, String title, String summary, List<String> details) {
        public Description {
            details = details == null ? List.of() : List.copyOf(details);
        }
    }

    public static Description mcp(String name, String transport) {
        String key = normalize(name);
        return switch (key) {
            case "context7" -> description("MCP", name,
                    "查询最新的库、框架和 API 文档，帮助 Agent 根据当前版本生成更准确的代码。",
                    "查询指定库的当前文档", "返回 API 用法和版本信息", "减少过期示例导致的错误");
            case "github" -> description("MCP", name,
                    "让 Agent 通过 MCP 访问 GitHub 仓库、Issue、Pull Request 和代码信息。",
                    "读取仓库和代码信息", "查看或管理 Issue 与 Pull Request", "需要有效的 GitHub 授权");
            case "mysql" -> description("MCP", name,
                    "让 Agent 连接 MySQL 数据库并执行受支持的查询操作。",
                    "读取数据库结构和数据", "辅助编写与检查 SQL", "数据库权限由 MCP 配置决定");
            case "playwright" -> description("MCP", name,
                    "让 Agent 驱动浏览器，执行页面操作、表单填写和端到端检查。",
                    "打开和操作网页", "执行 UI 流程验证", "需要浏览器运行环境");
            case "chrome-devtools", "chrome devtools" -> description("MCP", name,
                    "提供浏览器开发者工具能力，用于查看 Console、网络请求和性能信息。",
                    "诊断网页 Console 错误", "检查网络请求", "分析页面性能");
            case "windows-mcp" -> description("MCP", name,
                    "让 Agent 在 Windows 桌面上读取界面并执行受支持的桌面操作。",
                    "查看窗口和控件", "点击、输入和启动程序", "仅使用配置中允许的工具");
            case "node_repl", "node-repl" -> description("MCP", name,
                    "提供临时 JavaScript 执行环境，用于快速验证代码和数据处理逻辑。",
                    "运行临时 JavaScript", "检查数据转换结果", "不会自动修改项目文件");
            default -> description("MCP", name,
                    "通过 " + safeTransport(transport) + " 为 Agent 提供额外的工具或数据访问能力。",
                    "查看该 MCP 的配置命令或 URL", "实际能力取决于 MCP 服务本身");
        };
    }

    public static Description skill(String name, String existingDescription) {
        String summary = switch (normalize(name)) {
            case "brainstorming" -> "在开始创意工作或功能开发前，帮助明确需求、比较方案并形成设计。";
            case "dispatching-parallel-agents" -> "在多个相互独立的任务之间分配工作，提高并行处理效率。";
            case "docx", "documents:documents" -> "读取、创建和编辑 Word 文档，支持样式、批注和修订。";
            case "executing-plans" -> "按照已经批准的实施计划逐项执行，并在阶段之间进行验证。";
            case "find-skills" -> "根据用户需求查找、推荐和安装合适的技能。";
            case "finishing-a-development-branch" -> "开发完成后，协助选择合并、提交 PR、保留或清理分支。";
            case "frontend-design" -> "设计和实现具有明确视觉风格、可用性和完成度的前端界面。";
            case "orca-computer-use" -> "通过 Orca 控制桌面应用和外部浏览器，完成需要 GUI 的操作。";
            case "orchestration" -> "拆分并协调多个 Agent 或工作区，管理并行任务和依赖关系。";
            case "pdf", "pdf:pdf" -> "读取、提取、创建、合并、拆分和检查 PDF 文件。";
            case "pptx" -> "创建、编辑和分析 PowerPoint 演示文稿。";
            case "receiving-code-review" -> "审慎分析代码评审意见，验证其技术合理性后再决定是否修改。";
            case "requesting-code-review" -> "在重要改动或合并前请求代码复查，确认实现满足要求。";
            case "skill-creator" -> "创建、修改、评估和优化可复用的 Agent 技能。";
            case "subagent-driven-development" -> "按照实施计划把独立任务交给子 Agent，并逐项复查结果。";
            case "systematic-debugging" -> "遇到 bug、测试失败或异常行为时，先定位根因再修复。";
            case "test-driven-development" -> "先编写会失败的测试，再实现最小代码使测试通过。";
            case "using-git-worktrees" -> "为需要隔离的功能工作创建和管理 Git worktree。";
            case "using-superpowers" -> "在开始任务时检查并按要求加载适用技能和工作流程。";
            case "verification-before-completion" -> "在声称完成、修复或通过前，运行新鲜验证并依据证据结论。";
            case "writing-plans" -> "把需求拆解为可执行的实现计划，并明确文件、步骤和验证方式。";
            case "writing-skills" -> "创建、编辑和验证技能说明及其配套资源。";
            case "xlsx" -> "创建、编辑、分析和可视化 Excel、CSV、TSV 等表格文件。";
            default -> "为 Agent 提供一组可复用的工作方法、约束和操作指南。";
        };
        return description("Skill", name, summary,
                "在满足触发条件时提供专门的工作流程", "通常通过 SKILL.md 维护", "点击后可查看原文");
    }

    public static Description plugin(String name, String source) {
        return description("插件", name,
                "为 Agent 扩展额外的能力、集成或配置入口。",
                "扩展 Agent 的功能范围", "具体能力由插件实现决定", "来源：" + (source == null ? "未知" : source));
    }

    public static Description hook(String event, String matcher, String command) {
        String match = matcher == null || matcher.isBlank() ? "所有匹配事件" : matcher;
        return description("Hook", event,
                "在 Agent 生命周期中的特定事件发生时自动执行命令。",
                "触发事件：" + (event == null ? "未知" : event), "匹配条件：" + match,
                "执行命令：" + (command == null || command.isBlank() ? "未设置" : command));
    }

    private static Description description(String category, String title, String summary, String... details) {
        return new Description(category, title == null || title.isBlank() ? "未命名条目" : title,
                summary, List.of(details));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String safeTransport(String transport) {
        return transport == null || transport.isBlank() ? "当前传输方式" : transport;
    }
}
