package com.blobai.organization.domain;

import com.blobai.common.domain.BaseEntity;
import com.blobai.user.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Membership of a user in an organization, carrying the organization-scoped
 * role. This join entity is the authority for multi-tenant access: a user may
 * only act within organizations for which a membership row exists.
 *
 * <p>References are stored as raw UUID foreign keys rather than ORM associations
 * to keep tenant-scoped queries explicit and avoid accidental lazy-loading of
 * cross-aggregate graphs.
 */
@Getter
@Setter
@Entity
@Table(name = "organization_members")
@NoArgsConstructor
public class OrganizationMember extends BaseEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private Role role = Role.MEMBER;
}
