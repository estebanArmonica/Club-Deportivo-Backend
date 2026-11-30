package com.clubdeportivo.services.club;

import com.clubdeportivo.dtos.club.ClubFiltro;
import com.clubdeportivo.dtos.club.ClubRequestDTO;
import com.clubdeportivo.dtos.club.EstadisticasClubDTO;
import com.clubdeportivo.models.Club;

import java.util.List;

public interface IClubService {
    Club create(ClubRequestDTO request);
    Club update(Long id, ClubRequestDTO request);
    void deleteLogical(Long id);

    Club findById(Long id);
    List<Club> search(ClubFiltro filtro);

    EstadisticasClubDTO getEstadisticas();
}
