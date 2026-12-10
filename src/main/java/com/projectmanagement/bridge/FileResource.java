// Абстрактний клас для роботи з файлами: перевірка, завантаження, отримання та видалення файлів.
package com.projectmanagement.bridge;

import com.projectmanagement.model.StoredFile;
import com.projectmanagement.repository.FileRepository;
import com.projectmanagement.repository.FileRepository.FileType;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

public abstract class FileResource {

    public static final int MAX_FILE_SIZE =
            10 * 1024 * 1024;

    private final FileRepository repository;

    protected final FileStorage storage;

    private final FileType type;

    protected FileResource(
            FileRepository repository,
            FileStorage storage,
            FileType type
    ) {

        this.repository =
                Objects.requireNonNull(repository);

        this.storage =
                Objects.requireNonNull(storage);

        this.type =
                Objects.requireNonNull(type);
    }

    // Отримання списку файлів
    public List<StoredFile> findAll()
            throws SQLException {

        return repository.findAll(type);
    }

    // Завантаження файлу
    public int upload(
            int parentId,
            String fileName,
            byte[] content
    ) throws SQLException, IOException {

        if (parentId <= 0 ||
                !repository.parentExists(
                        type,
                        parentId
                )) {

            throw new IllegalArgumentException(
                    "Оберіть наявне завдання або версію"
            );
        }

        validateFileName(fileName);

        if (content == null ||
                content.length == 0) {

            throw new IllegalArgumentException(
                    "Файл порожній"
            );
        }

        if (content.length > MAX_FILE_SIZE) {

            throw new IllegalArgumentException(
                    "Максимальний розмір файлу — 10 МБ"
            );
        }

        String key =
                UUID.randomUUID() + ".bin";

        storage.save(key, content);

        try {

            return repository.create(
                    type,
                    parentId,
                    fileName,
                    key,
                    content.length
            );

        } catch (SQLException | RuntimeException e) {

            try {

                storage.delete(key);

            } catch (IOException cleanup) {

                e.addSuppressed(cleanup);
            }

            throw e;
        }
    }

    // Отримання інформації про файл
    public StoredFile getFile(int id)
            throws SQLException {

        StoredFile file =
                repository.findById(type, id);

        if (file == null) {

            throw new NoSuchElementException(
                    "Файл не знайдено"
            );
        }

        return file;
    }

    // Читання вмісту файлу
    public byte[] download(int id)
            throws SQLException, IOException {

        return storage.read(
                getFile(id).filePath()
        );
    }

    // Видалення файлу
    public boolean delete(int id)
            throws SQLException, IOException {

        StoredFile file = getFile(id);

        if (!repository.delete(type, id)) {

            throw new NoSuchElementException(
                    "Файл не знайдено"
            );
        }

        try {

            storage.delete(file.filePath());

            return true;

        } catch (IOException |
                 IllegalArgumentException e) {

            e.printStackTrace();

            return false;
        }
    }

    // Перевірка назви файлу
    private void validateFileName(String name) {

        if (name == null ||
                name.isBlank() ||
                name.length() > 255 ||
                name.contains("/") ||
                name.contains("\\") ||
                name.equals(".") ||
                name.equals("..") ||
                name.chars().anyMatch(
                        Character::isISOControl
                )) {

            throw new IllegalArgumentException(
                    "Некоректна назва файлу"
            );
        }
    }
}