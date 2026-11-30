package com.arivubuilds.ai.gpupools.controller;

import com.arivubuilds.ai.gpupools.exception.BatchBulkheadSaturatedException;
import com.arivubuilds.ai.gpupools.model.GpuDispatchRequest;
import com.arivubuilds.ai.gpupools.model.GpuDispatchResponse;
import com.arivubuilds.ai.gpupools.service.GpuPoolSchedulerService;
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
@RequestMapping("/api/v1/gpu-pools")
public class GpuPoolController {

    private final GpuPoolSchedulerService schedulerService;

    public GpuPoolController(GpuPoolSchedulerService schedulerService) {
        this.schedulerService = schedulerService;
    }

    @PostMapping(value = "/dispatch", produces = MediaType.APPLICATION_JSON_VALUE)
    public GpuDispatchResponse dispatch(@Valid @RequestBody GpuDispatchRequest request) {
        return schedulerService.dispatch(request);
    }

    @ExceptionHandler(BatchBulkheadSaturatedException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public ProblemDetail handleBatchBulkheadSaturated(BatchBulkheadSaturatedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        detail.setTitle("BATCH_P2 GPU Bulkhead Saturated");
        detail.setProperty("poolId", ex.getPoolId());
        detail.setProperty("currentQueueDepth", ex.getCurrentQueueDepth());
        detail.setProperty("maxQueueDepth", ex.getMaxQueueDepth());
        return detail;
    }
}
