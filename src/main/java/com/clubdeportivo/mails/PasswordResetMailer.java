package com.clubdeportivo.mails;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.clubdeportivo.services.mail.IEmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Component 
@RequiredArgsConstructor
public class PasswordResetMailer {
    private final IEmailService emailService;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Async
    public void enviarEnlace(String email, String nombre, String token) {
        try {
            String enlace = frontendUrl + "/restablecer-password?token=" + token;
            emailService.enviarCorreo(email, "Restablecer contraseña - VolgAthletics",
                    "<html><body><h2>Hola " + HtmlUtils.htmlEscape(nombre) + "</h2>"
                  + "<p>Recibimos una solicitud para restablecer tu contraseña. "
                  + "El enlace vence en 30 minutos y solo puede usarse una vez.</p>"
                  + "<p><a href=\"" + enlace + "\">Restablecer contraseña</a></p>"
                  + "<p>Si no fuiste tú, ignora este correo.</p></body></html>");
        } catch (Exception e) {
            log.error("No se pudo enviar el correo de recuperación", e);   // sin el token ni el email en el log
        }
    }

    @Async 
    public void avisarCambio(String email, String nombre) {
        try {
            emailService.enviarCorreo(email, "Tu contraseña fue cambiada - VolgAthletics",
                    "<html><body><h2>Hola " + HtmlUtils.htmlEscape(nombre) + "</h2>"
                  + "<p>Tu contraseña fue cambiada. Si no fuiste tú, contacta al administrador.</p>"
                  + "</body></html>");
        } catch (Exception e) {
            log.error("No se pudo enviar el aviso de cambio de contraseña", e);
        }
    }
}
