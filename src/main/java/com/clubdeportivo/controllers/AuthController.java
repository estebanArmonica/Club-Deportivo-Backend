package com.clubdeportivo.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.clubdeportivo.dtos.auth.AuthResponseDTO;
import com.clubdeportivo.dtos.auth.ForgotPasswordRequest;
import com.clubdeportivo.dtos.auth.LoginRequest;
import com.clubdeportivo.dtos.auth.RefreshRequest;
import com.clubdeportivo.dtos.auth.ResetPasswordRequest;
import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.services.auth.IAuthService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description="Autenticacion y sesiones")
public class AuthController {
    private final IAuthService authService;

    /**
     * ========================================================================
     * Método POST
     * ========================================================================
    */

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponseDTO> register(@Valid @RequestBody UsuarioCreateDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDTO> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    } 

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgot(@Valid @RequestBody ForgotPasswordRequest req, HttpServletRequest http) {
        authService.solicitarReset(req.email(), http.getRemoteAddr());
        return ResponseEntity.accepted().build();       // 202 siempre, exista o no el email
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordRequest req) {
        authService.restablecer(req);
        return ResponseEntity.noContent().build();
    }
}
