package com.metoeriver.jwtsample.repository;

import com.metoeriver.jwtsample.entity.RememberSessions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RememberSessionRepository extends JpaRepository<RememberSessions,Long> {
    Optional<RememberSessions> findByUserId(Long userId);
}
