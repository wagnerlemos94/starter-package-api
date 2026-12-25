package br.com.digidatasistemas.starterPackage.controller.dto.response;

public record SessionResponse(String token, long expiresInToken, String username, String refreshToken) {}
