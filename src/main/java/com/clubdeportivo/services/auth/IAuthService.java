package com.clubdeportivo.services.auth;

import com.clubdeportivo.dtos.auth.AuthResponseDTO;
import com.clubdeportivo.dtos.auth.LoginRequest;
import com.clubdeportivo.dtos.user.UsuarioCreateDTO;

public interface IAuthService {
    AuthResponseDTO login(LoginRequest request);
    AuthResponseDTO register(UsuarioCreateDTO request);
    AuthResponseDTO refresh(String refreshToken);
    void logout(String refreshToken);
}
