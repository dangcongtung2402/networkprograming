package com.dituvippro.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tìm tài nguyên ứng dụng ở classpath và ở cây dự án khi chạy trực tiếp từ IDE.
 */
final class ResourceLocator {

    private ResourceLocator() {
    }

    static URL find(String resourcePath, Class<?> anchor, Path workingDirectory) {
        if (resourcePath == null || resourcePath.isBlank() || anchor == null) {
            return null;
        }

        String cleanPath = resourcePath.replace('\\', '/');
        while (cleanPath.startsWith("/")) {
            cleanPath = cleanPath.substring(1);
        }
        if (cleanPath.isBlank()) {
            return null;
        }

        URL located = anchor.getResource("/" + cleanPath);
        if (located != null) {
            return located;
        }

        located = fromClassLoader(anchor.getClassLoader(), cleanPath);
        if (located == null) {
            located = fromClassLoader(Thread.currentThread().getContextClassLoader(), cleanPath);
        }
        if (located == null) {
            located = ClassLoader.getSystemResource(cleanPath);
        }
        if (located != null) {
            return located;
        }

        if (workingDirectory != null) {
            located = fromDirectory(workingDirectory.resolve("src/main/resources"), cleanPath);
            if (located == null) {
                located = fromDirectory(workingDirectory.resolve("target/classes"), cleanPath);
            }
            if (located != null) {
                return located;
            }
        }

        return fromCodeLocation(anchor, cleanPath);
    }

    private static URL fromClassLoader(ClassLoader loader, String cleanPath) {
        return loader == null ? null : loader.getResource(cleanPath);
    }

    private static URL fromCodeLocation(Class<?> anchor, String cleanPath) {
        try {
            URL location = anchor.getProtectionDomain().getCodeSource().getLocation();
            if (!"file".equalsIgnoreCase(location.getProtocol())) {
                return null;
            }

            Path classLocation = Path.of(location.toURI());
            URL located = fromDirectory(classLocation, cleanPath);
            if (located != null || !Files.isDirectory(classLocation)) {
                return located;
            }

            Path targetDirectory = classLocation.getParent();
            Path projectDirectory = targetDirectory == null ? null : targetDirectory.getParent();
            return projectDirectory == null
                    ? null
                    : fromDirectory(projectDirectory.resolve("src/main/resources"), cleanPath);
        } catch (NullPointerException | URISyntaxException | IllegalArgumentException exception) {
            return null;
        }
    }

    private static URL fromDirectory(Path root, String cleanPath) {
        try {
            Path normalizedRoot = root.toAbsolutePath().normalize();
            Path candidate = normalizedRoot.resolve(cleanPath).normalize();
            if (!candidate.startsWith(normalizedRoot) || !Files.isRegularFile(candidate)) {
                return null;
            }
            URI uri = candidate.toUri();
            return uri.toURL();
        } catch (Exception exception) {
            return null;
        }
    }
}
