package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Size;

import java.util.List;
import java.util.Optional;

public interface SizeManagementUseCase {

    List<Size> listarSizes();

    List<Size> listarSizes(boolean includeDeleted);

    Optional<Size> obtenerPorId(Integer id);

    Size crearSize(Size size);

    Size actualizarSize(Integer id, Size size);

    void eliminarSize(Integer id);

    boolean restaurarSize(Integer id);
}
