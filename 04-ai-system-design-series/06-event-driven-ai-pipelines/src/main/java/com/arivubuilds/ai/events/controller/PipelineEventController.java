package com.arivubuilds.ai.events.controller;

import com.arivubuilds.ai.events.model.DocumentIngestEvent;
import com.arivubuilds.ai.events.model.PipelineExecutionResult;
import com.arivubuilds.ai.events.service.EventDrivenPipelineService;
import com.arivubuilds.ai.events.store.IdempotencyAndDlqStore;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ai-events")
public class PipelineEventController {

    private final EventDrivenPipelineService pipelineService;
    private final IdempotencyAndDlqStore store;

    public PipelineEventController(EventDrivenPipelineService pipelineService, IdempotencyAndDlqStore store) {
        this.pipelineService = pipelineService;
        this.store = store;
    }

    @PostMapping(value = "/ingest", produces = MediaType.APPLICATION_JSON_VALUE)
    public PipelineExecutionResult ingest(@Valid @RequestBody DocumentIngestEvent event) {
        return pipelineService.processEvent(event);
    }

    @GetMapping(value = "/dlq", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<PipelineExecutionResult> deadLetters() {
        return store.getDeadLetterQueue();
    }
}
