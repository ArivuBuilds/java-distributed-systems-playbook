package com.arivubuilds.ai.tools.controller;

import com.arivubuilds.ai.tools.model.AgentToolRequest;
import com.arivubuilds.ai.tools.model.AgentToolResponse;
import com.arivubuilds.ai.tools.service.ToolExecutionOrchestrator;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai-tools")
public class AgentToolController {

    private final ToolExecutionOrchestrator orchestrator;

    public AgentToolController(ToolExecutionOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping(value = "/execute", produces = MediaType.APPLICATION_JSON_VALUE)
    public AgentToolResponse execute(@Valid @RequestBody AgentToolRequest request) {
        return orchestrator.runToolLoop(request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail handleSchemaError(IllegalArgumentException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        detail.setTitle("Tool Argument Schema Validation Failed");
        return detail;
    }
}
