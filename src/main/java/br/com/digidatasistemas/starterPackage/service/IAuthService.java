package br.com.digidatasistemas.starterPackage.service;

import br.com.digidatasistemas.starterPackage.controller.dto.request.LoginRequest;
import br.com.digidatasistemas.starterPackage.controller.dto.response.LoginResponse;

import br.com.digidatasistemas.starterPackage.controller.dto.response.SessionResponse;

public interface IAuthService {
    LoginResponse login(LoginRequest request);
    SessionResponse refresh(String refreshToken);
    void logout(String refreshToken);
}
