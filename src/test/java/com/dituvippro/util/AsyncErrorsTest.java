package com.dituvippro.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AsyncErrorsTest {

    @Test
    void returnsTheRootCauseMessageForAsyncFailures() {
        Throwable failure = new CompletionException(new IllegalStateException("Server đã ngắt kết nối"));

        assertEquals("Server đã ngắt kết nối", AsyncErrors.message(failure));
    }

    @Test
    void returnsAFriendlyFallbackWhenNoMessageExists() {
        assertEquals("Lỗi kết nối", AsyncErrors.message(new RuntimeException()));
    }
}
