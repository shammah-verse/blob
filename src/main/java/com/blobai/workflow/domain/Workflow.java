package com.blobai.workflow.domain;

import com.blobai.common.domain.SoftDeletableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A reusable, ordered problem-solving process belonging to an organization (for
 * example: analyze project → add dependencies → configure security → create
 * authentication service → execute tests).
 *
 * <p>A workflow is the executable recipe a {@link com.blobai.capability.domain.Capability}
 * can reference. This aggregate is CRUD + reference wiring only; an execution
 * engine that runs the steps is a later bounded context. The ordered
 * {@link WorkflowStep} list is persisted in the {@code steps} jsonb column.
 */
@Getter
@Setter
@Entity
@Table(name = "workflows")
@NoArgsConstructor
public class Workflow extends SoftDeletableEntity {

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "steps", nullable = false)
    private List<WorkflowStep> steps = new ArrayList<>();
}
