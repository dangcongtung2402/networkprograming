package com.dituvippro.util;

public final class AsyncErrors {

    private AsyncErrors() {}

    public static String message(Throwable throwable) {
        if (throwable == null) return "Lỗi kết nối";
        Throwable root = throwable;
        while (root.getCause() != null) root = root.getCause();
        return root.getMessage() != null && !root.getMessage().isBlank()
                ? root.getMessage() : "Lỗi kết nối";
    }
}
