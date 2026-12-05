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
