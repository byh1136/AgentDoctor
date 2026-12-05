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
