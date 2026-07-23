package com.blobai.organization.controller;

import com.blobai.common.api.ApiResponse;
import com.blobai.organization.dto.AddMemberRequest;
import com.blobai.organization.dto.CreateOrganizationRequest;
import com.blobai.organization.dto.MemberResponse;
import com.blobai.organization.dto.OrganizationResponse;
import com.blobai.organization.dto.UpdateMemberRoleRequest;
import com.blobai.organization.service.OrganizationMemberService;
import com.blobai.organization.service.OrganizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;
    private final OrganizationMemberService memberService;

    public OrganizationController(OrganizationService organizationService,
                                  OrganizationMemberService memberService) {
        this.organizationService = organizationService;
        this.memberService = memberService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrganizationResponse> create(@Valid @RequestBody CreateOrganizationRequest request) {
        return ApiResponse.success(organizationService.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrganizationResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(organizationService.getById(id));
    }

    // ── Member management ────────────────────────────────────────────────────

    @GetMapping("/{id}/members")
    public ApiResponse<List<MemberResponse>> listMembers(@PathVariable UUID id) {
        return ApiResponse.success(memberService.listMembers(id));
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MemberResponse> addMember(
            @PathVariable UUID id,
            @Valid @RequestBody AddMemberRequest request) {
        return ApiResponse.success(memberService.addMember(id, request));
    }

    @PatchMapping("/{id}/members/{userId}")
    public ApiResponse<MemberResponse> updateMemberRole(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateMemberRoleRequest request) {
        return ApiResponse.success(memberService.updateRole(id, userId, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
        memberService.removeMember(id, userId);
    }
}
