package com.blobai.organization.dto;

import com.blobai.user.domain.Role;
import jakarta.validation.constraints.NotNull;

/** Payload for changing an existing member's organization-scoped role. */
public record UpdateMemberRoleRequest(

        @NotNull(message = "role is required")
        Role role
) {
}
