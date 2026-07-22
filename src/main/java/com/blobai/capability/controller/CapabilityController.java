package com.blobai.capability.controller;

import com.blobai.capability.dto.CapabilityCreationResult;
import com.blobai.capability.dto.CapabilityResponse;
import com.blobai.capability.dto.CreateCapabilityRequest;
import com.blobai.capability.service.CapabilityService;
import com.blobai.common.api.ApiResponse;
import com.blobai.common.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/capabilities")
public class CapabilityController {

    private final CapabilityService capabilityService;

    public CapabilityController(CapabilityService capabilityService) {
        this.capabilityService = capabilityService;
    }

    /**
     * Creates a capability, or evolves an equivalent existing one. The response
     * body's {@code created} flag distinguishes the two outcomes.
     */
    @PostMapping
    public ApiResponse<CapabilityCreationResult> create(
            @Valid @RequestBody CreateCapabilityRequest request) {
        return ApiResponse.success(capabilityService.create(request));
    }

    @GetMapping
    public ApiResponse<PageResponse<CapabilityResponse>> list(
            @RequestParam UUID organizationId,
            Pageable pageable) {
        return ApiResponse.success(capabilityService.list(organizationId, pageable));
    }

    @GetMapping("/search")
    public ApiResponse<PageResponse<CapabilityResponse>> search(
            @RequestParam UUID organizationId,
            @RequestParam(required = false, defaultValue = "") String query,
            Pageable pageable) {
        return ApiResponse.success(capabilityService.search(organizationId, query, pageable));
    }
}
