package com.clubdeportivo.mappers.club;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.club.ClubOpcionDTO;
import com.clubdeportivo.dtos.club.ClubResponseDTO;
import com.clubdeportivo.models.Club;

@Component
public class ClubMapper {
    public ClubResponseDTO toResponse(Club c) {
        return new ClubResponseDTO(
                c.getId(), c.getNombre(), c.getCuit(), c.getTelefono(),
                c.getEmail(), c.getDireccion(), c.getActivo(), c.getFechCreacion()
        );
    }

    public List<ClubResponseDTO> toResponseList(List<Club> clubes) {
        return clubes.stream().map(this::toResponse).toList();
    }

    public List<ClubOpcionDTO> toOpcionesList(List<Club> clubes) {
        return clubes.stream()
                .map(c -> new ClubOpcionDTO(c.getId(), c.getNombre(), c.getCuit()))
                .toList();
    }
}
