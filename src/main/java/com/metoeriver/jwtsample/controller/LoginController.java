package com.metoeriver.jwtsample.controller;

import com.metoeriver.jwtsample.dto.LoginRequest;
import com.metoeriver.jwtsample.entity.Users;
import com.metoeriver.jwtsample.repository.UsersRepository;
import com.metoeriver.jwtsample.service.RememberSessionService;
import com.metoeriver.jwtsample.util.CustomUserDetails;
import com.metoeriver.jwtsample.util.JwtProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
public class LoginController {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RememberSessionService rememberSessionService;

    public LoginController(UsersRepository usersRepository, PasswordEncoder passwordEncoder,
                           JwtProvider jwtProvider, RememberSessionService rememberSessionService) {
            this.usersRepository = usersRepository;
            this.passwordEncoder = passwordEncoder;
            this.jwtProvider = jwtProvider;
            this.rememberSessionService = rememberSessionService;
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest loginRequest) {
        Users user = usersRepository.findByUsername(loginRequest.username());

        if(!passwordEncoder.matches(loginRequest.password(), user.getPassword())) {
            throw new BadCredentialsException("비밀번호 오류");
        }

        boolean rememberMe = loginRequest.rememberMe();
        Long id = user.getId();
        CustomUserDetails customUserDetails = new CustomUserDetails(user);

        String accessToken = jwtProvider.generateToken(customUserDetails);
        String refreshToken = jwtProvider.generateRefreshToken(id, rememberMe);

        rememberSessionService.updateSession(user.getId(), refreshToken);

        ResponseCookie accessCookie = setAccessCookie(accessToken);
        ResponseCookie refreshCookie = setRefreshCookie(refreshToken, rememberMe);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body("로그인 완료");
        }

    private ResponseCookie setAccessCookie(String accessToken){
        return ResponseCookie.from("ACCESS_TOKEN", accessToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .build();
    }

    private ResponseCookie setRefreshCookie(String refreshToken, boolean rememberMe){
        ResponseCookie responseCookie;
        if(rememberMe){
            responseCookie = ResponseCookie.from("REFRESH_TOKEN", refreshToken)
                    .httpOnly(true)
                    .secure(true)
                    .path("/")
                    .sameSite("Strict")
                    .maxAge(Duration.ofDays(30))
                    .build();
        }
        else{
            responseCookie = ResponseCookie.from("REFRESH_TOKEN", refreshToken)
                    .httpOnly(true)
                    .secure(true)
                    .path("/")
                    .sameSite("Strict")
                    .build();
        }
        return responseCookie;
    }
}
