package com.blobai.agent.repository;

import com.blobai.agent.domain.Agent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface AgentRepository extends JpaRepository<Agent, UUID> {

    @Query("select a from Agent a where a.deletedAt is null")
    Page<Agent> findAllActive(Pageable pageable);

    @Query("select a from Agent a where a.id = :id and a.deletedAt is null")
    Optional<Agent> findActiveById(UUID id);
}
