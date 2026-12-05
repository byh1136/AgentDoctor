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
