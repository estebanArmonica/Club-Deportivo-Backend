package com.clubdeportivo.controllers;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.clubdeportivo.services.mail.IEmailService;

import io.swagger.v3.oas.annotations.parameters.RequestBody;
import lombok.RequiredArgsConstructor;

@RestController 
@RequestMapping("api/v1/comunicacion")
@RequiredArgsConstructor
public class ComunicacionController {

    private final IEmailService emailService;

    @PostMapping("/enviar-personalizado")
    public ResponseEntity<String> enviarCorreoManual(@RequestBody Map<String, String> payload) {
        String emailDestino = payload.get("email");
        String asunto = payload.get("asunto");
        String mensaje = payload.get("mensaje");

        if (emailDestino == null || asunto == null || mensaje == null) {
            return ResponseEntity.badRequest().body("Faltan datos oblogatorios.");
        }

        emailService.enviarCorreo(emailDestino, asunto, mensaje);
        return ResponseEntity.ok("Correo enviado exitosamente.");
    }
}
