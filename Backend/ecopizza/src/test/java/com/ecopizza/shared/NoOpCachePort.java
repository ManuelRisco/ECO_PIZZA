package com.ecopizza.shared;

import com.ecopizza.shared.domain.port.out.CachePort;

import java.util.Collection;
import java.util.function.Supplier;

public class NoOpCachePort implements CachePort {

    @Override
    public <T> T getOrCompute(String cacheName, Object key, Supplier<T> loader) {
        return loader != null ? loader.get() : null;
    }

    @Override
    public void evict(String cacheName, Object key) {
    }

    @Override
    public void evictAll(String cacheName) {
    }

    @Override
    public void evictAll(Collection<String> cacheNames) {
    }
}
