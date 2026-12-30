package com.ecopizza.shared.domain.port.out;

import java.util.Collection;
import java.util.function.Supplier;

public interface CachePort {

    <T> T getOrCompute(String cacheName, Object key, Supplier<T> loader);

    void evict(String cacheName, Object key);

    void evictAll(String cacheName);

    void evictAll(Collection<String> cacheNames);
}
