package com.clubdeportivo.services.categoria;

import java.util.List;

import com.clubdeportivo.models.Categoria;
import com.clubdeportivo.dtos.categoria.CategoriaFiltro;
import com.clubdeportivo.dtos.categoria.CategoriaRequestDTO;
import com.clubdeportivo.dtos.categoria.EstadisticasCategoriaDTO;

public interface ICategoriaService {
  Categoria create(CategoriaRequestDTO request);
  Categoria update(Long id, CategoriaRequestDTO request);
  void deleteLogical(Long id);
  Categoria findById(Long id);
  List<Categoria> search(CategoriaFiltro filtro);
  EstadisticasCategoriaDTO getEstadisticas();
}
