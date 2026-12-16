package io.github.JamongFriend.HayaAi.auth.presentation.dto;

/**
 * 로그인 요청 JSON: {"userId": "...", "password": "..."}
 * userId 는 환경변수 AUTH_USERNAME 의 계정 아이디와 비교된다.
 */
public record LoginRequest(
        String userId,
        String password
) {}
