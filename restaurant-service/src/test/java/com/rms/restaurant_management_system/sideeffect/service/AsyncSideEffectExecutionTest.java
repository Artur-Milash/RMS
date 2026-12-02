package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.config.AsyncExecutionConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        AsyncExecutionConfig.class,
        AsyncSideEffectExecutionTest.TestConfiguration.class
})
@TestPropertySource(properties = "app.side-effects.timeout-seconds=1")
class AsyncSideEffectExecutionTest {

    @org.springframework.beans.factory.annotation.Autowired
    private ProbeService probeService;

    @Autowired
    private AsyncSideEffectObserver observer;

    @Test
    void runsIndependentCallsConcurrentlyAndCombinesTheirResults() throws Exception {
        CountDownLatch bothStarted = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        CompletableFuture<String> first = probeService.runFirst(bothStarted, release);
        CompletableFuture<String> second = probeService.runSecond(bothStarted, release);

        try {
            assertTrue(bothStarted.await(2, TimeUnit.SECONDS));
        } finally {
            release.countDown();
        }

        String combined = first.thenCombine(second, (left, right) -> left + "+" + right)
                .get(2, TimeUnit.SECONDS);

        assertTrue(combined.contains("first@rms-side-effects-"));
        assertTrue(combined.contains("second@rms-side-effects-"));
    }

    @Test
    void exceptionallyRecoversFromAsyncFailure() throws Exception {
        String result = probeService.fail()
                .exceptionally(failure -> "recovered")
                .get(2, TimeUnit.SECONDS);

        assertEquals("recovered", result);
    }

    @Test
    void observerTimesOutAnUnfinishedFuture() throws Exception {
        CompletableFuture<String> future = new CompletableFuture<>();
        observer.observe("test operation", future);

        ExecutionException exception = assertThrows(ExecutionException.class,
                () -> future.get(2, TimeUnit.SECONDS));

        assertTrue(exception.getCause() instanceof TimeoutException);
    }

    @Test
    void runsRejectedWorkOnCallerThreadWhenBoundedExecutorIsFull() throws Exception {
        CountDownLatch runningStarted = new CountDownLatch(1);
        CountDownLatch releaseRunning = new CountDownLatch(1);
        CompletableFuture<String> running = probeService.runOnSmallExecutor(runningStarted, releaseRunning);
        CompletableFuture<String> queued = null;

        try {
            assertTrue(runningStarted.await(2, TimeUnit.SECONDS));
            queued = probeService.smallExecutorThreadName();
            String callerThread = Thread.currentThread().getName();

            String overflowThread = probeService.smallExecutorThreadName()
                    .get(2, TimeUnit.SECONDS);

            assertEquals(callerThread, overflowThread);
        } finally {
            releaseRunning.countDown();
        }

        assertTrue(running.get(2, TimeUnit.SECONDS).startsWith("rms-small-side-effects-"));
        assertTrue(queued.get(2, TimeUnit.SECONDS).startsWith("rms-small-side-effects-"));
    }

    @Configuration
    static class TestConfiguration {

        @Bean
        ProbeService probeService() {
            return new ProbeService();
        }

        @Bean
        AsyncSideEffectObserver asyncSideEffectObserver() {
            return new AsyncSideEffectObserver(1);
        }

        @Bean("smallSideEffectExecutor")
        TaskExecutor smallSideEffectExecutor() {
            ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
            executor.setCorePoolSize(1);
            executor.setMaxPoolSize(1);
            executor.setQueueCapacity(1);
            executor.setThreadNamePrefix("rms-small-side-effects-");
            executor.setRejectedExecutionHandler((task, pool) -> {
                if (pool.isShutdown()) {
                    throw new org.springframework.core.task.TaskRejectedException("Test executor is shut down");
                }
                task.run();
            });
            executor.setWaitForTasksToCompleteOnShutdown(true);
            executor.setAwaitTerminationSeconds(2);
            return executor;
        }
    }

    static class ProbeService {

        @Async("sideEffectExecutor")
        public CompletableFuture<String> runFirst(
                CountDownLatch started,
                CountDownLatch release) {
            return runTask("first", started, release);
        }

        @Async("sideEffectExecutor")
        public CompletableFuture<String> runSecond(
                CountDownLatch started,
                CountDownLatch release) {
            return runTask("second", started, release);
        }

        private CompletableFuture<String> runTask(
                String value,
                CountDownLatch started,
                CountDownLatch release) {
            started.countDown();
            await(release);
            return CompletableFuture.completedFuture(value + "@" + Thread.currentThread().getName());
        }

        @Async("sideEffectExecutor")
        public CompletableFuture<String> fail() {
            throw new IllegalStateException("Expected async failure");
        }

        @Async("smallSideEffectExecutor")
        public CompletableFuture<String> runOnSmallExecutor(
                CountDownLatch started,
                CountDownLatch release) {
            started.countDown();
            await(release);
            return CompletableFuture.completedFuture(Thread.currentThread().getName());
        }

        @Async("smallSideEffectExecutor")
        public CompletableFuture<String> smallExecutorThreadName() {
            return CompletableFuture.completedFuture(Thread.currentThread().getName());
        }

        private static void await(CountDownLatch latch) {
            try {
                if (!latch.await(2, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting for test release");
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Test task interrupted", exception);
            }
        }
    }
}
