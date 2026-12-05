package dev.agentdoctor.core.scanner;

import dev.agentdoctor.core.model.AgentEnv;

import java.nio.file.Path;

public interface AgentScanner {
    String agentId();
    String displayName();
    boolean isInstalled(Path home);
    AgentEnv scan(Path home) throws ScanException;
}
