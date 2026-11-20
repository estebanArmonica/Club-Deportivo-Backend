package com.clubdeportivo.services.pago.reminder.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.clubdeportivo.models.Apoderado;
import com.clubdeportivo.models.Inscripcion;
import com.clubdeportivo.repositories.IInscripcionRepository;
import com.clubdeportivo.services.mail.IEmailService;
import com.clubdeportivo.services.pago.reminder.IRecordatorioPagoService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.List;

@Slf4j 
@Service 
@RequiredArgsConstructor 
public class IRecordatorioPagoServiceImpl implements IRecordatorioPagoService{
    
    private final IInscripcionRepository inscripcionRepository;
    private final IEmailService emailService;

    @Override
    @Scheduled(cron = "0 0 9 * * ?")
    public void procesarRecordatorios() {
        LocalDate fechaLimite = LocalDate.now().plusDays(10); 

        // Nota: 'findByFechFinAfter' trae todas las que vencen DESPUÉS de esa fecha.
        // Si quieres exactamente las que vencen en 10 días, deberías usar 'findByFechFin(fechaLimite)'
        List<Inscripcion> inscripcionesPorVencer = inscripcionRepository.findByFechFin(fechaLimite);

        for (Inscripcion insc : inscripcionesPorVencer) {
            if (insc.getAlumno() == null || insc.getAlumno().getApoderados().isEmpty()) {
                continue; // Saltamos si el alumno no tiene apoderados
            }

            // Tomamos el primer apoderado
            Apoderado apoderado = (Apoderado) insc.getAlumno().getApoderados().toArray()[0];

            // 👇 1. Validamos que el apoderado tenga un usuario y un email válido
            if (apoderado != null && apoderado.getUsuario() != null && apoderado.getUsuario().getEmail() != null) {
                
                // 👇 2. Obtenemos el nombre del alumno desde su Usuario
                String nombreAlumno = "Alumno";
                if (insc.getAlumno().getUsuario() != null) {
                    nombreAlumno = insc.getAlumno().getUsuario().getNombre() + " " + insc.getAlumno().getUsuario().getApellido();
                }

                // 👇 3. Obtenemos el nombre del apoderado desde su Usuario
                String nombreApoderado = "Apoderado";
                if (apoderado.getUsuario() != null) {
                    nombreApoderado = apoderado.getUsuario().getNombre();
                }

                // Generamos el HTML
                String html = generarVistaPrevia(
                    nombreApoderado,
                    nombreAlumno,
                    insc.getFechFin().toString(),
                    insc.getGrupo().getPrecioPorClase().doubleValue()
                );

                // 👇 4. Enviamos el correo al EMAIL del usuario, no al contacto (que es teléfono)
                emailService.enviarCorreo(apoderado.getUsuario().getEmail(), "Recordatorio de Pago - VolgAthletics", html);
                log.info("Recordatorio enviado a: {}", apoderado.getUsuario().getEmail());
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
}