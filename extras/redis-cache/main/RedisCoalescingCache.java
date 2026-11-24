package com.rms.restaurant_management_system.common.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class RedisCoalescingCache {

    private static final String NULL_VALUE = "__RMS_CACHE_NULL__";
    private static final long POLL_INTERVAL_MILLIS = 25;
    private static final DefaultRedisScript<Long> RELEASE_LOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end",
            Long.class
    );

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.cache.enabled:true}")
    private boolean enabled;

    @Value("${app.cache.lock-lease:30s}")
    private Duration lockLease;

    @Value("${app.cache.lock-wait:5s}")
    private Duration lockWait;

    public <T> T getOrLoad(
            String key,
            TypeReference<T> valueType,
            Duration baseTtl,
            Duration jitter,
            Supplier<T> loader
    ) {
        JavaType javaType = objectMapper.getTypeFactory().constructType(valueType);
        return getOrLoadOptional(key, javaType, baseTtl, jitter, () -> Optional.of(loader.get()))
                .orElseThrow();
    }

    public <T> Optional<T> getOrLoadOptional(
            String key,
            Class<T> valueType,
            Duration baseTtl,
            Duration jitter,
            Supplier<Optional<T>> loader
    ) {
        JavaType javaType = objectMapper.getTypeFactory().constructType(valueType);
        return getOrLoadOptional(key, javaType, baseTtl, jitter, loader);
    }

    public void evictAfterCommit(String key) {
        if (!enabled) {
            return;
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            redisTemplate.delete(key);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                redisTemplate.delete(key);
            }
        });
    }

    public String generation(String key) {
        if (!enabled) {
            return "disabled";
        }
        String generation = redisTemplate.opsForValue().get(key);
        if (generation == null) {
            return "0";
        }
        return generation;
    }

    public void bumpGenerationAfterCommit(String key) {
        if (!enabled) {
            return;
        }

        Runnable bumpGeneration = () -> redisTemplate.opsForValue().increment(key);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            bumpGeneration.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                bumpGeneration.run();
            }
        });
    }

    private <T> Optional<T> getOrLoadOptional(
            String key,
            JavaType valueType,
            Duration baseTtl,
            Duration jitter,
            Supplier<Optional<T>> loader
    ) {
        if (!enabled) {
            return loader.get();
        }

        CacheEntry<T> cached = read(key, valueType);
        if (cached.found()) {
            return Optional.ofNullable(cached.value());
        }

        String lockKey = key + ":lock";
        String lockToken = UUID.randomUUID().toString();
        long deadline = System.nanoTime() + lockWait.toNanos();
        while (!Boolean.TRUE.equals(redisTemplate.opsForValue()
                .setIfAbsent(lockKey, lockToken, lockLease))) {
            cached = read(key, valueType);
            if (cached.found()) {
                return Optional.ofNullable(cached.value());
            }
            if (System.nanoTime() >= deadline) {
                throw new CacheRefreshTimeoutException("Timed out waiting for cache refresh: " + key);
            }
            pauseBeforeRetry();
        }

        try {
            cached = read(key, valueType);
            if (cached.found()) {
                return Optional.ofNullable(cached.value());
            }

            Optional<T> loaded = loader.get();
            write(key, loaded, valueType, randomizedTtl(baseTtl, jitter));
            return loaded;
        } finally {
            redisTemplate.execute(RELEASE_LOCK_SCRIPT, List.of(lockKey), lockToken);
        }
    }

    private <T> CacheEntry<T> read(String key, JavaType valueType) {
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return new CacheEntry<>(false, null);
        }
        if (NULL_VALUE.equals(value)) {
            return new CacheEntry<>(true, null);
        }

        try {
            return new CacheEntry<>(true, objectMapper.readValue(value, valueType));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not deserialize cached value for key: " + key, exception);
        }
    }

    private <T> void write(String key, Optional<T> value, JavaType valueType, Duration ttl) {
        String serialized;
        if (value.isEmpty()) {
            serialized = NULL_VALUE;
        } else {
            try {
                serialized = objectMapper.writerFor(valueType).writeValueAsString(value.get());
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException("Could not serialize cached value for key: " + key, exception);
            }
        }
        redisTemplate.opsForValue().set(key, serialized, ttl);
    }

    private Duration randomizedTtl(Duration baseTtl, Duration jitter) {
        long jitterMillis = jitter.toMillis();
        if (jitterMillis <= 0) {
            return baseTtl;
        }
        long offset = ThreadLocalRandom.current().nextLong(-jitterMillis, jitterMillis + 1);
        return Duration.ofMillis(Math.max(1, baseTtl.toMillis() + offset));
    }

    private void pauseBeforeRetry() {
        try {
            Thread.sleep(POLL_INTERVAL_MILLIS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new CacheRefreshTimeoutException("Interrupted while waiting for cache refresh", exception);
        }
    }

    private record CacheEntry<T>(boolean found, T value) {
    }
}
