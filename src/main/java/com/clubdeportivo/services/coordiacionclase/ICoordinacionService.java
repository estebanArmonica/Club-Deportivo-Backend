package com.clubdeportivo.services.coordiacionclase;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.clubdeportivo.dtos.coordinacionclase.CoordinacionCreateDTO;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionFiltro;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionResponderDTO;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionResponseDTO;


public interface ICoordinacionService {
    CoordinacionResponseDTO crear(CoordinacionCreateDTO req);
    Page<CoordinacionResponseDTO> listar(CoordinacionFiltro filtro, Pageable pageable);
    CoordinacionResponseDTO obtenerPorId(Long id);
    CoordinacionResponseDTO responder(Long id, CoordinacionResponderDTO req);
}
