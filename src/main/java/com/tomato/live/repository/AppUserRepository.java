package com.tomato.live.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tomato.live.entity.AppUser;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByRoleAndPhone(String role, String phone);

    Optional<AppUser> findByIdAndEnabledTrue(UUID id);

    boolean existsByRoleAndPhone(String role, String phone);

    boolean existsByRoleAndActorId(String role, UUID actorId);
}