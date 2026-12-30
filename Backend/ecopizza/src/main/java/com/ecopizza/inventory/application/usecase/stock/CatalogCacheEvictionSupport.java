package com.ecopizza.inventory.application.usecase.stock;

import com.ecopizza.inventory.domain.event.InventoryStockChangedEvent;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.DomainEventPublisherPort;

import java.util.List;

public class CatalogCacheEvictionSupport {

    private static final List<String> CATALOG_CACHES = List.of(
            "pizzas", "ingredients", "extras", "extrasDisponibles", "sizes");

    private final CachePort cachePort;
    private final DomainEventPublisherPort domainEventPublisherPort;

    public CatalogCacheEvictionSupport(CachePort cachePort, DomainEventPublisherPort domainEventPublisherPort) {
        this.cachePort = cachePort;
        this.domainEventPublisherPort = domainEventPublisherPort;
    }

    public void evictAndNotify() {
        if (cachePort != null) {
            cachePort.evictAll(CATALOG_CACHES);
        }
        if (domainEventPublisherPort != null) {
            domainEventPublisherPort.publish(new InventoryStockChangedEvent("INVENTORY_CHANGE"));
        }
    }
}
