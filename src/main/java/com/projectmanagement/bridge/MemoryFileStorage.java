// Альтернативне файлове сховище, яке зберігає файли в оперативній пам'яті.
package com.projectmanagement.bridge;

import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryFileStorage implements FileStorage {

    private final Map<String, byte[]> files =
            new ConcurrentHashMap<>();

    @Override
    public void save(String key, byte[] content)
            throws IOException {

        if (files.putIfAbsent(
                key,
                content.clone()
        ) != null) {

            throw new IOException(
                    "Файл уже існує"
            );
        }
    }

    @Override
    public byte[] read(String key) {

        byte[] content = files.get(key);

        if (content == null) {

            throw new NoSuchElementException(
                    "Файл відсутній у сховищі"
            );
        }

        return content.clone();
    }

    @Override
    public void delete(String key) {

        files.remove(key);
    }
}