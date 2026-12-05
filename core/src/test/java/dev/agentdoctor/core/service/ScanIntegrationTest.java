package dev.agentdoctor.core.service;

import dev.agentdoctor.core.model.AgentEnv;
import dev.agentdoctor.core.scanner.DefaultScanners;
import dev.agentdoctor.core.scanner.ScannerRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScanIntegrationTest {

    @Test
    void scansThreeAgentsFromFixtureHome(@TempDir Path home) throws IOException {
        Path fixtures = Path.of("src/test/resources/fixtures");
        copyTree(fixtures.resolve("claude"), home);
        copyTree(fixtures.resolve("codex"), home);
        copyTree(fixtures.resolve("opencode"), home);

        ScanService service = new ScanService(new ScannerRegistry(DefaultScanners.create()));
        List<AgentEnv> envs = service.scanAll(home);

        assertEquals(3, envs.size());
        assertTrue(envs.stream().allMatch(AgentEnv::installed));
        assertTrue(envs.stream().anyMatch(e -> e.agentId().equals("claude")));
        assertTrue(envs.stream().anyMatch(e -> e.agentId().equals("codex")));
        assertTrue(envs.stream().anyMatch(e -> e.agentId().equals("opencode")));
    }

    private static void copyTree(Path source, Path target) throws IOException {
        try (var stream = Files.walk(source)) {
            for (Path path : stream.toList()) {
                Path destination = target.resolve(source.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
