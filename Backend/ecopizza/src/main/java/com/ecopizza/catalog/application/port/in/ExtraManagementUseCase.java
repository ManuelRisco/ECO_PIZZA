package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.util.List;
import java.util.Optional;

public interface ExtraManagementUseCase {

    List<Extra> listarExtras();

    List<Extra> listarExtras(boolean includeDeleted);

    PageResult<Extra> listarExtrasPaginados(boolean includeDeleted, PageQuery query);

    List<Extra> listarExtrasDisponibles();

    PageResult<Extra> listarExtrasDisponiblesPaginados(PageQuery query);

    List<Extra> listarExtrasPorCategoria(Extra.ExtraCategory category);

    List<Extra> listarExtrasDisponiblesPorCategoria(Extra.ExtraCategory category);

    Optional<Extra> obtenerPorId(Integer id);

    List<Extra> buscarPorNombre(String nombre);

    Extra crearExtra(Extra extra);

    Extra actualizarExtra(Integer id, Extra extraActualizado);

    void eliminarExtra(Integer id);

    Extra cambiarDisponibilidad(Integer id, boolean disponible);

    Extra cambiarDisponibilidad(Integer id);

    boolean restaurarExtra(Integer id);

    boolean existePorNombre(String nombre);
}
