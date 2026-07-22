package com.blobai.organization.domain;

import com.blobai.common.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A tenant in the platform: a company or team. Every tenant-scoped resource
 * (projects, capabilities, executions, workflows) belongs to exactly one
 * organization, and access is mediated through {@link OrganizationMember}.
 */
@Getter
@Setter
@Entity
@Table(name = "organizations")
@NoArgsConstructor
public class Organization extends SoftDeletableEntity {

    @Column(name = "name", nullable = false)
    private String name;

    /** URL-friendly unique identifier within the platform. */
    @Column(name = "slug", nullable = false)
    private String slug;

    @Column(name = "description")
    private String description;
}
