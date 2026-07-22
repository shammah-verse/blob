package com.blobai.user.domain;

import com.blobai.common.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A Blob AI user account.
 *
 * <p>The {@link #role} here is the platform-level role. Organization-scoped
 * roles are stored on {@code OrganizationMember}.
 */
@Getter
@Setter
@Entity
@Table(name = "users")
@NoArgsConstructor
public class User extends SoftDeletableEntity {

    @Column(name = "email", nullable = false)
    private String email;

    /** BCrypt-hashed password. Never store or log the plain-text value. */
    @Column(name = "password", nullable = false)
    private String password;

    @Column(name = "full_name")
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private Role role = Role.MEMBER;
}
