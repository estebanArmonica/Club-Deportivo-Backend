package com.clubdeportivo.validators;

import com.clubdeportivo.utils.RutUtils;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RutValidator implements ConstraintValidator<Rut, String> {
    
    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        if (value == null || value.isBlank()) return true;   // la obligatoriedad la da @NotBlank

        String limpio = RutUtils.normalizar(value);
        if (limpio == null) return false;

        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char dv = limpio.charAt(limpio.length() - 1);
        return RutUtils.calcularDv(cuerpo) == dv;
    }
}
