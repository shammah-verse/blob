package com.blobai.execution.controller;

import com.blobai.common.api.ApiResponse;
import com.blobai.execution.dto.CompleteExecutionRequest;
import com.blobai.execution.dto.CreateExecutionRequest;
import com.blobai.execution.dto.ExecutionResponse;
import com.blobai.execution.service.ExecutionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/executions")
public class ExecutionController {

    private final ExecutionService executionService;

    public ExecutionController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ExecutionResponse> create(@Valid @RequestBody CreateExecutionRequest request) {
        return ApiResponse.success(executionService.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<ExecutionResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(executionService.getById(id));
    }

    @PatchMapping("/{id}/complete")
    public ApiResponse<ExecutionResponse> complete(@PathVariable UUID id,
                                                   @Valid @RequestBody CompleteExecutionRequest request) {
        return ApiResponse.success(executionService.complete(id, request));
    }
}
