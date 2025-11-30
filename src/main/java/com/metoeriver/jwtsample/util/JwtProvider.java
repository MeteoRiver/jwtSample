package com.metoeriver.jwtsample.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

@Component
public class JwtProvider {

    @Value("${spring.jwt.secret}")
    private String secret;
    private Key key;

    @Value("${spring.jwt.access.validity.ms}")
    private long accessValidity;

    @Value("${spring.jwt.refresh.validity.ms}")
    private long refreshValidity;

    @Value("${spring.jwt.remember.validity.ms}")
    private long rememberValidity;

    @PostConstruct
    public void init() {
        byte[] keBytes = Decoders.BASE64.decode(secret);
        this.key = Keys.hmacShaKeyFor(keBytes);
    }

    public String generateToken(CustomUserDetails userDetails) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + accessValidity);

        return Jwts.builder()
                .subject(String.valueOf(userDetails.getId()))
                .claim("username", userDetails.getUsername())
                .claim("role", userDetails.getRole())
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(CustomUserDetails userDetails, boolean rememberMe) {
        long ttl = rememberMe ? rememberValidity : refreshValidity;

        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttl);

        return Jwts.builder()
                .subject(String.valueOf(userDetails.getId()))
                .claim("type", "refresh")
                .claim("rememberMe", rememberMe)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    public Claims parseClaims(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith((SecretKey) key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try{
            parseClaims(token);
            return true;
        }catch (JwtException | IllegalArgumentException e){
            return false;
        }
    }

}
