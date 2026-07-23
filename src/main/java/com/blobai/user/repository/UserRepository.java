package com.blobai.user.repository;

import com.blobai.user.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link User}. All lookups exclude soft-deleted rows so that a
 * removed account cannot authenticate or be resolved.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("select u from User u where lower(u.email) = lower(:email) and u.deletedAt is null")
    Optional<User> findActiveByEmail(String email);

    @Query("select (count(u) > 0) from User u where lower(u.email) = lower(:email) and u.deletedAt is null")
    boolean existsActiveByEmail(String email);

    @Query("select u from User u where u.id = :id and u.deletedAt is null")
    Optional<User> findActiveById(UUID id);

    @Query("select u from User u where u.id in :ids and u.deletedAt is null")
    List<User> findActiveByIds(Collection<UUID> ids);
}
