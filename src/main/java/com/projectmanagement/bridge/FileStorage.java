// Інтерфейс, який визначає спільні операції збереження, читання та видалення файлів.
package com.projectmanagement.bridge;

import java.io.IOException;

public interface FileStorage {

    void save(String key, byte[] content)
            throws IOException;

    byte[] read(String key)
            throws IOException;

    void delete(String key)
            throws IOException;
}