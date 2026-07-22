package com.blobai.execution.repository;

import com.blobai.execution.domain.Execution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ExecutionRepository extends JpaRepository<Execution, UUID> {

    @Query("select e from Execution e where e.id = :id")
    Optional<Execution> findByIdScoped(UUID id);
}
