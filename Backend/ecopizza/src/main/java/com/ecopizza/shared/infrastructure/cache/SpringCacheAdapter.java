package com.ecopizza.shared.infrastructure.cache;

import com.ecopizza.shared.domain.port.out.CachePort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.function.Supplier;

@Component
public class SpringCacheAdapter implements CachePort {

    private final CacheManager cacheManager;

    public SpringCacheAdapter(@Autowired(required = false) CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getOrCompute(String cacheName, Object key, Supplier<T> loader) {
        if (loader == null) {
            return null;
        }
        if (cacheManager == null || cacheName == null || key == null) {
            return loader.get();
        }
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return loader.get();
        }
        Cache.ValueWrapper wrapper = cache.get(key);
        if (wrapper != null) {
            return (T) wrapper.get();
        }
        T value = loader.get();
        if (value != null) {
            cache.put(key, value);
        }
        return value;
    }

    @Override
    public void evict(String cacheName, Object key) {
        if (cacheManager == null || cacheName == null || key == null) {
            return;
        }
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }

    @Override
    public void evictAll(String cacheName) {
        if (cacheManager == null || cacheName == null) {
            return;
        }
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

    @Override
    public void evictAll(Collection<String> cacheNames) {
        if (cacheNames == null) {
            return;
        }
        for (String name : cacheNames) {
            evictAll(name);
        }
    }
}
