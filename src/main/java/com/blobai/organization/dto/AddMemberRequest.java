package com.blobai.organization.dto;

import com.blobai.user.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Payload for adding an existing user to an organization by email. */
public record AddMemberRequest(

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid address")
        @Size(max = 255)
        String email,

        @NotNull(message = "role is required")
        Role role
) {
}
