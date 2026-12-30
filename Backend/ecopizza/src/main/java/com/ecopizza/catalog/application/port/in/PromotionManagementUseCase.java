package com.ecopizza.catalog.application.port.in;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PromotionManagementUseCase {

    List<Promotion> listarPromociones();

    List<Promotion> listarPromociones(boolean includeDeleted);

    PageResult<Promotion> listarPromocionesPaginadas(boolean includeDeleted, PageQuery query);

    PageResult<Promotion> listarActivasPaginadas(PageQuery query);

    List<Promotion> listarPromocionesActivas();

    List<Promotion> listarPromocionesActivasPorTipo(Promotion.ApplicableTo tipo);

    Optional<Promotion> obtenerPorId(Integer id);

    Optional<Promotion> obtenerPorCodigo(String code);

    Promotion crearPromocion(Promotion promotion);

    Promotion actualizarPromocion(Integer id, Promotion promocionActualizada);

    void eliminarPromocion(Integer id);

    boolean restaurarPromocion(Integer id);

    Promotion activarPromocion(Integer id);

    Promotion desactivarPromocion(Integer id);

    BigDecimal calcularDescuento(String code, BigDecimal orderTotal);

    BigDecimal calcularDescuento(Promotion promotion, BigDecimal orderTotal);

    void verificarReglasDeUsuario(Promotion promotion, Integer userId);

    Map<String, Object> validarPromocionParaUsuario(String code, BigDecimal orderTotal, Integer userId);

    Map<String, Object> validarPromocionConItems(String code, BigDecimal orderTotal, Integer userId, List<Map<String, Object>> items);

    void incrementarUsoPromocion(String code);

    List<Promotion> obtenerPromocionesProximasAVencer(int dias);

    boolean existePorCodigo(String code);
}
