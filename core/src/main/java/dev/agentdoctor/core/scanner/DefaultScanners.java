package dev.agentdoctor.core.scanner;

import java.util.List;

public final class DefaultScanners {

    private DefaultScanners() {}

    public static List<AgentScanner> create() {
        return List.of(new ClaudeScanner(), new CodexScanner(), new OpencodeScanner());
    }
}
