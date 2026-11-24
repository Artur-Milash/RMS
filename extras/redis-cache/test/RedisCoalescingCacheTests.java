package com.rms.restaurant_management_system.common.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisCoalescingCacheTests {

    private static final String CACHE_KEY = "rms:cache:test";
    private static final String LOCK_KEY = CACHE_KEY + ":lock";

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private RedisCoalescingCache cache;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cache = new RedisCoalescingCache(redisTemplate, new ObjectMapper());
        ReflectionTestUtils.setField(cache, "enabled", true);
        ReflectionTestUtils.setField(cache, "lockLease", Duration.ofSeconds(30));
        ReflectionTestUtils.setField(cache, "lockWait", Duration.ofSeconds(5));
    }

    @Test
    void cacheMissLoadsAndStoresValueWithJitteredTtl() {
        when(valueOperations.get(CACHE_KEY)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq(LOCK_KEY), anyString(), eq(Duration.ofSeconds(30))))
                .thenReturn(true);
        Supplier<List<String>> loader = () -> List.of("item");

        List<String> result = cache.getOrLoad(
                CACHE_KEY,
                new TypeReference<>() {},
                Duration.ofSeconds(30),
                Duration.ofSeconds(10),
                loader
        );

        assertEquals(List.of("item"), result);
        ArgumentCaptor<Duration> ttl = ArgumentCaptor.forClass(Duration.class);
        verify(valueOperations).set(eq(CACHE_KEY), eq("[\"item\"]"), ttl.capture());
        assertTrue(ttl.getValue().compareTo(Duration.ofSeconds(20)) >= 0);
        assertTrue(ttl.getValue().compareTo(Duration.ofSeconds(40)) <= 0);
        verify(redisTemplate).execute(any(), eq(List.of(LOCK_KEY)), anyString());
    }

    @Test
    void waitingRequestUsesValueWrittenByLockOwner() {
        when(valueOperations.get(CACHE_KEY)).thenReturn(null, "[\"cached\"]");
        when(valueOperations.setIfAbsent(eq(LOCK_KEY), anyString(), any(Duration.class)))
                .thenReturn(false);
        AtomicBoolean loaderCalled = new AtomicBoolean();

        List<String> result = cache.getOrLoad(
                CACHE_KEY,
                new TypeReference<>() {},
                Duration.ofSeconds(30),
                Duration.ofSeconds(10),
                () -> {
                    loaderCalled.set(true);
                    return List.of("database");
                }
        );

        assertEquals(List.of("cached"), result);
        assertFalse(loaderCalled.get());
    }

    @Test
    void lockWaitTimeoutFailsInsteadOfLoadingWithoutCoordination() {
        when(valueOperations.get(CACHE_KEY)).thenReturn(null);
        when(valueOperations.setIfAbsent(eq(LOCK_KEY), anyString(), any(Duration.class)))
                .thenReturn(false);
        ReflectionTestUtils.setField(cache, "lockWait", Duration.ZERO);

        assertThrows(CacheRefreshTimeoutException.class, () -> cache.getOrLoad(
                CACHE_KEY,
                new TypeReference<List<String>>() {},
                Duration.ofSeconds(30),
                Duration.ofSeconds(10),
                List::of
        ));
    }

    @Test
    void absentEntityIsCachedAsNegativeSentinel() {
        when(valueOperations.get(CACHE_KEY)).thenReturn(null, null, "__RMS_CACHE_NULL__");
        when(valueOperations.setIfAbsent(eq(LOCK_KEY), anyString(), any(Duration.class)))
                .thenReturn(true);
        Supplier<Optional<String>> loader = Optional::empty;

        assertTrue(cache.getOrLoadOptional(
                CACHE_KEY,
                String.class,
                Duration.ofSeconds(10),
                Duration.ofSeconds(2),
                loader
        ).isEmpty());
        assertTrue(cache.getOrLoadOptional(
                CACHE_KEY,
                String.class,
                Duration.ofSeconds(10),
                Duration.ofSeconds(2),
                loader
        ).isEmpty());

        verify(valueOperations).set(eq(CACHE_KEY), eq("__RMS_CACHE_NULL__"), any(Duration.class));
        verify(valueOperations, times(1)).setIfAbsent(eq(LOCK_KEY), anyString(), any(Duration.class));
    }
}
