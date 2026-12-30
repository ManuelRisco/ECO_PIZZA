package com.ecopizza.catalog.application.usecase.promotion;

import com.ecopizza.catalog.application.port.in.PromotionManagementUseCase;
import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PromotionCoordinator implements PromotionManagementUseCase {

    private final PromotionCrudHandler crudHandler;
    private final PromotionValidationHandler validationHandler;
    private final PromotionUsageHandler usageHandler;

    public PromotionCoordinator(PromotionCrudHandler crudHandler,
                                PromotionValidationHandler validationHandler,
                                PromotionUsageHandler usageHandler) {
        this.crudHandler = crudHandler;
        this.validationHandler = validationHandler;
        this.usageHandler = usageHandler;
    }

    @Override
    public List<Promotion> listarPromociones() {
        return crudHandler.listarPromociones();
    }

    @Override
    public List<Promotion> listarPromociones(boolean includeDeleted) {
        return crudHandler.listarPromociones(includeDeleted);
    }

    @Override
    public PageResult<Promotion> listarPromocionesPaginadas(boolean includeDeleted, PageQuery query) {
        return crudHandler.listarPromocionesPaginadas(includeDeleted, query);
    }

    @Override
    public PageResult<Promotion> listarActivasPaginadas(PageQuery query) {
        return crudHandler.listarActivasPaginadas(query);
    }

    @Override
    public List<Promotion> listarPromocionesActivas() {
        return crudHandler.listarPromocionesActivas();
    }

    @Override
    public List<Promotion> listarPromocionesActivasPorTipo(Promotion.ApplicableTo tipo) {
        return crudHandler.listarPromocionesActivasPorTipo(tipo);
    }

    @Override
    public Optional<Promotion> obtenerPorId(Integer id) {
        return crudHandler.obtenerPorId(id);
    }

    @Override
    public Optional<Promotion> obtenerPorCodigo(String code) {
        return crudHandler.obtenerPorCodigo(code);
    }

    @Override
    public Promotion crearPromocion(Promotion promotion) {
        return crudHandler.crearPromocion(promotion);
    }

    @Override
    public Promotion actualizarPromocion(Integer id, Promotion promocionActualizada) {
        return crudHandler.actualizarPromocion(id, promocionActualizada);
    }

    @Override
    public void eliminarPromocion(Integer id) {
        crudHandler.eliminarPromocion(id);
    }

    @Override
    public boolean restaurarPromocion(Integer id) {
        return crudHandler.restaurarPromocion(id);
    }

    @Override
    public Promotion activarPromocion(Integer id) {
        return crudHandler.activarPromocion(id);
    }

    @Override
    public Promotion desactivarPromocion(Integer id) {
        return crudHandler.desactivarPromocion(id);
    }

    @Override
    public BigDecimal calcularDescuento(String code, BigDecimal orderTotal) {
        return validationHandler.calcularDescuento(code, orderTotal);
    }

    @Override
    public BigDecimal calcularDescuento(Promotion promotion, BigDecimal orderTotal) {
        return validationHandler.calcularDescuento(promotion, orderTotal);
    }

    @Override
    public void verificarReglasDeUsuario(Promotion promotion, Integer userId) {
        validationHandler.verificarReglasDeUsuario(promotion, userId);
    }

    @Override
    public Map<String, Object> validarPromocionParaUsuario(String code, BigDecimal orderTotal, Integer userId) {
        return validationHandler.validarPromocionParaUsuario(code, orderTotal, userId);
    }

    @Override
    public Map<String, Object> validarPromocionConItems(String code, BigDecimal orderTotal, Integer userId, List<Map<String, Object>> items) {
        return validationHandler.validarPromocionConItems(code, orderTotal, userId, items);
    }

    @Override
    public void incrementarUsoPromocion(String code) {
        usageHandler.incrementarUsoPromocion(code);
    }

    @Override
    public List<Promotion> obtenerPromocionesProximasAVencer(int dias) {
        return crudHandler.obtenerPromocionesProximasAVencer(dias);
    }

    @Override
    public boolean existePorCodigo(String code) {
        return crudHandler.existePorCodigo(code);
    }
}
