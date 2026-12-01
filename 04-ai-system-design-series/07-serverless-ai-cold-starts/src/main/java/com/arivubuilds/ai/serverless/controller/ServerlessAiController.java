package com.arivubuilds.ai.serverless.controller;

import com.arivubuilds.ai.serverless.model.ServerlessInferenceRequest;
import com.arivubuilds.ai.serverless.model.ServerlessInferenceResponse;
import com.arivubuilds.ai.serverless.service.ServerlessInferenceService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/serverless-ai")
public class ServerlessAiController {

    private final ServerlessInferenceService inferenceService;

    public ServerlessAiController(ServerlessInferenceService inferenceService) {
        this.inferenceService = inferenceService;
    }

    @PostMapping(value = "/infer", produces = MediaType.APPLICATION_JSON_VALUE)
    public ServerlessInferenceResponse infer(@Valid @RequestBody ServerlessInferenceRequest request) {
        return inferenceService.infer(request);
    }

    @PostMapping(value = "/prewarm", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> prewarm(@RequestParam(defaultValue = "2") int targetWarmWorkers) {
        int newlyWarmed = inferenceService.prewarmPool(targetWarmWorkers);
        return Map.of("targetWarmWorkers", targetWarmWorkers, "newlyWarmed", newlyWarmed);
    }
}
