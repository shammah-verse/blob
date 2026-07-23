package com.blobai.workflow.domain;

/**
 * A single ordered step within a {@link Workflow}. Steps are stored as an ordered
 * JSON array in the {@code workflows.steps} column, so this type is a plain,
 * serializable value object rather than a JPA entity.
 *
 * @param order       1-based position of the step within the workflow
 * @param name        short imperative label (e.g. "add dependencies")
 * @param description optional elaboration of what the step does
 */
public record WorkflowStep(int order, String name, String description) {
}
