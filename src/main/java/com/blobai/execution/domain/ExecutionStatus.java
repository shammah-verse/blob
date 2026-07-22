package com.blobai.execution.domain;

/** Lifecycle states of an {@link Execution}. */
public enum ExecutionStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    CANCELLED;

    /** Whether this is a final state that must not transition further. */
    public boolean isTerminal() {
        return this == SUCCESS || this == FAILED || this == CANCELLED;
    }
}
