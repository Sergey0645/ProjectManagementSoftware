// Організовує роботу з файловими вкладеннями та файлами версій через компоненти патерну Bridge.
package com.projectmanagement.service;

import com.projectmanagement.bridge.*;
import com.projectmanagement.model.StoredFile;
import com.projectmanagement.repository.FileRepository;
import com.projectmanagement.repository.FileRepository.FileType;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class FileService {

    public static final int MAX_FILE_SIZE =
            FileResource.MAX_FILE_SIZE;

    private final FileStorage storage;

    private final Map<FileType, FileResource> resources;

    // Режим адміністратора
    public FileService() {
        this((Integer) null);
    }

    // Режим керівника
    public FileService(Integer managerId) {

        this(
                new FileRepository(managerId),
                new LocalFileStorage(
                        Path.of("uploads")
                )
        );
    }

    // Режим розробника
    public static FileService forDeveloper(int userId) {

        return new FileService(

                new FileRepository(null, userId),

                new LocalFileStorage(
                        Path.of("uploads")
                )
        );
    }

    // Підключення реалізації сховища
    public FileService(
            FileRepository repository,
            FileStorage storage
    ) {

        this.storage =
                Objects.requireNonNull(storage);

        this.resources = Map.of(

                FileType.ATTACHMENT,

                new AttachmentResource(
                        repository,
                        storage
                ),

                FileType.VERSION_FILE,

                new VersionFileResource(
                        repository,
                        storage
                )
        );
    }

    // Вибір типу файлового ресурсу
    private FileResource resource(FileType type) {

        return resources.get(
                Objects.requireNonNull(type)
        );
    }

    // Отримання списку файлів
    public List<StoredFile> findAll(FileType type)
            throws SQLException {

        return resource(type).findAll();
    }

    // Завантаження файлу
    public int upload(
            FileType type,
            int parentId,
            String fileName,
            byte[] content
    ) throws SQLException, IOException {

        return resource(type).upload(
                parentId,
                fileName,
                content
        );
    }

    // Отримання інформації про файл
    public StoredFile getFile(
            FileType type,
            int id
    ) throws SQLException {

        return resource(type).getFile(id);
    }

    // Отримання вмісту файлу
    public byte[] download(StoredFile file)
            throws IOException {

        return storage.read(
                file.filePath()
        );
    }

    // Видалення файлу
    public boolean delete(
            FileType type,
            int id
    ) throws SQLException, IOException {

        return resource(type).delete(id);
    }
}
