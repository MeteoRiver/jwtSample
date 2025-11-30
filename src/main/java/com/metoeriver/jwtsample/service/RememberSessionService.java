package com.metoeriver.jwtsample.service;

import com.metoeriver.jwtsample.entity.RememberSessions;
import com.metoeriver.jwtsample.entity.Users;
import com.metoeriver.jwtsample.repository.RememberSessionRepository;
import com.metoeriver.jwtsample.repository.UsersRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class RememberSessionService {

    private final RememberSessionRepository rememberSessionRepository;
    private final UsersRepository usersRepository;

    public RememberSessionService(RememberSessionRepository rememberSessionRepository, UsersRepository usersRepository) {
        this.rememberSessionRepository = rememberSessionRepository;
        this.usersRepository = usersRepository;
    }

    //로그인 성공 시 세션 저장 및 업데이트
    public void updateSession(Long userId, String refreshToken){

        Users users = usersRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지않는 사용자입니다"));

        RememberSessions session = rememberSessionRepository
                .findByUserId(userId)
                .orElseGet(()-> {
                    RememberSessions s = new RememberSessions(users, LocalDateTime.now());
                    return rememberSessionRepository.save(s);
                });
        session.update(refreshToken, LocalDateTime.now());
        rememberSessionRepository.save(session);
    }

    //refresh 호출 시 토큰 검사 후 회전
    public boolean validateAndRotate(Long userId, String oldRefreshToken, String newRefreshToken){
        RememberSessions sessions = rememberSessionRepository
                .findByUserId(userId).orElse(null);

        if(sessions == null){
            return false;
        }
        //현재 저장된 토큰과 비교
        if(!Objects.equals(sessions.getCurrentRefreshToken(), oldRefreshToken)){
            return false;
        }
        //마지막 접속시간 오래되면 자동로그인 만료
        if(sessions.getLastAccessAt() != null && sessions.getLastAccessAt().isBefore(LocalDateTime.now().minusDays(7))){
            return false;
        }

        //회전
        sessions.update(newRefreshToken, LocalDateTime.now());
        rememberSessionRepository.save(sessions);
        return true;
    }

}
