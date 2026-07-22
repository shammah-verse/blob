package com.blobai.execution.domain;

/** Lifecycle states of an {@link Execution}. */
public enum ExecutionStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    CANCELLED
}
