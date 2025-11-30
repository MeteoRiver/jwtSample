package com.metoeriver.jwtsample.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class RememberSessions {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private Users user;

    private String currentRefreshToken;
    private LocalDateTime lastAccessAt;

    public RememberSessions() {
    }

    public String getCurrentRefreshToken() {
        return currentRefreshToken;
    }

    public LocalDateTime getLastAccessAt() {
        return lastAccessAt;
    }

    public RememberSessions(Users user, LocalDateTime lastAccessAt) {
        this.user = user;
        this.lastAccessAt = lastAccessAt;
    }
    public void update(String currentRefreshToken, LocalDateTime lastAccessAt) {
        this.currentRefreshToken = currentRefreshToken;
        this.lastAccessAt = lastAccessAt;
    }

}


