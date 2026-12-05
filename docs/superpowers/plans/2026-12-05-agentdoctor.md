# AgentDoctor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a read-only JavaFX desktop app that aggregates Claude Code, Codex, and OpenCode skills, MCP servers, rules, plugins, and hooks into one view.

**Architecture:** Multi-module Maven project: `core` is pure Java (models, scanner adapters, detectors, JSON exporter), `ui` is JavaFX and renders `AgentEnv` records produced by `core`. Each scanner maps one agent's config into the unified model; scan failures are isolated as `ScanIssue` instead of aborting.

**Tech Stack:** Java 21, JavaFX 21, Maven, Jackson 2.17, tomlj 1.1, JUnit 5.

**Design doc:** `docs/superpowers/specs/2026-12-05-agentdoctor-design.md`

---

## File Structure

```
AgentDoctor/
├─ pom.xml                                  parent POM
├─ core/
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/dev/agentdoctor/core/
│     │  ├─ model/        AgentEnv, Skill, McpServer, ConfigFile, Plugin, Hook, ScanIssue,
│     │  │                 Findings, DuplicateSkill, McpConflict
│     │  ├─ scanner/      AgentScanner, ScanException, Frontmatter, ClaudeScanner,
│     │  │                 CodexScanner, OpencodeScanner, ScannerRegistry
│     │  ├─ detect/       DuplicateDetector, McpConflictDetector
│     │  ├─ export/       JsonExporter
│     │  └─ service/      ScanService
│     └─ test/
│        ├─ java/dev/agentdoctor/core/...
│        └─ resources/fixtures/{claude,codex,opencode}/
└─ ui/
   ├─ pom.xml
   └─ src/main/
      ├─ java/dev/agentdoctor/ui/
      │  ├─ MainApp.java
      │  └─ view/         MainView, AgentListCell, DetailPane, CategoryTabs, PreviewPane
      └─ resources/       app.css, icons/app.ico
```

---

## Task 1: Maven multi-module skeleton

**Files:**
- Create: `pom.xml`
- Create: `core/pom.xml`
- Create: `ui/pom.xml`

- [ ] **Step 1: Create parent POM**

`pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>dev.agentdoctor</groupId>
  <artifactId>agentdoctor-parent</artifactId>
  <version>0.1.0</version>
  <packaging>pom</packaging>

  <modules>
    <module>core</module>
    <module>ui</module>
  </modules>

  <properties>
    <maven.compiler.release>21</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <jackson.version>2.17.2</jackson.version>
    <junit.version>5.10.3</junit.version>
    <javafx.version>21.0.4</javafx.version>
  </properties>

  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
        <version>${jackson.version}</version>
      </dependency>
      <dependency>
        <groupId>com.fasterxml.jackson.datatype</groupId>
        <artifactId>jackson-datatype-jsr310</artifactId>
        <version>${jackson.version}</version>
      </dependency>
      <dependency>
        <groupId>org.tomlj</groupId>
        <artifactId>tomlj</artifactId>
        <version>1.1.1</version>
      </dependency>
      <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <version>${junit.version}</version>
        <scope>test</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>

  <build>
    <pluginManagement>
      <plugins>
        <plugin>
          <groupId>org.apache.maven.plugins</groupId>
          <artifactId>maven-compiler-plugin</artifactId>
          <version>3.13.0</version>
        </plugin>
        <plugin>
          <groupId>org.apache.maven.plugins</groupId>
          <artifactId>maven-surefire-plugin</artifactId>
          <version>3.2.5</version>
        </plugin>
      </plugins>
    </pluginManagement>
  </build>
</project>
```

- [ ] **Step 2: Create core POM**

`core/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>dev.agentdoctor</groupId>
    <artifactId>agentdoctor-parent</artifactId>
    <version>0.1.0</version>
  </parent>
  <artifactId>agentdoctor-core</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.fasterxml.jackson.core</groupId>
      <artifactId>jackson-databind</artifactId>
    </dependency>
    <dependency>
      <groupId>com.fasterxml.jackson.datatype</groupId>
      <artifactId>jackson-datatype-jsr310</artifactId>
    </dependency>
    <dependency>
      <groupId>org.tomlj</groupId>
      <artifactId>tomlj</artifactId>
    </dependency>
    <dependency>
      <groupId>org.junit.jupiter</groupId>
      <artifactId>junit-jupiter</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>
</project>
```

- [ ] **Step 3: Create ui POM**

`ui/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>dev.agentdoctor</groupId>
    <artifactId>agentdoctor-parent</artifactId>
    <version>0.1.0</version>
  </parent>
  <artifactId>agentdoctor-ui</artifactId>

  <dependencies>
    <dependency>
      <groupId>dev.agentdoctor</groupId>
      <artifactId>agentdoctor-core</artifactId>
      <version>${project.version}</version>
    </dependency>
    <dependency>
      <groupId>org.openjfx</groupId>
      <artifactId>javafx-controls</artifactId>
      <version>${javafx.version}</version>
    </dependency>
    <dependency>
      <groupId>org.junit.jupiter</groupId>
      <artifactId>junit-jupiter</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.openjfx</groupId>
        <artifactId>javafx-maven-plugin</artifactId>
        <version>0.0.8</version>
        <configuration>
          <mainClass>dev.agentdoctor.ui.MainApp</mainClass>
        </configuration>
      </plugin>
    </plugins>
  </build>
</project>
```

- [ ] **Step 4: Verify the build**

Run: `mvn -q -DskipTests package`

Expected: BUILD SUCCESS (no sources yet; modules compile as empty jars).

- [ ] **Step 5: Commit**

```bash
git add pom.xml core/pom.xml ui/pom.xml
git commit -m "build: add maven multi-module skeleton"
```

---

## Task 2: Core data model

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/model/Skill.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/McpServer.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/ConfigFile.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/Plugin.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/Hook.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/ScanIssue.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/AgentEnv.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/Findings.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/DuplicateSkill.java`
- Create: `core/src/main/java/dev/agentdoctor/core/model/McpConflict.java`
- Test: `core/src/test/java/dev/agentdoctor/core/model/ModelTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/model/ModelTest.java`:

```java
package dev.agentdoctor.core.model;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void recordsKeepTheirValues() {
        Path p = Path.of("C:/tmp/skill");
        Skill skill = new Skill("pdf", "process pdfs", p);
        assertEquals("pdf", skill.name());
        assertEquals("process pdfs", skill.description());
        assertEquals(p, skill.path());

        McpServer mcp = new McpServer("github", "stdio", "npx -y x", null, p);
        assertEquals("github", mcp.name());
        assertEquals("stdio", mcp.transport());
        assertEquals("npx -y x", mcp.command());
        assertNull(mcp.url());
    }

    @Test
    void agentEnvFactoryForNotInstalledHasEmptyLists() {
        AgentEnv env = AgentEnv.notInstalled("claude", "Claude Code", Path.of("C:/tmp"));
        assertFalse(env.installed());
        assertTrue(env.skills().isEmpty());
        assertTrue(env.mcpServers().isEmpty());
        assertTrue(env.rules().isEmpty());
        assertTrue(env.plugins().isEmpty());
        assertTrue(env.hooks().isEmpty());
        assertTrue(env.issues().isEmpty());
    }

    @Test
    void findingsHoldLists() {
        DuplicateSkill d = new DuplicateSkill("pdf", List.of("claude", "opencode"));
        McpConflict c = new McpConflict("github", Map.of("claude", "a", "codex", "b"));
        Findings f = new Findings(List.of(d), List.of(c));
        assertEquals(1, f.duplicateSkills().size());
        assertEquals(1, f.mcpConflicts().size());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ModelTest`

Expected: FAIL — `Skill` / `AgentEnv` / `Findings` do not exist.

- [ ] **Step 3: Write the model**

`Skill.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record Skill(String name, String description, Path path) {}
```

`McpServer.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record McpServer(String name, String transport, String command, String url, Path sourceFile) {}
```

`ConfigFile.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;
import java.time.Instant;

public record ConfigFile(String name, Path path, long sizeBytes, Instant modifiedAt) {}
```

`Plugin.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record Plugin(String name, String source, Path path) {}
```

`Hook.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record Hook(String event, String matcher, String command, Path sourceFile) {}
```

`ScanIssue.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;

public record ScanIssue(String agentId, Path file, String message) {}
```

`DuplicateSkill.java`:

```java
package dev.agentdoctor.core.model;

import java.util.List;

public record DuplicateSkill(String name, List<String> agents) {}
```

`McpConflict.java`:

```java
package dev.agentdoctor.core.model;

import java.util.Map;

public record McpConflict(String name, Map<String, String> definitions) {}
```

`Findings.java`:

```java
package dev.agentdoctor.core.model;

import java.util.List;

public record Findings(List<DuplicateSkill> duplicateSkills, List<McpConflict> mcpConflicts) {}
```

`AgentEnv.java`:

```java
package dev.agentdoctor.core.model;

import java.nio.file.Path;
import java.util.List;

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
) {

    public AgentEnv {
        skills = skills == null ? List.of() : List.copyOf(skills);
        mcpServers = mcpServers == null ? List.of() : List.copyOf(mcpServers);
        rules = rules == null ? List.of() : List.copyOf(rules);
        plugins = plugins == null ? List.of() : List.copyOf(plugins);
        hooks = hooks == null ? List.of() : List.copyOf(hooks);
        issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public static AgentEnv notInstalled(String agentId, String displayName, Path root) {
        return new AgentEnv(agentId, displayName, root, false,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ModelTest`

Expected: PASS (3 tests).

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/model core/src/test/java/dev/agentdoctor/core/model/ModelTest.java
git commit -m "feat(core): add unified agent config model"
```

---

## Task 3: Scanner interface and scan service

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/AgentScanner.java`
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/ScanException.java`
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/ScannerRegistry.java`
- Create: `core/src/main/java/dev/agentdoctor/core/service/ScanService.java`
- Test: `core/src/test/java/dev/agentdoctor/core/service/ScanServiceTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/service/ScanServiceTest.java`:

```java
package dev.agentdoctor.core.service;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.scanner.AgentScanner;
import dev.agentdoctor.core.scanner.ScannerRegistry;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScanServiceTest {

    @Test
    void notInstalledScannerProducesNotInstalledEnv() {
        AgentScanner scanner = new AgentScanner() {
            public String agentId() { return "fake"; }
            public String displayName() { return "Fake"; }
            public boolean isInstalled(Path home) { return false; }
            public AgentEnv scan(Path home) { throw new AssertionError("must not scan"); }
        };
        ScanService service = new ScanService(new ScannerRegistry(List.of(scanner)));
        List<AgentEnv> envs = service.scanAll(Path.of("C:/tmp"));
        assertEquals(1, envs.size());
        assertFalse(envs.get(0).installed());
        assertEquals("fake", envs.get(0).agentId());
    }

    @Test
    void scannerExceptionIsIsolated() {
        AgentScanner scanner = new AgentScanner() {
            public String agentId() { return "broken"; }
            public String displayName() { return "Broken"; }
            public boolean isInstalled(Path home) { return true; }
            public AgentEnv scan(Path home) { throw new RuntimeException("boom"); }
        };
        ScanService service = new ScanService(new ScannerRegistry(List.of(scanner)));
        List<AgentEnv> envs = service.scanAll(Path.of("C:/tmp"));
        assertEquals(1, envs.size());
        assertTrue(envs.get(0).installed());
        assertFalse(envs.get(0).issues().isEmpty());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ScanServiceTest`

Expected: FAIL — `AgentScanner` / `ScanService` do not exist.

- [ ] **Step 3: Write the interface and service**

`AgentScanner.java`:

```java
package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;

import java.nio.file.Path;

public interface AgentScanner {
    String agentId();
    String displayName();
    boolean isInstalled(Path home);
    AgentEnv scan(Path home) throws ScanException;
}
```

`ScanException.java`:

```java
package dev.agentdoctor.core.scanner;

public class ScanException extends Exception {
    public ScanException(String message) { super(message); }
    public ScanException(String message, Throwable cause) { super(message, cause); }
}
```

`ScannerRegistry.java`:

```java
package dev.agentdoctor.core.scanner;

import java.util.List;

public final class ScannerRegistry {
    private final List<AgentScanner> scanners;

    public ScannerRegistry(List<AgentScanner> scanners) {
        this.scanners = List.copyOf(scanners);
    }

    public List<AgentScanner> all() {
        return scanners;
    }
}
```

`ScanService.java`:

```java
package dev.agentdoctor.core.service;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.ScanIssue;
import dev.agentdoctor.core.scanner.AgentScanner;
import dev.agentdoctor.core.scanner.ScannerRegistry;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ScanService {
    private final ScannerRegistry registry;

    public ScanService(ScannerRegistry registry) {
        this.registry = registry;
    }

    public List<AgentEnv> scanAll(Path home) {
        List<AgentEnv> result = new ArrayList<>();
        for (AgentScanner scanner : registry.all()) {
            if (!scanner.isInstalled(home)) {
                result.add(AgentEnv.notInstalled(scanner.agentId(), scanner.displayName(),
                        home.resolve("." + scanner.agentId())));
                continue;
            }
            try {
                result.add(scanner.scan(home));
            } catch (Exception e) {
                result.add(new AgentEnv(scanner.agentId(), scanner.displayName(), home, true,
                        List.of(), List.of(), List.of(), List.of(), List.of(),
                        List.of(new ScanIssue(scanner.agentId(), home, e.getMessage()))));
            }
        }
        return result;
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ScanServiceTest`

Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner core/src/main/java/dev/agentdoctor/core/service core/src/test/java/dev/agentdoctor/core/service/ScanServiceTest.java
git commit -m "feat(core): add scanner interface and isolated scan service"
```

---

## Task 4: SKILL.md frontmatter parser

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/Frontmatter.java`
- Test: `core/src/test/java/dev/agentdoctor/core/scanner/FrontmatterTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/scanner/FrontmatterTest.java`:

```java
package dev.agentdoctor.core.scanner;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FrontmatterTest {

    @Test
    void parsesNameAndDescription() {
        String text = "---\nname: pdf\ndescription: Process PDF files\n---\n# Body\n";
        Map<String, String> m = Frontmatter.parse(text);
        assertEquals("pdf", m.get("name"));
        assertEquals("Process PDF files", m.get("description"));
    }

    @Test
    void returnsEmptyWhenNoFrontmatter() {
        assertTrue(Frontmatter.parse("# Just markdown").isEmpty());
    }

    @Test
    void ignoresLinesWithoutColon() {
        String text = "---\nname: x\nnonsense\n---\n";
        assertEquals(Map.of("name", "x"), Frontmatter.parse(text));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=FrontmatterTest`

Expected: FAIL — `Frontmatter` does not exist.

- [ ] **Step 3: Implement the parser**

`core/src/main/java/dev/agentdoctor/core/scanner/Frontmatter.java`:

```java
package dev.agentdoctor.core.scanner;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Frontmatter {

    private Frontmatter() {}

    public static Map<String, String> parse(String text) {
        Map<String, String> result = new LinkedHashMap<>();
        if (text == null || !text.startsWith("---")) {
            return result;
        }
        int end = text.indexOf("\n---", 3);
        if (end < 0) {
            return result;
        }
        String block = text.substring(3, end);
        for (String line : block.split("\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                result.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
            }
        }
        return result;
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=FrontmatterTest`

Expected: PASS (3 tests).

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/Frontmatter.java core/src/test/java/dev/agentdoctor/core/scanner/FrontmatterTest.java
git commit -m "feat(core): parse SKILL.md frontmatter"
```

---

## Task 5: ClaudeScanner — skills

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java`
- Create: `core/src/test/resources/fixtures/claude/.claude/skills/pdf/SKILL.md`
- Test: `core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java`

- [ ] **Step 1: Create fixture**

`core/src/test/resources/fixtures/claude/.claude/skills/pdf/SKILL.md`:

```markdown
---
name: pdf
description: Process PDF files
---
# PDF skill
```

- [ ] **Step 2: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java`:

```java
package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ClaudeScannerTest {

    private final ClaudeScanner scanner = new ClaudeScanner();

    @Test
    void detectsInstallByDirectory() {
        Path home = Path.of("src/test/resources/fixtures/claude");
        assertTrue(scanner.isInstalled(home));

        Path empty = Path.of("src/test/resources/fixtures/none");
        assertFalse(scanner.isInstalled(empty));
    }

    @Test
    void readsSkillsFromGlobalDirectory() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scanSkillsOnly(home);
        assertEquals(1, env.skills().size());
        assertEquals("pdf", env.skills().get(0).name());
        assertEquals("Process PDF files", env.skills().get(0).description());
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest`

Expected: FAIL — `ClaudeScanner` does not exist.

- [ ] **Step 4: Implement skills scanning**

`core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java`:

```java
package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Skill;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public class ClaudeScanner implements AgentScanner {

    @Override
    public String agentId() { return "claude"; }

    @Override
    public String displayName() { return "Claude Code"; }

    @Override
    public boolean isInstalled(Path home) {
        return Files.isDirectory(home.resolve(".claude"));
    }

    @Override
    public AgentEnv scan(Path home) {
        return scanSkillsOnly(home);
    }

    AgentEnv scanSkillsOnly(Path home) {
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    List<Skill> scanSkills(Path home) {
        Path dir = home.resolve(".claude/skills");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Skill> skills = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(skillDir -> readSkill(skillDir).ifPresent(skills::add));
        } catch (IOException ignored) {
            // directory becomes unreadable; return what we have
        }
        return skills;
    }

    private Optional<Skill> readSkill(Path skillDir) {
        Path md = skillDir.resolve("SKILL.md");
        if (!Files.isRegularFile(md)) {
            return Optional.empty();
        }
        try {
            Map<String, String> fm = Frontmatter.parse(Files.readString(md));
            String name = fm.getOrDefault("name", skillDir.getFileName().toString());
            String description = fm.getOrDefault("description", "");
            return Optional.of(new Skill(name, description, md));
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest`

Expected: PASS (2 tests).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java core/src/test/resources/fixtures/claude core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java
git commit -m "feat(core): scan claude skills"
```

---

## Task 6: ClaudeScanner — MCP

**Files:**
- Modify: `core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java`
- Create: `core/src/test/resources/fixtures/claude/.claude.json`
- Modify: `core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java`

- [ ] **Step 1: Create fixture**

`core/src/test/resources/fixtures/claude/.claude.json`:

```json
{
  "mcpServers": {
    "github": {
      "type": "stdio",
      "command": "npx",
      "args": ["-y", "@modelcontextprotocol/server-github"]
    },
    "context7": {
      "type": "http",
      "url": "https://mcp.context7.com/mcp"
    }
  }
}
```

- [ ] **Step 2: Add failing test**

Append to `ClaudeScannerTest`:

```java
    @Test
    void readsMcpServersFromClaudeJson() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scan(home);
        assertEquals(2, env.mcpServers().size());
        assertEquals("github", env.mcpServers().get(0).name());
        assertEquals("stdio", env.mcpServers().get(0).transport());
        assertEquals("npx -y @modelcontextprotocol/server-github",
                env.mcpServers().get(0).command());
        assertEquals("http", env.mcpServers().get(1).transport());
        assertEquals("https://mcp.context7.com/mcp", env.mcpServers().get(1).url());
    }
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest#readsMcpServersFromClaudeJson`

Expected: FAIL — expected 2 but was 0.

- [ ] **Step 4: Implement MCP scanning**

Add imports and methods to `ClaudeScanner`:

```java
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.McpServer;

import java.util.Iterator;
import java.util.Map.Entry;
import java.util.stream.Collectors;
```

Replace `scan(Path home)` body:

```java
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public AgentEnv scan(Path home) {
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(home), List.of(), List.of(), List.of(), List.of());
    }

    List<McpServer> scanMcp(Path home) {
        Path file = home.resolve(".claude.json");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            JsonNode root = mapper.readTree(file.toFile());
            JsonNode servers = root.path("mcpServers");
            List<McpServer> result = new ArrayList<>();
            if (servers.isObject()) {
                Iterator<Entry<String, JsonNode>> it = servers.fields();
                while (it.hasNext()) {
                    Entry<String, JsonNode> entry = it.next();
                    JsonNode v = entry.getValue();
                    String transport = v.path("type").asText("stdio");
                    String command = null;
                    if (v.path("command").isTextual()) {
                        String joined = joinCommand(v.path("command").asText(), v.path("args"));
                        command = joined;
                    }
                    String url = v.path("url").asText(null);
                    result.add(new McpServer(entry.getKey(), transport, command, url, file));
                }
            }
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    private String joinCommand(String command, JsonNode args) {
        if (!args.isArray() || args.isEmpty()) {
            return command;
        }
        return command + " " + java.util.stream.StreamSupport
                .stream(args.spliterator(), false)
                .map(JsonNode::asText)
                .collect(Collectors.joining(" "));
    }
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest`

Expected: PASS (3 tests).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java core/src/test/resources/fixtures/claude/.claude.json core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java
git commit -m "feat(core): scan claude mcp servers"
```

---

## Task 7: ClaudeScanner — rules and plugins

**Files:**
- Modify: `core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java`
- Create: `core/src/test/resources/fixtures/claude/.claude/CLAUDE.md`
- Create: `core/src/test/resources/fixtures/claude/.claude/plugins/store/demo-plugin/plugin.json`
- Modify: `core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java`

- [ ] **Step 1: Create fixtures**

`core/src/test/resources/fixtures/claude/.claude/CLAUDE.md`:

```markdown
# Global rules
```

`core/src/test/resources/fixtures/claude/.claude/plugins/store/demo-plugin/plugin.json`:

```json
{ "name": "demo-plugin", "version": "1.0.0" }
```

- [ ] **Step 2: Add failing test**

Append to `ClaudeScannerTest`:

```java
    @Test
    void readsRulesAndPlugins() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scan(home);
        assertEquals(1, env.rules().size());
        assertEquals("CLAUDE.md", env.rules().get(0).name());
        assertTrue(env.plugins().stream().anyMatch(p -> p.name().equals("store")));
    }
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest#readsRulesAndPlugins`

Expected: FAIL — expected 1 rule but was 0.

- [ ] **Step 4: Implement rules and plugins**

Add imports:

```java
import dev.agentdoctor.core.model.ConfigFile;
import dev.agentdoctor.core.model.Plugin;
import java.time.Instant;
```

Update `scan`:

```java
    public AgentEnv scan(Path home) {
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(home), scanRules(home),
                scanPlugins(home), List.of(), List.of());
    }

    List<ConfigFile> scanRules(Path home) {
        Path md = home.resolve(".claude/CLAUDE.md");
        if (!Files.isRegularFile(md)) {
            return List.of();
        }
        try {
            return List.of(new ConfigFile("CLAUDE.md", md,
                    Files.size(md), Files.getLastModifiedTime(md).toInstant()));
        } catch (IOException e) {
            return List.of();
        }
    }

    List<Plugin> scanPlugins(Path home) {
        Path dir = home.resolve(".claude/plugins");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Plugin> result = new ArrayList<>();
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(p -> result.add(new Plugin(p.getFileName().toString(), "claude", p)));
        } catch (IOException ignored) {
            // ignore unreadable directory
        }
        return result;
    }
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest`

Expected: PASS (4 tests).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java core/src/test/resources/fixtures/claude/.claude core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java
git commit -m "feat(core): scan claude rules and plugins"
```

---

## Task 8: ClaudeScanner — hooks

**Files:**
- Modify: `core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java`
- Create: `core/src/test/resources/fixtures/claude/.claude/settings.json`
- Modify: `core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java`

- [ ] **Step 1: Create fixture**

`core/src/test/resources/fixtures/claude/.claude/settings.json`:

```json
{
  "hooks": {
    "PreToolUse": [
      {
        "matcher": "Bash",
        "hooks": [
          { "type": "command", "command": "echo pre-tool" }
        ]
      }
    ]
  }
}
```

- [ ] **Step 2: Add failing test**

Append to `ClaudeScannerTest`:

```java
    @Test
    void readsHooksFromSettings() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/claude");
        AgentEnv env = scanner.scan(home);
        assertEquals(1, env.hooks().size());
        assertEquals("PreToolUse", env.hooks().get(0).event());
        assertEquals("Bash", env.hooks().get(0).matcher());
        assertEquals("echo pre-tool", env.hooks().get(0).command());
    }
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest#readsHooksFromSettings`

Expected: FAIL — expected 1 hook but was 0.

- [ ] **Step 4: Implement hooks**

Add import:

```java
import dev.agentdoctor.core.model.Hook;
```

Update `scan`:

```java
    public AgentEnv scan(Path home) {
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(home), scanRules(home),
                scanPlugins(home), scanHooks(home), List.of());
    }

    List<Hook> scanHooks(Path home) {
        Path file = home.resolve(".claude/settings.json");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<Hook> result = new ArrayList<>();
        try {
            JsonNode root = mapper.readTree(file.toFile());
            JsonNode hooks = root.path("hooks");
            if (hooks.isObject()) {
                Iterator<Entry<String, JsonNode>> events = hooks.fields();
                while (events.hasNext()) {
                    Entry<String, JsonNode> event = events.next();
                    for (JsonNode matcher : event.getValue()) {
                        String matcherText = matcher.path("matcher").asText("");
                        for (JsonNode hook : matcher.path("hooks")) {
                            result.add(new Hook(event.getKey(), matcherText,
                                    hook.path("command").asText(""), file));
                        }
                    }
                }
            }
        } catch (Exception e) {
            return List.of();
        }
        return result;
    }
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ClaudeScannerTest`

Expected: PASS (5 tests).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/ClaudeScanner.java core/src/test/resources/fixtures/claude/.claude/settings.json core/src/test/java/dev/agentdoctor/core/scanner/ClaudeScannerTest.java
git commit -m "feat(core): scan claude hooks"
```

---

## Task 9: CodexScanner — MCP and plugins

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/CodexScanner.java`
- Create: `core/src/test/resources/fixtures/codex/.codex/config.toml`
- Test: `core/src/test/java/dev/agentdoctor/core/scanner/CodexScannerTest.java`

- [ ] **Step 1: Create fixture**

`core/src/test/resources/fixtures/codex/.codex/config.toml`:

```toml
[mcp_servers.github]
command = "npx"
args = ["-y", "@modelcontextprotocol/server-github"]

[mcp_servers.context7]
url = "https://mcp.context7.com/mcp"

[plugins."demo@openai-bundled"]
enabled = true
```

- [ ] **Step 2: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/scanner/CodexScannerTest.java`:

```java
package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CodexScannerTest {

    private final CodexScanner scanner = new CodexScanner();

    @Test
    void readsMcpAndPluginsFromToml() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/codex");
        AgentEnv env = scanner.scan(home);
        assertEquals(2, env.mcpServers().size());
        assertEquals("github", env.mcpServers().get(0).name());
        assertEquals("npx -y @modelcontextprotocol/server-github",
                env.mcpServers().get(0).command());
        assertEquals("https://mcp.context7.com/mcp", env.mcpServers().get(1).url());
        assertEquals(1, env.plugins().size());
        assertEquals("demo", env.plugins().get(0).name());
        assertEquals("openai-bundled", env.plugins().get(0).source());
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=CodexScannerTest`

Expected: FAIL — `CodexScanner` does not exist.

- [ ] **Step 4: Implement Codex MCP and plugins**

`core/src/main/java/dev/agentdoctor/core/scanner/CodexScanner.java`:

```java
package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import org.tomlj.Toml;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class CodexScanner implements AgentScanner {

    @Override
    public String agentId() { return "codex"; }

    @Override
    public String displayName() { return "Codex"; }

    @Override
    public boolean isInstalled(Path home) {
        return Files.isDirectory(home.resolve(".codex"));
    }

    @Override
    public AgentEnv scan(Path home) {
        TomlParseResult toml = parse(home.resolve(".codex/config.toml"));
        return new AgentEnv(agentId(), displayName(), home, true,
                List.of(), scanMcp(toml, home), List.of(),
                scanPlugins(toml, home), List.of(), List.of());
    }

    TomlParseResult parse(Path file) {
        if (!Files.isRegularFile(file)) {
            return Toml.parse("");
        }
        try {
            return Toml.parse(file);
        } catch (Exception e) {
            return Toml.parse("");
        }
    }

    List<McpServer> scanMcp(TomlParseResult toml, Path home) {
        TomlTable table = toml.getTable("mcp_servers");
        if (table == null) {
            return List.of();
        }
        Path source = home.resolve(".codex/config.toml");
        List<McpServer> result = new ArrayList<>();
        for (String name : table.keySet()) {
            TomlTable server = table.getTable(name);
            if (server == null) continue;
            String command = server.getString("command");
            if (command != null && server.getArray("args") != null) {
                command = command + " " + server.getArray("args").toList().stream()
                        .map(String::valueOf).collect(Collectors.joining(" "));
            }
            String url = server.getString("url");
            String transport = url != null ? "http" : "stdio";
            result.add(new McpServer(name, transport, command, url, source));
        }
        return result;
    }

    List<Plugin> scanPlugins(TomlParseResult toml, Path home) {
        TomlTable table = toml.getTable("plugins");
        if (table == null) {
            return List.of();
        }
        Path source = home.resolve(".codex/config.toml");
        List<Plugin> result = new ArrayList<>();
        for (String key : table.keySet()) {
            String name = key;
            String marketplace = "";
            int at = key.indexOf('@');
            if (at > 0) {
                name = key.substring(0, at);
                marketplace = key.substring(at + 1);
            }
            result.add(new Plugin(name, marketplace, source));
        }
        return result;
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=CodexScannerTest`

Expected: PASS (1 test).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/CodexScanner.java core/src/test/resources/fixtures/codex core/src/test/java/dev/agentdoctor/core/scanner/CodexScannerTest.java
git commit -m "feat(core): scan codex mcp and plugins"
```

---

## Task 10: CodexScanner — skills, rules, hooks

**Files:**
- Modify: `core/src/main/java/dev/agentdoctor/core/scanner/CodexScanner.java`
- Create: `core/src/test/resources/fixtures/codex/.codex/AGENTS.md`
- Create: `core/src/test/resources/fixtures/codex/.codex/skills/demo/SKILL.md`
- Create: `core/src/test/resources/fixtures/codex/.codex/hooks.json`
- Modify: `core/src/test/java/dev/agentdoctor/core/scanner/CodexScannerTest.java`

- [ ] **Step 1: Create fixtures**

`core/src/test/resources/fixtures/codex/.codex/AGENTS.md`:

```markdown
# Codex rules
```

`core/src/test/resources/fixtures/codex/.codex/skills/demo/SKILL.md`:

```markdown
---
name: demo
description: Demo skill
---
```

`core/src/test/resources/fixtures/codex/.codex/hooks.json`:

```json
{
  "hooks": {
    "pre_tool_use": [
      {
        "matcher": "Bash",
        "command": "echo codex-hook"
      }
    ]
  }
}
```

- [ ] **Step 2: Add failing test**

Append to `CodexScannerTest`:

```java
    @Test
    void readsSkillsRulesAndHooks() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/codex");
        AgentEnv env = scanner.scan(home);
        assertEquals(1, env.skills().size());
        assertEquals("demo", env.skills().get(0).name());
        assertEquals(1, env.rules().size());
        assertEquals("AGENTS.md", env.rules().get(0).name());
        assertEquals(1, env.hooks().size());
        assertEquals("pre_tool_use", env.hooks().get(0).event());
        assertEquals("echo codex-hook", env.hooks().get(0).command());
    }
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=CodexScannerTest#readsSkillsRulesAndHooks`

Expected: FAIL — expected 1 skill but was 0.

- [ ] **Step 4: Implement skills, rules, hooks**

Add imports:

```java
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.ConfigFile;
import dev.agentdoctor.core.model.Hook;
import dev.agentdoctor.core.model.Skill;
import java.io.IOException;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map.Entry;
import java.util.Optional;
```

Update `scan`:

```java
    private final ObjectMapper mapper = new ObjectMapper();

    public AgentEnv scan(Path home) {
        TomlParseResult toml = parse(home.resolve(".codex/config.toml"));
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(toml, home), scanRules(home),
                scanPlugins(toml, home), scanHooks(home), List.of());
    }

    List<Skill> scanSkills(Path home) {
        Path dir = home.resolve(".codex/skills");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Skill> result = new ArrayList<>();
        try (var stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(skillDir -> readSkill(skillDir).ifPresent(result::add));
        } catch (IOException ignored) {
        }
        return result;
    }

    private Optional<Skill> readSkill(Path skillDir) {
        Path md = Files.isRegularFile(skillDir.resolve("SKILL.md"))
                ? skillDir.resolve("SKILL.md") : skillDir;
        if (!Files.isRegularFile(md)) {
            return Optional.empty();
        }
        try {
            var fm = Frontmatter.parse(Files.readString(md));
            String name = fm.getOrDefault("name", skillDir.getFileName().toString());
            return Optional.of(new Skill(name, fm.getOrDefault("description", ""), md));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    List<ConfigFile> scanRules(Path home) {
        Path md = home.resolve(".codex/AGENTS.md");
        if (!Files.isRegularFile(md)) {
            return List.of();
        }
        try {
            return List.of(new ConfigFile("AGENTS.md", md,
                    Files.size(md), Files.getLastModifiedTime(md).toInstant()));
        } catch (IOException e) {
            return List.of();
        }
    }

    List<Hook> scanHooks(Path home) {
        Path file = home.resolve(".codex/hooks.json");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<Hook> result = new ArrayList<>();
        try {
            JsonNode root = mapper.readTree(file.toFile());
            JsonNode hooks = root.path("hooks");
            if (hooks.isObject()) {
                Iterator<Entry<String, JsonNode>> events = hooks.fields();
                while (events.hasNext()) {
                    Entry<String, JsonNode> event = events.next();
                    for (JsonNode matcher : event.getValue()) {
                        result.add(new Hook(event.getKey(),
                                matcher.path("matcher").asText(""),
                                matcher.path("command").asText(""), file));
                    }
                }
            }
        } catch (Exception e) {
            return List.of();
        }
        return result;
    }
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=CodexScannerTest`

Expected: PASS (2 tests).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/CodexScanner.java core/src/test/resources/fixtures/codex core/src/test/java/dev/agentdoctor/core/scanner/CodexScannerTest.java
git commit -m "feat(core): scan codex skills rules and hooks"
```

---

## Task 11: OpencodeScanner

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/OpencodeScanner.java`
- Create: `core/src/test/resources/fixtures/opencode/.config/opencode/opencode.json`
- Create: `core/src/test/resources/fixtures/opencode/.config/opencode/AGENTS.md`
- Create: `core/src/test/resources/fixtures/opencode/.config/opencode/skills/pdf/SKILL.md`
- Create: `core/src/test/resources/fixtures/opencode/.config/opencode/plugins/demo-plugin/plugin.json`
- Test: `core/src/test/java/dev/agentdoctor/core/scanner/OpencodeScannerTest.java`

- [ ] **Step 1: Create fixtures**

`core/src/test/resources/fixtures/opencode/.config/opencode/opencode.json`:

```json
{
  "mcp": {
    "github": {
      "type": "stdio",
      "command": ["npx", "-y", "@modelcontextprotocol/server-github"]
    },
    "context7": {
      "type": "http",
      "url": "https://mcp.context7.com/mcp"
    }
  },
  "plugins": ["demo-plugin"]
}
```

`core/src/test/resources/fixtures/opencode/.config/opencode/AGENTS.md`:

```markdown
# OpenCode rules
```

`core/src/test/resources/fixtures/opencode/.config/opencode/skills/pdf/SKILL.md`:

```markdown
---
name: pdf
description: Process PDF files
---
```

`core/src/test/resources/fixtures/opencode/.config/opencode/plugins/demo-plugin/plugin.json`:

```json
{ "name": "demo-plugin" }
```

- [ ] **Step 2: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/scanner/OpencodeScannerTest.java`:

```java
package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class OpencodeScannerTest {

    private final OpencodeScanner scanner = new OpencodeScanner();

    @Test
    void scansAllSupportedCategories() throws Exception {
        Path home = Path.of("src/test/resources/fixtures/opencode");
        AgentEnv env = scanner.scan(home);

        assertEquals(2, env.mcpServers().size());
        assertEquals("npx -y @modelcontextprotocol/server-github",
                env.mcpServers().get(0).command());
        assertEquals("https://mcp.context7.com/mcp", env.mcpServers().get(1).url());

        assertEquals(1, env.skills().size());
        assertEquals("pdf", env.skills().get(0).name());

        assertEquals(1, env.rules().size());
        assertEquals("AGENTS.md", env.rules().get(0).name());

        assertEquals(2, env.plugins().size()); // config entry + directory
        assertTrue(env.hooks().isEmpty());
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=OpencodeScannerTest`

Expected: FAIL — `OpencodeScanner` does not exist.

- [ ] **Step 4: Implement the scanner**

`core/src/main/java/dev/agentdoctor/core/scanner/OpencodeScanner.java`:

```java
package dev.agentdoctor.core.scanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.ConfigFile;
import dev.agentdoctor.core.model.McpServer;
import dev.agentdoctor.core.model.Plugin;
import dev.agentdoctor.core.model.Skill;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class OpencodeScanner implements AgentScanner {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String agentId() { return "opencode"; }

    @Override
    public String displayName() { return "OpenCode"; }

    @Override
    public boolean isInstalled(Path home) {
        return Files.isDirectory(home.resolve(".config/opencode"));
    }

    @Override
    public AgentEnv scan(Path home) {
        Path config = home.resolve(".config/opencode/opencode.json");
        JsonNode root = readJson(config);
        return new AgentEnv(agentId(), displayName(), home, true,
                scanSkills(home), scanMcp(root, config), scanRules(home),
                scanPlugins(root, home, config), List.of(), List.of());
    }

    private JsonNode readJson(Path file) {
        if (!Files.isRegularFile(file)) {
            return mapper.createObjectNode();
        }
        try {
            return mapper.readTree(file.toFile());
        } catch (Exception e) {
            return mapper.createObjectNode();
        }
    }

    List<McpServer> scanMcp(JsonNode root, Path config) {
        JsonNode mcp = root.path("mcp");
        List<McpServer> result = new ArrayList<>();
        if (!mcp.isObject()) {
            return result;
        }
        Iterator<Entry<String, JsonNode>> it = mcp.fields();
        while (it.hasNext()) {
            Entry<String, JsonNode> entry = it.next();
            JsonNode v = entry.getValue();
            String transport = v.path("type").asText("stdio");
            String command = null;
            JsonNode cmd = v.path("command");
            if (cmd.isArray()) {
                command = StreamSupport.stream(cmd.spliterator(), false)
                        .map(JsonNode::asText).collect(Collectors.joining(" "));
            } else if (cmd.isTextual()) {
                command = cmd.asText();
            }
            String url = v.path("url").asText(null);
            result.add(new McpServer(entry.getKey(), transport, command, url, config));
        }
        return result;
    }

    List<Skill> scanSkills(Path home) {
        Path dir = home.resolve(".config/opencode/skills");
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<Skill> result = new ArrayList<>();
        try (var stream = Files.list(dir)) {
            stream.filter(Files::isDirectory)
                    .forEach(skillDir -> readSkill(skillDir).ifPresent(result::add));
        } catch (IOException ignored) {
        }
        return result;
    }

    private Optional<Skill> readSkill(Path skillDir) {
        Path md = skillDir.resolve("SKILL.md");
        if (!Files.isRegularFile(md)) {
            return Optional.empty();
        }
        try {
            var fm = Frontmatter.parse(Files.readString(md));
            String name = fm.getOrDefault("name", skillDir.getFileName().toString());
            return Optional.of(new Skill(name, fm.getOrDefault("description", ""), md));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    List<ConfigFile> scanRules(Path home) {
        Path md = home.resolve(".config/opencode/AGENTS.md");
        if (!Files.isRegularFile(md)) {
            return List.of();
        }
        try {
            return List.of(new ConfigFile("AGENTS.md", md,
                    Files.size(md), Files.getLastModifiedTime(md).toInstant()));
        } catch (IOException e) {
            return List.of();
        }
    }

    List<Plugin> scanPlugins(JsonNode root, Path home, Path config) {
        Set<String> names = new LinkedHashSet<>();
        JsonNode plugins = root.path("plugins");
        if (plugins.isArray()) {
            for (JsonNode p : plugins) {
                names.add(p.asText());
            }
        }
        Path dir = home.resolve(".config/opencode/plugins");
        if (Files.isDirectory(dir)) {
            try (var stream = Files.list(dir)) {
                stream.filter(Files::isDirectory)
                        .forEach(p -> names.add(p.getFileName().toString()));
            } catch (IOException ignored) {
            }
        }
        return names.stream().map(n -> new Plugin(n, "opencode", dir)).toList();
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=OpencodeScannerTest`

Expected: PASS (1 test).

- [ ] **Step 6: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/OpencodeScanner.java core/src/test/resources/fixtures/opencode core/src/test/java/dev/agentdoctor/core/scanner/OpencodeScannerTest.java
git commit -m "feat(core): scan opencode config"
```

---

## Task 12: Register scanners and integration test

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/scanner/DefaultScanners.java`
- Test: `core/src/test/java/dev/agentdoctor/core/service/ScanIntegrationTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/service/ScanIntegrationTest.java`:

```java
package dev.agentdoctor.core.service;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.scanner.DefaultScanners;
import dev.agentdoctor.core.scanner.ScannerRegistry;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScanIntegrationTest {

    @Test
    void scansThreeAgentsFromFixtureHome() {
        Path home = Path.of("src/test/resources/fixtures");
        ScanService service = new ScanService(new ScannerRegistry(DefaultScanners.create()));
        List<AgentEnv> envs = service.scanAll(home);

        assertEquals(3, envs.size());
        assertTrue(envs.stream().allMatch(AgentEnv::installed));
        assertTrue(envs.stream().anyMatch(e -> e.agentId().equals("claude")));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=ScanIntegrationTest`

Expected: FAIL — `DefaultScanners` does not exist.

- [ ] **Step 3: Implement the registry factory**

`core/src/main/java/dev/agentdoctor/core/scanner/DefaultScanners.java`:

```java
package dev.agentdoctor.core.scanner;

import java.util.List;

public final class DefaultScanners {

    private DefaultScanners() {}

    public static List<AgentScanner> create() {
        return List.of(new ClaudeScanner(), new CodexScanner(), new OpencodeScanner());
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=ScanIntegrationTest`

Expected: PASS. If a fixture directory is missing, create the folder so all three `isInstalled` checks pass.

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/scanner/DefaultScanners.java core/src/test/java/dev/agentdoctor/core/service/ScanIntegrationTest.java
git commit -m "feat(core): register default scanners and integration test"
```

---

## Task 13: Duplicate skill detector

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/detect/DuplicateDetector.java`
- Test: `core/src/test/java/dev/agentdoctor/core/detect/DuplicateDetectorTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/detect/DuplicateDetectorTest.java`:

```java
package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DuplicateDetectorTest {

    @Test
    void findsSkillInTwoAgents() {
        AgentEnv a = env("claude", List.of(new Skill("pdf", "", Path.of("a"))));
        AgentEnv b = env("opencode", List.of(new Skill("pdf", "", Path.of("b"))));
        List<DuplicateSkill> result = new DuplicateDetector().detect(List.of(a, b));
        assertEquals(1, result.size());
        assertEquals("pdf", result.get(0).name());
        assertEquals(List.of("claude", "opencode"), result.get(0).agents());
    }

    @Test
    void ignoresUniqueSkills() {
        AgentEnv a = env("claude", List.of(new Skill("pdf", "", Path.of("a"))));
        assertTrue(new DuplicateDetector().detect(List.of(a)).isEmpty());
    }

    private AgentEnv env(String id, List<Skill> skills) {
        return new AgentEnv(id, id, Path.of("."), true,
                skills, List.of(), List.of(), List.of(), List.of(), List.of());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=DuplicateDetectorTest`

Expected: FAIL — `DuplicateDetector` does not exist.

- [ ] **Step 3: Implement the detector**

`core/src/main/java/dev/agentdoctor/core/detect/DuplicateDetector.java`:

```java
package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.DuplicateSkill;
import dev.agentdoctor.core.model.Skill;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DuplicateDetector {

    public List<DuplicateSkill> detect(List<AgentEnv> agents) {
        Map<String, List<String>> byName = new LinkedHashMap<>();
        for (AgentEnv agent : agents) {
            for (Skill skill : agent.skills()) {
                byName.computeIfAbsent(skill.name(), k -> new ArrayList<>())
                        .add(agent.agentId());
            }
        }
        return byName.entrySet().stream()
                .filter(e -> e.getValue().size() >= 2)
                .map(e -> new DuplicateSkill(e.getKey(), List.copyOf(e.getValue())))
                .toList();
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=DuplicateDetectorTest`

Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/detect/DuplicateDetector.java core/src/test/java/dev/agentdoctor/core/detect/DuplicateDetectorTest.java
git commit -m "feat(core): detect duplicate skills"
```

---

## Task 14: MCP conflict detector

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/detect/McpConflictDetector.java`
- Test: `core/src/test/java/dev/agentdoctor/core/detect/McpConflictDetectorTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/detect/McpConflictDetectorTest.java`:

```java
package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class McpConflictDetectorTest {

    @Test
    void detectsDifferentCommands() {
        AgentEnv a = env("claude", mcp("github", "npx -y old"));
        AgentEnv b = env("codex", mcp("github", "npx -y new"));
        List<McpConflict> result = new McpConflictDetector().detect(List.of(a, b));
        assertEquals(1, result.size());
        assertEquals("github", result.get(0).name());
        assertEquals(2, result.get(0).definitions().size());
    }

    @Test
    void ignoresSameDefinition() {
        AgentEnv a = env("claude", mcp("github", "npx -y same"));
        AgentEnv b = env("codex", mcp("github", "npx -y same"));
        assertTrue(new McpConflictDetector().detect(List.of(a, b)).isEmpty());
    }

    private McpServer mcp(String name, String command) {
        return new McpServer(name, "stdio", command, null, Path.of("."));
    }

    private AgentEnv env(String id, McpServer mcp) {
        return new AgentEnv(id, id, Path.of("."), true,
                List.of(), List.of(mcp), List.of(), List.of(), List.of(), List.of());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=McpConflictDetectorTest`

Expected: FAIL — `McpConflictDetector` does not exist.

- [ ] **Step 3: Implement the detector**

`core/src/main/java/dev/agentdoctor/core/detect/McpConflictDetector.java`:

```java
package dev.agentdoctor.core.detect;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.McpConflict;
import dev.agentdoctor.core.model.McpServer;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class McpConflictDetector {

    public List<McpConflict> detect(List<AgentEnv> agents) {
        Map<String, Map<String, String>> byName = new LinkedHashMap<>();
        for (AgentEnv agent : agents) {
            for (McpServer mcp : agent.mcpServers()) {
                byName.computeIfAbsent(mcp.name(), k -> new LinkedHashMap<>())
                        .put(agent.agentId(), normalize(mcp));
            }
        }
        return byName.entrySet().stream()
                .filter(e -> e.getValue().size() >= 2)
                .filter(e -> new HashSet<>(e.getValue().values()).size() > 1)
                .map(e -> new McpConflict(e.getKey(), e.getValue()))
                .toList();
    }

    private String normalize(McpServer mcp) {
        String definition = mcp.command() != null ? mcp.command() : mcp.url();
        if (definition == null) {
            return "";
        }
        return definition.trim().toLowerCase().replace('\\', '/');
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=McpConflictDetectorTest`

Expected: PASS (2 tests).

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/detect/McpConflictDetector.java core/src/test/java/dev/agentdoctor/core/detect/McpConflictDetectorTest.java
git commit -m "feat(core): detect mcp conflicts"
```

---

## Task 15: JSON exporter

**Files:**
- Create: `core/src/main/java/dev/agentdoctor/core/export/JsonExporter.java`
- Test: `core/src/test/java/dev/agentdoctor/core/export/JsonExporterTest.java`

- [ ] **Step 1: Write the failing test**

`core/src/test/java/dev/agentdoctor/core/export/JsonExporterTest.java`:

```java
package dev.agentdoctor.core.export;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.agentdoctor.core.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonExporterTest {

    @Test
    void writesSchemaVersionAgentsAndFindings(@TempDir Path temp) throws Exception {
        AgentEnv env = new AgentEnv("claude", "Claude Code", Path.of("C:/x"), true,
                List.of(new Skill("pdf", "", Path.of("C:/x/pdf"))),
                List.of(), List.of(), List.of(), List.of(), List.of());
        Findings findings = new Findings(
                List.of(new DuplicateSkill("pdf", List.of("claude", "opencode"))),
                List.of(new McpConflict("github", Map.of("claude", "a", "codex", "b"))));

        Path file = temp.resolve("report.json");
        new JsonExporter().export(file, List.of(env), findings);

        JsonNode root = new ObjectMapper().readTree(Files.readString(file));
        assertEquals(1, root.path("schemaVersion").asInt());
        assertEquals("AgentDoctor", root.path("app").path("name").asText());
        assertEquals(1, root.path("agents").size());
        assertEquals("claude", root.path("agents").get(0).path("id").asText());
        assertEquals(1, root.path("findings").path("duplicateSkills").size());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -pl core test -Dtest=JsonExporterTest`

Expected: FAIL — `JsonExporter` does not exist.

- [ ] **Step 3: Implement the exporter**

`core/src/main/java/dev/agentdoctor/core/export/JsonExporter.java`:

```java
package dev.agentdoctor.core.export;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Findings;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonExporter {

    private final ObjectMapper mapper;

    public JsonExporter() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void export(Path file, List<AgentEnv> agents, Findings findings) throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", 1);
        root.put("app", Map.of("name", "AgentDoctor", "version", "0.1.0"));
        root.put("scannedAt", OffsetDateTime.now());
        root.put("host", Map.of(
                "os", System.getProperty("os.name", "unknown").toLowerCase(),
                "home", System.getProperty("user.home", "")));
        root.put("agents", agents);
        root.put("findings", findings);
        mapper.writeValue(file.toFile(), root);
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -pl core test -Dtest=JsonExporterTest`

Expected: PASS (1 test).

- [ ] **Step 5: Commit**

```bash
git add core/src/main/java/dev/agentdoctor/core/export/JsonExporter.java core/src/test/java/dev/agentdoctor/core/export/JsonExporterTest.java
git commit -m "feat(core): export scan report as json"
```

---

## Task 16: JavaFX main window and agent list

**Files:**
- Create: `ui/src/main/java/dev/agentdoctor/ui/MainApp.java`
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/MainView.java`
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/AgentListCell.java`
- Create: `ui/src/main/resources/app.css`

- [ ] **Step 1: Create MainApp**

`ui/src/main/java/dev/agentdoctor/ui/MainApp.java`:

```java
package dev.agentdoctor.ui;

import dev.agentdoctor.core.scanner.*;
import dev.agentdoctor.core.service.ScanService;
import dev.agentdoctor.ui.view.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.Objects;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Path home = Path.of(System.getProperty("user.home"));
        ScanService service = new ScanService(new ScannerRegistry(DefaultScanners.create()));
        MainView view = new MainView(service, home);

        Scene scene = new Scene(view.root(), 1200, 800);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/app.css")).toExternalForm());

        stage.setTitle("AgentDoctor");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

- [ ] **Step 2: Create the list cell**

`ui/src/main/java/dev/agentdoctor/ui/view/AgentListCell.java`:

```java
package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class AgentListCell extends ListCell<AgentEnv> {

    private final HBox root = new HBox(10);
    private final Label dot = new Label("●");
    private final Label name = new Label();
    private final Label count = new Label();

    public AgentListCell() {
        dot.getStyleClass().add("agent-dot");
        name.getStyleClass().add("agent-name");
        count.getStyleClass().add("agent-count");
        VBox text = new VBox(2, name);
        HBox.setHgrow(text, javafx.scene.layout.Priority.ALWAYS);
        root.getChildren().addAll(dot, text, count);
        root.getStyleClass().add("agent-row");
    }

    @Override
    protected void updateItem(AgentEnv item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setGraphic(null);
            return;
        }
        dot.getStyleClass().remove("agent-dot-off");
        if (!item.installed()) {
            dot.getStyleClass().add("agent-dot-off");
        }
        name.setText(item.displayName());
        int total = item.skills().size() + item.mcpServers().size()
                + item.rules().size() + item.plugins().size() + item.hooks().size();
        count.setText(item.installed() ? String.valueOf(total) : "—");
        setGraphic(root);
    }
}
```

- [ ] **Step 3: Create MainView skeleton**

`ui/src/main/java/dev/agentdoctor/ui/view/MainView.java`:

```java
package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.service.ScanService;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.nio.file.Path;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final ListView<AgentEnv> agentList = new ListView<>();
    private final ScanService service;
    private final Path home;

    public MainView(ScanService service, Path home) {
        this.service = service;
        this.home = home;
        build();
        rescan();
    }

    private void build() {
        root.getStyleClass().add("app-root");

        Label brand = new Label("AGENT DOCTOR");
        brand.getStyleClass().add("brand");
        VBox top = new VBox(brand);
        top.getStyleClass().add("topbar");
        root.setTop(top);

        agentList.setCellFactory(list -> new AgentListCell());
        agentList.getStyleClass().add("agent-list");
        agentList.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, current) -> showAgent(current));
        root.setLeft(agentList);

        Label placeholder = new Label("选择一个 Agent 查看配置");
        placeholder.getStyleClass().add("placeholder");
        root.setCenter(placeholder);
    }

    private void rescan() {
        var agents = service.scanAll(home);
        agentList.setItems(FXCollections.observableArrayList(agents));
        agentList.getSelectionModel().selectFirst();
    }

    private void showAgent(AgentEnv env) {
        if (env == null) {
            return;
        }
        VBox detail = new VBox(12);
        detail.getStyleClass().add("detail");
        Label title = new Label(env.displayName());
        title.getStyleClass().add("detail-title");
        Label path = new Label(env.root().toString());
        path.getStyleClass().add("detail-path");
        detail.getChildren().addAll(title, path);
        VBox.setVgrow(detail, Priority.ALWAYS);
        root.setCenter(detail);
    }

    public BorderPane root() {
        return root;
    }
}
```

- [ ] **Step 4: Create minimal CSS**

`ui/src/main/resources/app.css`:

```css
.app-root {
    -fx-background-color: #0A0C0E;
    -fx-font-family: "Microsoft YaHei UI", "Segoe UI", sans-serif;
}
.brand {
    -fx-text-fill: #C9F26B;
    -fx-font-size: 13px;
    -fx-font-weight: bold;
}
.topbar {
    -fx-padding: 14 18 14 18;
    -fx-border-color: transparent transparent #232A31 transparent;
    -fx-border-width: 0 0 1 0;
}
.agent-list {
    -fx-background-color: #0F1216;
    -fx-pref-width: 260;
    -fx-border-color: transparent #232A31 transparent transparent;
    -fx-border-width: 0 1 0 0;
}
.agent-row {
    -fx-padding: 8 10 8 10;
}
.agent-name {
    -fx-text-fill: #EDEFF2;
    -fx-font-size: 13px;
}
.agent-count {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 11px;
}
.agent-dot {
    -fx-text-fill: #5EE08A;
    -fx-font-size: 10px;
}
.agent-dot-off {
    -fx-text-fill: #3A424C;
}
.detail {
    -fx-padding: 22 26 22 26;
}
.detail-title {
    -fx-text-fill: #EDEFF2;
    -fx-font-size: 26px;
    -fx-font-weight: bold;
}
.detail-path {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 12px;
}
.placeholder {
    -fx-text-fill: #6C747F;
    -fx-font-size: 14px;
}
```

- [ ] **Step 5: Run the app**

Run: `mvn -q -pl ui -am javafx:run`

Expected: a 1200×800 dark window with the three agents in the left list and a placeholder.

- [ ] **Step 6: Commit**

```bash
git add ui/src/main/java/dev/agentdoctor/ui/MainApp.java ui/src/main/java/dev/agentdoctor/ui/view/MainView.java ui/src/main/java/dev/agentdoctor/ui/view/AgentListCell.java ui/src/main/resources/app.css
git commit -m "feat(ui): add main window and agent list"
```

---

## Task 17: Metric cards and category tabs

**Files:**
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java`
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/MetricCard.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/MainView.java`

- [ ] **Step 1: Create MetricCard**

`ui/src/main/java/dev/agentdoctor/ui/view/MetricCard.java`:

```java
package dev.agentdoctor.ui.view;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class MetricCard extends VBox {

    public MetricCard(String title, String value, String subtitle) {
        getStyleClass().add("metric-card");
        Label t = new Label(title.toUpperCase());
        t.getStyleClass().add("metric-title");
        Label v = new Label(value);
        v.getStyleClass().add("metric-value");
        Label s = new Label(subtitle);
        s.getStyleClass().add("metric-sub");
        getChildren().addAll(t, v, s);
        setSpacing(4);
    }
}
```

- [ ] **Step 2: Create DetailPane**

`ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java`:

```java
package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.AgentEnv;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class DetailPane extends VBox {

    private final Label title = new Label();
    private final Label path = new Label();
    private final HBox metrics = new HBox(12);
    private final TabPane tabs = new TabPane();

    public DetailPane(AgentEnv env) {
        getStyleClass().add("detail");
        setSpacing(16);
        setPadding(new Insets(22, 26, 22, 26));

        title.getStyleClass().add("detail-title");
        path.getStyleClass().add("detail-path");

        HBox head = new HBox(14, title);
        metrics.getStyleClass().add("metric-row");
        tabs.getStyleClass().add("category-tabs");

        getChildren().addAll(title, path, metrics, tabs);
        render(env);
    }

    private void render(AgentEnv env) {
        title.setText(env.displayName());
        path.setText(env.root().toString());

        metrics.getChildren().setAll(
                new MetricCard("Skills", String.valueOf(env.skills().size()), "installed"),
                new MetricCard("MCP", String.valueOf(env.mcpServers().size()), "configured"),
                new MetricCard("Rules", String.valueOf(env.rules().size()), "files"),
                new MetricCard("Plugins", String.valueOf(env.plugins().size()), "installed"),
                new MetricCard("Hooks", String.valueOf(env.hooks().size()), "events")
        );

        tabs.getTabs().setAll(
                tab("MCP", env.mcpServers().size()),
                tab("Skills", env.skills().size()),
                tab("规则", env.rules().size()),
                tab("插件", env.plugins().size()),
                tab("Hook", env.hooks().size())
        );
    }

    private Tab tab(String name, int count) {
        Tab t = new Tab(name + " (" + count + ")");
        t.setClosable(false);
        t.setContent(new Label("待实现"));
        return t;
    }
}
```

- [ ] **Step 3: Use DetailPane in MainView**

Replace `showAgent` in `MainView`:

```java
    private void showAgent(AgentEnv env) {
        if (env == null) {
            return;
        }
        root.setCenter(new DetailPane(env));
    }
```

- [ ] **Step 4: Add metric CSS**

Append to `app.css`:

```css
.metric-row {
    -fx-padding: 4 0 4 0;
}
.metric-card {
    -fx-background-color: #0F1216;
    -fx-border-color: #232A31;
    -fx-border-width: 1;
    -fx-border-radius: 10;
    -fx-background-radius: 10;
    -fx-padding: 14 18 12 18;
    -fx-pref-width: 150;
}
.metric-title {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 10px;
}
.metric-value {
    -fx-text-fill: #EDEFF2;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 26px;
    -fx-font-weight: bold;
}
.metric-sub {
    -fx-text-fill: #6C747F;
    -fx-font-size: 11px;
}
.category-tabs .tab {
    -fx-background-color: transparent;
}
.category-tabs .tab:selected .tab-label {
    -fx-text-fill: #C9F26B;
}
```

- [ ] **Step 5: Run the app**

Run: `mvn -q -pl ui -am javafx:run`

Expected: selecting an agent shows title, path, five metric cards, and five tabs.

- [ ] **Step 6: Commit**

```bash
git add ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java ui/src/main/java/dev/agentdoctor/ui/view/MetricCard.java ui/src/main/java/dev/agentdoctor/ui/view/MainView.java ui/src/main/resources/app.css
git commit -m "feat(ui): add metric cards and category tabs"
```

---

## Task 18: MCP table and skills cards

**Files:**
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/McpTable.java`
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/SkillsPane.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java`

- [ ] **Step 1: Create McpTable**

`ui/src/main/java/dev/agentdoctor/ui/view/McpTable.java`:

```java
package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.McpServer;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class McpTable extends TableView<McpServer> {

    public McpTable(java.util.List<McpServer> servers) {
        getStyleClass().add("mcp-table");
        setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<McpServer, String> name = new TableColumn<>("名称");
        name.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));

        TableColumn<McpServer, String> transport = new TableColumn<>("传输");
        transport.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().transport() == null ? "" : c.getValue().transport()));

        TableColumn<McpServer, String> command = new TableColumn<>("命令 / URL");
        command.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().command() != null ? c.getValue().command()
                        : String.valueOf(c.getValue().url())));

        getColumns().addAll(name, transport, command);
        getItems().setAll(servers);
    }
}
```

- [ ] **Step 2: Create SkillsPane**

`ui/src/main/java/dev/agentdoctor/ui/view/SkillsPane.java`:

```java
package dev.agentdoctor.ui.view;

import dev.agentdoctor.core.model.Skill;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public class SkillsPane extends FlowPane {

    public SkillsPane(java.util.List<Skill> skills) {
        getStyleClass().add("skills-grid");
        setHgap(10);
        setVgap(10);
        setPadding(new Insets(12));
        for (Skill skill : skills) {
            VBox card = new VBox(4);
            card.getStyleClass().add("skill-card");
            Label name = new Label(skill.name());
            name.getStyleClass().add("skill-name");
            Label desc = new Label(skill.description() == null ? "" : skill.description());
            desc.getStyleClass().add("skill-desc");
            desc.setWrapText(true);
            card.getChildren().addAll(name, desc);
            getChildren().add(card);
        }
    }
}
```

- [ ] **Step 3: Wire real content into tabs**

In `DetailPane`, replace the `tab` helper and tab creation:

```java
        tabs.getTabs().setAll(
                contentTab("MCP", new McpTable(env.mcpServers())),
                contentTab("Skills", new SkillsPane(env.skills())),
                contentTab("规则", new Label(env.rules().size() + " 个文件")),
                contentTab("插件", new Label(env.plugins().size() + " 个插件")),
                contentTab("Hook", new Label(env.hooks().size() + " 个 hook"))
        );
```

Add:

```java
    private Tab contentTab(String name, javafx.scene.Node content) {
        Tab t = new Tab(name);
        t.setClosable(false);
        t.setContent(content);
        return t;
    }
```

- [ ] **Step 4: Add table and card CSS**

Append to `app.css`:

```css
.mcp-table {
    -fx-background-color: #0F1216;
    -fx-border-color: #232A31;
    -fx-border-radius: 10;
}
.mcp-table .column-header-background {
    -fx-background-color: #12161B;
}
.mcp-table .column-header .label {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 10px;
}
.mcp-table .table-cell {
    -fx-text-fill: #A0A8B3;
    -fx-font-size: 12px;
}
.skills-grid {
    -fx-background-color: #0F1216;
    -fx-border-color: #232A31;
    -fx-border-radius: 10;
}
.skill-card {
    -fx-background-color: #14181D;
    -fx-border-color: #232A31;
    -fx-border-radius: 8;
    -fx-background-radius: 8;
    -fx-padding: 12 14 12 14;
    -fx-pref-width: 220;
}
.skill-name {
    -fx-text-fill: #EDEFF2;
    -fx-font-size: 13px;
    -fx-font-weight: bold;
}
.skill-desc {
    -fx-text-fill: #6C747F;
    -fx-font-size: 11px;
}
```

- [ ] **Step 5: Run the app**

Run: `mvn -q -pl ui -am javafx:run`

Expected: MCP tab shows a table; Skills tab shows cards.

- [ ] **Step 6: Commit**

```bash
git add ui/src/main/java/dev/agentdoctor/ui/view/McpTable.java ui/src/main/java/dev/agentdoctor/ui/view/SkillsPane.java ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java ui/src/main/resources/app.css
git commit -m "feat(ui): render mcp table and skills cards"
```

---

## Task 19: Rules, plugins, and hooks lists

**Files:**
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/SimpleListPane.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java`

- [ ] **Step 1: Create a reusable list pane**

`ui/src/main/java/dev/agentdoctor/ui/view/SimpleListPane.java`:

```java
package dev.agentdoctor.ui.view;

import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

public class SimpleListPane<T> extends VBox {

    public SimpleListPane(List<T> items, Function<T, String> primary,
                          Function<T, String> secondary, String emptyText) {
        getStyleClass().add("simple-list");
        if (items.isEmpty()) {
            Label empty = new Label(emptyText);
            empty.getStyleClass().add("placeholder");
            getChildren().add(empty);
            return;
        }
        ListView<T> list = new ListView<>(FXCollections.observableArrayList(items));
        list.setCellFactory(view -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                VBox box = new VBox(2);
                Label p = new Label(primary.apply(item));
                p.getStyleClass().add("row-primary");
                Label s = new Label(secondary.apply(item));
                s.getStyleClass().add("row-secondary");
                box.getChildren().addAll(p, s);
                setGraphic(box);
            }
        });
        getChildren().add(list);
    }
}
```

- [ ] **Step 2: Wire the three tabs**

In `DetailPane`, replace the last three tabs:

```java
                contentTab("规则", new SimpleListPane<>(
                        env.rules(),
                        f -> f.name(),
                        f -> f.path().toString(),
                        "没有规则文件")),
                contentTab("插件", new SimpleListPane<>(
                        env.plugins(),
                        p -> p.name(),
                        p -> p.source(),
                        "没有插件")),
                contentTab("Hook", env.hooks().isEmpty()
                        ? new SimpleListPane<java.lang.Object>(java.util.List.of(), x -> "", x -> "", "该 Agent 没有 hook")
                        : new SimpleListPane<>(
                                env.hooks(),
                                h -> h.event(),
                                h -> h.command(),
                                "没有 hook"))
```

- [ ] **Step 3: Add list CSS**

Append to `app.css`:

```css
.simple-list {
    -fx-background-color: #0F1216;
    -fx-border-color: #232A31;
    -fx-border-radius: 10;
    -fx-padding: 8;
}
.simple-list .list-view {
    -fx-background-color: transparent;
}
.row-primary {
    -fx-text-fill: #EDEFF2;
    -fx-font-size: 12px;
}
.row-secondary {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 10px;
}
```

- [ ] **Step 4: Run the app**

Run: `mvn -q -pl ui -am javafx:run`

Expected: all five tabs show content or an empty-state label.

- [ ] **Step 5: Commit**

```bash
git add ui/src/main/java/dev/agentdoctor/ui/view/SimpleListPane.java ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java ui/src/main/resources/app.css
git commit -m "feat(ui): add rules plugins and hooks panes"
```

---

## Task 20: File content preview

**Files:**
- Create: `ui/src/main/java/dev/agentdoctor/ui/view/PreviewPane.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/McpTable.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/SkillsPane.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java`

- [ ] **Step 1: Create PreviewPane**

`ui/src/main/java/dev/agentdoctor/ui/view/PreviewPane.java`:

```java
package dev.agentdoctor.ui.view;

import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PreviewPane extends VBox {

    private final Label pathLabel = new Label();
    private final TextArea area = new TextArea();

    public PreviewPane() {
        getStyleClass().add("preview-pane");
        pathLabel.getStyleClass().add("preview-path");
        area.setEditable(false);
        area.setWrapText(false);
        area.getStyleClass().add("preview-area");
        area.setPrefRowCount(18);
        getChildren().addAll(pathLabel, area);
        setSpacing(6);
    }

    public void show(Path file) {
        pathLabel.setText(file == null ? "" : file.toString());
        if (file == null || !Files.isRegularFile(file)) {
            area.setText("（文件不存在或不可读）");
            return;
        }
        try {
            long size = Files.size(file);
            String text = Files.readString(file, StandardCharsets.UTF_8);
            if (size > 1024 * 1024) {
                text = text.substring(0, 1024 * 1024) + "\n…（文件超过 1 MB，已截断）";
            }
            area.setText(text);
        } catch (IOException e) {
            area.setText("读取失败：" + e.getMessage());
        }
    }
}
```

- [ ] **Step 2: Add selection callback to McpTable**

Change constructor to accept a consumer:

```java
import java.util.function.Consumer;

public McpTable(java.util.List<McpServer> servers, Consumer<McpServer> onSelect) {
    // ... existing columns ...
    getSelectionModel().selectedItemProperty().addListener(
            (obs, old, current) -> {
                if (current != null) {
                    onSelect.accept(current);
                }
            });
}
```

- [ ] **Step 3: Add click callback to SkillsPane**

Change constructor:

```java
import java.util.function.Consumer;

public SkillsPane(java.util.List<Skill> skills, Consumer<Skill> onSelect) {
    // ... inside loop, after card is built:
    card.setOnMouseClicked(e -> onSelect.accept(skill));
}
```

- [ ] **Step 4: Wire PreviewPane into DetailPane**

In `DetailPane`, add a field and a split layout:

```java
    private final PreviewPane preview = new PreviewPane();
```

After building tabs, wrap center content:

```java
        javafx.scene.control.SplitPane split = new javafx.scene.control.SplitPane(tabs, preview);
        split.setDividerPositions(0.68);
        getChildren().add(split);
```

Replace tab creation to pass the preview consumer:

```java
                contentTab("MCP", new McpTable(env.mcpServers(),
                        m -> preview.show(m.sourceFile()))),
                contentTab("Skills", new SkillsPane(env.skills(),
                        s -> preview.show(s.path()))),
```

For rules, use `SimpleListPane` selection; simplest is to also add a click handler. Change `SimpleListPane` to accept an optional consumer in a new constructor. Add:

```java
    public SimpleListPane(List<T> items, Function<T, String> primary,
                          Function<T, String> secondary, String emptyText,
                          java.util.function.Consumer<T> onSelect) {
        this(items, primary, secondary, emptyText);
        // find the ListView child and attach handler
        getChildren().stream()
                .filter(n -> n instanceof ListView<?>)
                .map(n -> (ListView<T>) n)
                .findFirst()
                .ifPresent(lv -> lv.getSelectionModel().selectedItemProperty()
                        .addListener((o, old, cur) -> {
                            if (cur != null) onSelect.accept(cur);
                        }));
    }
```

Then in `DetailPane`, use the 5-arg constructor for rules/plugins/hooks with `preview.show(...)`.

- [ ] **Step 5: Add preview CSS**

Append to `app.css`:

```css
.preview-pane {
    -fx-background-color: #0B0E11;
    -fx-border-color: #232A31;
    -fx-border-width: 0 0 0 1;
    -fx-padding: 10;
}
.preview-path {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 10px;
}
.preview-area {
    -fx-control-inner-background: #0B0E11;
    -fx-text-fill: #A0A8B3;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 11px;
}
```

- [ ] **Step 6: Run and verify**

Run: `mvn -q -pl ui -am javafx:run`

Expected: clicking an MCP row, a skill card, or a rule/plugin/hook row shows the file content on the right.

- [ ] **Step 7: Commit**

```bash
git add ui/src/main/java/dev/agentdoctor/ui/view/PreviewPane.java ui/src/main/java/dev/agentdoctor/ui/view/McpTable.java ui/src/main/java/dev/agentdoctor/ui/view/SkillsPane.java ui/src/main/java/dev/agentdoctor/ui/view/SimpleListPane.java ui/src/main/java/dev/agentdoctor/ui/view/DetailPane.java ui/src/main/resources/app.css
git commit -m "feat(ui): preview file content on selection"
```

---

## Task 21: Rescan and JSON export buttons

**Files:**
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/MainView.java`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/MainApp.java`
- Modify: `ui/src/main/resources/app.css`

- [ ] **Step 1: Add toolbar buttons**

In `MainView.build`, replace the top label with an HBox toolbar:

```java
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;

        Label brand = new Label("AGENT DOCTOR");
        brand.getStyleClass().add("brand");
        Button rescan = new Button("重新扫描");
        rescan.getStyleClass().add("btn");
        rescan.setOnAction(e -> rescan());
        Button export = new Button("导出 JSON");
        export.getStyleClass().add("btn-primary");
        export.setOnAction(e -> exportJson());
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, brand, spacer, rescan, export);
        top.getStyleClass().add("topbar");
```

- [ ] **Step 2: Implement exportJson**

Add to `MainView`:

```java
import dev.agentdoctor.core.detect.DuplicateDetector;
import dev.agentdoctor.core.detect.McpConflictDetector;
import dev.agentdoctor.core.export.JsonExporter;
import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.model.Findings;
import javafx.stage.FileChooser;
import java.nio.file.Path;
import java.util.List;

    private void exportJson() {
        List<AgentEnv> agents = agentList.getItems();
        Findings findings = new Findings(
                new DuplicateDetector().detect(agents),
                new McpConflictDetector().detect(agents));
        FileChooser chooser = new FileChooser();
        chooser.setTitle("导出扫描报告");
        chooser.setInitialFileName("agentdoctor-report.json");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("JSON", "*.json"));
        var file = chooser.showSaveDialog(root.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            new JsonExporter().export(Path.of(file.toURI()), agents, findings);
        } catch (Exception ex) {
            javafx.scene.control.Alert alert =
                    new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.setHeaderText("导出失败");
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
    }
```

- [ ] **Step 3: Make rescan run off the UI thread**

Replace `rescan`:

```java
    private void rescan() {
        javafx.concurrent.Task<List<AgentEnv>> task =
                new javafx.concurrent.Task<>() {
                    @Override
                    protected List<AgentEnv> call() {
                        return service.scanAll(home);
                    }
                };
        task.setOnSucceeded(e -> {
            agentList.setItems(FXCollections.observableArrayList(task.getValue()));
            agentList.getSelectionModel().selectFirst();
        });
        new Thread(task, "rescan").start();
    }
```

- [ ] **Step 4: Add button CSS**

Append to `app.css`:

```css
.btn {
    -fx-background-color: #14181D;
    -fx-text-fill: #A0A8B3;
    -fx-border-color: #2E363F;
    -fx-border-radius: 8;
    -fx-background-radius: 8;
    -fx-padding: 6 12 6 12;
    -fx-cursor: hand;
}
.btn-primary {
    -fx-background-color: #C9F26B;
    -fx-text-fill: #0A0C0E;
    -fx-border-radius: 8;
    -fx-background-radius: 8;
    -fx-padding: 6 12 6 12;
    -fx-font-weight: bold;
    -fx-cursor: hand;
}
```

- [ ] **Step 5: Run and verify**

Run: `mvn -q -pl ui -am javafx:run`

Expected: rescan refreshes the list without freezing; export writes a JSON file.

- [ ] **Step 6: Commit**

```bash
git add ui/src/main/java/dev/agentdoctor/ui/view/MainView.java ui/src/main/resources/app.css
git commit -m "feat(ui): add rescan and json export"
```

---

## Task 22: Polish dark theme

**Files:**
- Modify: `ui/src/main/resources/app.css`
- Modify: `ui/src/main/java/dev/agentdoctor/ui/view/MainView.java`

- [ ] **Step 1: Add final layout rules**

Append to `app.css`:

```css
.app-root {
    -fx-font-size: 13px;
}
.agent-list .list-cell {
    -fx-background-color: transparent;
    -fx-padding: 2 6 2 6;
}
.agent-list .list-cell:selected {
    -fx-background-color: #1A2012;
    -fx-border-color: transparent transparent transparent #C9F26B;
    -fx-border-width: 0 0 0 2;
}
.agent-list .list-cell:selected .agent-name {
    -fx-text-fill: #EDEFF2;
}
.topbar {
    -fx-alignment: center-left;
}
.detail-title {
    -fx-font-family: "Microsoft YaHei UI", "Segoe UI", sans-serif;
}
.tab-pane .tab-header-area .tab-header-background {
    -fx-background-color: transparent;
}
.tab-pane .tab {
    -fx-background-color: transparent;
}
.tab-pane .tab .tab-label {
    -fx-text-fill: #6C747F;
    -fx-font-size: 12px;
}
.tab-pane .tab:selected .tab-label {
    -fx-text-fill: #C9F26B;
}
.tab-pane .tab:selected {
    -fx-border-color: transparent transparent #C9F26B transparent;
    -fx-border-width: 0 0 2 0;
}
.split-pane {
    -fx-background-color: transparent;
    -fx-padding: 0;
}
.split-pane-divider {
    -fx-background-color: #232A31;
    -fx-pref-width: 1;
}
```

- [ ] **Step 2: Set the status bar**

In `MainView.build`, add a bottom status bar:

```java
        Label status = new Label("只读模式 · 本地扫描 · 不上传数据");
        status.getStyleClass().add("statusbar");
        root.setBottom(status);
```

Append:

```css
.statusbar {
    -fx-text-fill: #6C747F;
    -fx-font-family: "Consolas", monospace;
    -fx-font-size: 10px;
    -fx-padding: 6 16 6 16;
    -fx-border-color: #232A31 transparent transparent transparent;
    -fx-border-width: 1 0 0 0;
}
```

- [ ] **Step 3: Run and verify**

Run: `mvn -q -pl ui -am javafx:run`

Expected: window matches the agreed dark theme; selected agent has a lime left border.

- [ ] **Step 4: Commit**

```bash
git add ui/src/main/resources/app.css ui/src/main/java/dev/agentdoctor/ui/view/MainView.java
git commit -m "style(ui): polish dark theme and status bar"
```

---

## Task 23: Green build (app-image)

**Files:**
- Create: `scripts/build-green.ps1`
- Modify: `README.md`

- [ ] **Step 1: Create the packaging script**

`scripts/build-green.ps1`:

```powershell
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

mvn -q -pl ui -am clean package
mvn -q -pl ui dependency:copy-dependencies -DoutputDirectory=target/libs

$libs = Join-Path $root 'ui/target/libs'
Copy-Item (Join-Path $root 'ui/target/agentdoctor-ui-0.1.0.jar') $libs -Force
Copy-Item (Join-Path $root 'core/target/agentdoctor-core-0.1.0.jar') $libs -Force

jpackage `
  --type app-image `
  --name AgentDoctor `
  --input $libs `
  --main-jar agentdoctor-ui-0.1.0.jar `
  --main-class dev.agentdoctor.ui.MainApp `
  --module-path $libs `
  --add-modules javafx.controls,javafx.graphics,javafx.base `
  --dest (Join-Path $root 'dist') `
  --icon (Join-Path $root 'ui/src/main/resources/icons/app.ico')

Write-Host "Green build at dist/AgentDoctor"
```

- [ ] **Step 2: Run the script**

Run: `powershell -ExecutionPolicy Bypass -File scripts/build-green.ps1`

Expected: `dist/AgentDoctor/AgentDoctor.exe` exists and launches the app.

- [ ] **Step 3: Document it in README**

Add to `README.md`:

```markdown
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
```

- [ ] **Step 4: Commit**

```bash
git add scripts/build-green.ps1 README.md
git commit -m "build: add green app-image packaging script"
```

---

## Task 24: Installer and release checklist

**Files:**
- Create: `scripts/build-installer.ps1`
- Modify: `README.md`

- [ ] **Step 1: Create installer script**

`scripts/build-installer.ps1`:

```powershell
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

mvn -q -pl ui -am clean package
mvn -q -pl ui dependency:copy-dependencies -DoutputDirectory=target/libs

$libs = Join-Path $root 'ui/target/libs'
Copy-Item (Join-Path $root 'ui/target/agentdoctor-ui-0.1.0.jar') $libs -Force
Copy-Item (Join-Path $root 'core/target/agentdoctor-core-0.1.0.jar') $libs -Force

jpackage `
  --type exe `
  --name AgentDoctor `
  --app-version 0.1.0 `
  --input $libs `
  --main-jar agentdoctor-ui-0.1.0.jar `
  --main-class dev.agentdoctor.ui.MainApp `
  --module-path $libs `
  --add-modules javafx.controls,javafx.graphics,javafx.base `
  --dest (Join-Path $root 'dist') `
  --icon (Join-Path $root 'ui/src/main/resources/icons/app.ico') `
  --win-menu `
  --win-shortcut

Write-Host "Installer at dist/AgentDoctor-0.1.0.exe"
```

- [ ] **Step 2: Run the installer script**

Run: `powershell -ExecutionPolicy Bypass -File scripts/build-installer.ps1`

Expected: `dist/AgentDoctor-0.1.0.exe` is produced (requires WiX Toolset 3.x on PATH).

- [ ] **Step 3: Add release checklist to README**

Append:

```markdown
## 发布检查

- [ ] 绿色版和安装包都能启动
- [ ] README 写明未签名 exe 可能触发 SmartScreen
- [ ] Release 附 SHA256：`Get-FileHash dist/AgentDoctor-0.1.0.exe -Algorithm SHA256`
- [ ] 标注支持的 Agent 版本
```

- [ ] **Step 4: Final verification**

Run: `mvn -q test`

Expected: all core tests pass.

- [ ] **Step 5: Commit**

```bash
git add scripts/build-installer.ps1 README.md
git commit -m "build: add installer script and release checklist"
```

---

## Self-Review

**Spec coverage**

| Spec section | Task |
|---|---|
| 1.3 只读 / 不扫项目级 | Tasks 5-11 只读全局路径；无写入代码 |
| 3 FR-1 安装检测 | Task 3, 5-11 `isInstalled` |
| 3 FR-2 五类扫描 | Tasks 5-11 |
| 3 FR-3 按 Agent 展示 | Task 16-19 |
| 3 FR-4 原文预览 | Task 20 |
| 3 FR-5 重复/冲突 | Tasks 13-14 |
| 3 FR-6 JSON 导出 | Task 15, 21 |
| 3 FR-7 重新扫描 | Task 21 |
| 5 架构 | Tasks 1-3 |
| 6 数据模型 | Task 2 |
| 7 Scanner 映射 | Tasks 5-11 |
| 9 UI | Tasks 16-22 |
| 10 JSON schema | Task 15 |
| 11 打包 | Tasks 23-24 |
| 12 测试 | 每个 Scanner/检测器任务自带单测 |

**Placeholder scan:** No TBD/TODO. UI tasks that show "待实现" in Task 17 are intentionally replaced by real content in Task 18.

**Type consistency:** `AgentEnv` factory and record components are used consistently across Tasks 2-15. `McpTable` and `SkillsPane` constructor signatures are updated together in Task 20.

---

## Execution Handoff

Plan complete and saved to `docs/superpowers/plans/2026-12-05-agentdoctor.md`.
