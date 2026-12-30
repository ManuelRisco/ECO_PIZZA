package com.ecopizza.catalog.domain.port.out;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.util.List;
import java.util.Optional;

public interface ExtraRepositoryPort {

    List<Extra> findAll();

    List<Extra> findByDeletedAtIsNullOrderByDisplayOrderAsc();

    PageResult<Extra> findAllOrderByDisplayOrderAsc(PageQuery query);

    PageResult<Extra> findByDeletedAtIsNullOrderByDisplayOrderAsc(PageQuery query);

    List<Extra> findByIsAvailableTrueAndDeletedAtIsNull();

    PageResult<Extra> findByIsAvailableTrueAndDeletedAtIsNullOrderByDisplayOrderAsc(PageQuery query);

    List<Extra> findByCategoryAndDeletedAtIsNullOrderByDisplayOrderAsc(Extra.ExtraCategory category);

    List<Extra> findByCategoryAndIsAvailableTrueAndDeletedAtIsNull(Extra.ExtraCategory category);

    List<Extra> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name);

    Optional<Extra> findById(Integer id);

    Optional<Extra> findByIdWithLock(Integer id);

    boolean existsByName(String name);

    Extra save(Extra extra);
}
