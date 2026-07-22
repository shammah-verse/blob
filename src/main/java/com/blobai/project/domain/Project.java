package com.blobai.project.domain;

import com.blobai.common.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * A connected software project belonging to an organization (a Spring Boot app,
 * a React app, a mobile app, ...). Projects are the context in which agents run
 * executions and capabilities are reused.
 */
@Getter
@Setter
@Entity
@Table(name = "projects")
@NoArgsConstructor
public class Project extends SoftDeletableEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "repository_url", length = 1024)
    private String repositoryUrl;

    @Column(name = "project_type", length = 100)
    private String projectType;
}
