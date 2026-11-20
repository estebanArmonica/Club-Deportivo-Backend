package com.clubdeportivo.services.mail;

public interface IEmailService {
    void enviarCorreo(String destinatario, String asunto, String cuerpoHtml);
}
