package com.clubdeportivo.services.pago.reminder.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.models.Apoderado;
import com.clubdeportivo.models.Inscripcion;
import com.clubdeportivo.repositories.IInscripcionRepository;
import com.clubdeportivo.services.mail.IEmailService;
import com.clubdeportivo.services.pago.reminder.IRecordatorioPagoService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.ZoneId;

@Slf4j 
@Service 
@RequiredArgsConstructor 
public class IRecordatorioPagoServiceImpl implements IRecordatorioPagoService{
    
    private final IInscripcionRepository inscripcionRepository;
    private final IEmailService emailService;

    @Override
    @Scheduled(cron = "0 0 9 * * ?", zone = "America/Santiago")
    @Transactional(readOnly = true)
    public void procesarRecordatorios() {
        LocalDate fechaLimite = LocalDate.now(ZoneId.of("America/Santiago")).plusDays(10);

        for (Inscripcion insc : inscripcionRepository.findByFechFinAndEstado(fechaLimite, "activa")) {
            try {
                enviarRecordatorio(insc);
            } catch (Exception e) {   // un correo fallido no debe detener los demás
                log.error("No se pudo enviar el recordatorio de la inscripción {}", insc.getId(), e);
            }
        }
    }

    @Override
    public String generarVistaPrevia(String nombreApoderado, String nombreAlumno, String fechaVencimiento, double monto) {
        return "<html><body>" +
                "<h2>Hola " + nombreApoderado + "</h2>"+
                "<p>Te recordamos que el pago para el alumno <b>"+ nombreAlumno +"</b> vence el <b>"+ fechaVencimiento +"</b></p>"+
                "<p>Monto a pagar: <b>$"+ monto +"</b></p>"+
                "<br><p>Saludos, <br>Equipo VolgAthletics.</p>"+
               "</body></html>";
    }

    private void enviarRecordatorio(Inscripcion insc) {
        Alumno alumno = insc.getAlumno();
        if (alumno == null || alumno.getApoderados().isEmpty()) return;

        Apoderado apoderado = alumno.getApoderados().iterator().next();
        if (apoderado.getUsuario() == null || apoderado.getUsuario().getEmail() == null) return;

        String nombreAlumno = alumno.getUsuario() != null
                ? alumno.getUsuario().getNombre() + " " + alumno.getUsuario().getApellido()
                : "Alumno";

        String html = generarVistaPrevia(
                apoderado.getUsuario().getNombre(), nombreAlumno,
                insc.getFechFin().toString(), insc.getGrupo().getPrecioPorClase().doubleValue());

        emailService.enviarCorreo(apoderado.getUsuario().getEmail(),
                "Recordatorio de Pago - VolgAthletics", html);
        log.info("Recordatorio enviado a: {}", apoderado.getUsuario().getEmail());
    }
}