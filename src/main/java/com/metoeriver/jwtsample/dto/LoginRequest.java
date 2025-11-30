package com.metoeriver.jwtsample.dto;

public record LoginRequest(
        String username,
        String password,
        Boolean rememberMe
) {}
