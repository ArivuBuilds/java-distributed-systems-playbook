package com.arivubuilds.ai.reflection.controller;

import com.arivubuilds.ai.reflection.model.ReflectionAgentRequest;
import com.arivubuilds.ai.reflection.model.ReflectionAgentResponse;
import com.arivubuilds.ai.reflection.service.ReflectionLoopOrchestrator;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai-reflection")
public class ReflectionAgentController {

    private final ReflectionLoopOrchestrator orchestrator;

    public ReflectionAgentController(ReflectionLoopOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping(value = "/execute", produces = MediaType.APPLICATION_JSON_VALUE)
    public ReflectionAgentResponse execute(@Valid @RequestBody ReflectionAgentRequest request) {
        return orchestrator.runReflectionLoop(request);
    }
}
