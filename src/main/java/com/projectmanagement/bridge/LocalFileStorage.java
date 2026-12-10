// Реалізує фізичне зберігання файлів на диску за допомогою Java NIO.
package com.projectmanagement.bridge;

import java.io.IOException;
import java.nio.file.*;
import java.util.NoSuchElementException;

public class LocalFileStorage implements FileStorage {

    private final Path directory;

    public LocalFileStorage(Path directory) {

        this.directory = directory
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public void save(String key, byte[] content)
            throws IOException {

        Files.createDirectories(directory);

        Path path = resolve(key);

        Files.createFile(path);

        try {

            Files.write(path, content);

        } catch (IOException e) {

            try {

                Files.deleteIfExists(path);

            } catch (IOException cleanup) {

                e.addSuppressed(cleanup);
            }

            throw e;
        }
    }

    @Override
    public byte[] read(String key)
            throws IOException {

        Path path = resolve(key);

        if (!Files.isRegularFile(
                path,
                LinkOption.NOFOLLOW_LINKS
        )) {

            throw new NoSuchElementException(
                    "Файл відсутній у сховищі"
            );
        }

        return Files.readAllBytes(path);
    }

    @Override
    public void delete(String key)
            throws IOException {

        Files.deleteIfExists(resolve(key));
    }

    private Path resolve(String key) {

        if (key == null ||
                !key.matches(
                        "[0-9a-fA-F-]{36}\\.bin"
                )) {

            throw new IllegalArgumentException(
                    "Некоректний шлях до файлу"
            );
        }

        Path path = directory
                .resolve(key)
                .normalize();

        if (!path.startsWith(directory)) {

            throw new IllegalArgumentException(
                    "Некоректний шлях до файлу"
            );
        }

        return path;
    }
}