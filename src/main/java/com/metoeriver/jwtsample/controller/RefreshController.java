package com.metoeriver.jwtsample.controller;

import com.metoeriver.jwtsample.entity.Users;
import com.metoeriver.jwtsample.repository.UsersRepository;
import com.metoeriver.jwtsample.service.RememberSessionService;
import com.metoeriver.jwtsample.util.CustomUserDetails;
import com.metoeriver.jwtsample.util.JwtProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
public class RefreshController {

    private final JwtProvider jwtProvider;
    private final RememberSessionService rememberSessionService;
    private final UsersRepository usersRepository;
    private static final String REFRESH_TOKEN_COOKIE = "REFRESH_TOKEN";
    private static final String ACCESS_TOKEN_COOKIE = "ACCESS_TOKEN";

    public RefreshController(JwtProvider jwtProvider, RememberSessionService rememberSessionService,
                             UsersRepository usersRepository) {
        this.jwtProvider = jwtProvider;
        this.rememberSessionService = rememberSessionService;
        this.usersRepository = usersRepository;
    }

    @PostMapping("/refresh")
    public ResponseEntity<String> refresh(HttpServletRequest request) {
        String oldRefreshToken = resolveRefreshTokenFromCookie(request);
        if(oldRefreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("RefreshToken이 비어있습니다.");
        }
        try{
            Claims claims = jwtProvider.parseClaims(oldRefreshToken);
            Long userId = Long.parseLong(claims.getSubject());
            boolean remember = claims.get("rememberMe", Boolean.class) != null
                    && claims.get("rememberMe", Boolean.class);

            Users user = usersRepository.findById(userId)
                    .orElseThrow(()-> new RuntimeException("사용자를 찾을 수 없습니다."));

            CustomUserDetails customUserDetails = new CustomUserDetails(user);

            String newAccessToken = jwtProvider.generateToken(customUserDetails);
            String newRefreshToken = jwtProvider.generateRefreshToken(customUserDetails, remember);

            boolean check = rememberSessionService.validateAndRotate(
                    userId,
                    oldRefreshToken,
                    newRefreshToken);
            if(!check){
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("세션이 유효하지 않습니다.");
            }
            ResponseCookie accessCookie = setAccessCookie(newAccessToken);
            ResponseCookie refreshCookie = setRefreshCookie(newRefreshToken, remember);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                    .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                    .body("갱신 완료");
        }catch (JwtException e){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("유효하지 않은 Refresh 토큰입니다.");
        }
    }

    private String resolveRefreshTokenFromCookie(HttpServletRequest request) {
        if(request.getCookies() == null) return null;
        for(Cookie cookie : request.getCookies()) {
            if(REFRESH_TOKEN_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ResponseCookie setAccessCookie(String accessToken){
        return ResponseCookie.from(ACCESS_TOKEN_COOKIE, accessToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .build();
    }

    private ResponseCookie setRefreshCookie(String refreshToken, boolean rememberMe){
        ResponseCookie responseCookie;
        if(rememberMe){
            responseCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE, refreshToken)
                    .httpOnly(true)
                    .secure(true)
                    .path("/")
                    .sameSite("Strict")
                    .maxAge(Duration.ofDays(30))
                    .build();
        }
        else{
            responseCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE, refreshToken)
                    .httpOnly(true)
                    .secure(true)
                    .path("/")
                    .sameSite("Strict")
                    .build();
        }
        return responseCookie;
    }

}
