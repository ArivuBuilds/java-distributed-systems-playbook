package com.arivubuilds.ai.tools.registry;

import java.util.Map;

public interface DomainToolHandler {

    String toolName();

    boolean isMutating();

    String execute(String tenantId, Map<String, Object> arguments);
}
