// Реалізує управління версіями програмного забезпечення, перевірку їхніх даних та прив'язування завдань.
package com.projectmanagement.service;

import com.projectmanagement.model.SoftwareVersion;
import com.projectmanagement.repository.VersionRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

public class VersionService {

    private final VersionRepository repository;

    public VersionService() {
        this(null);
    }

    public VersionService(Integer managerId) {
        repository = new VersionRepository(managerId);
    }

    private static final Set<String> STATUSES =
            Set.of("PLANNED", "RELEASED");

    public List<SoftwareVersion> findAll()
            throws SQLException {

        return repository.findAll();
    }

    public SoftwareVersion create(
            SoftwareVersion version
    ) throws SQLException {

        SoftwareVersion validated = validate(version, 0);

        int id = repository.create(validated);

        return requireVersion(id);
    }

    public SoftwareVersion update(
            int id,
            SoftwareVersion version
    ) throws SQLException {

        SoftwareVersion existing = requireVersion(id);

        if (version == null) {

            throw new IllegalArgumentException(
                    "Не передано дані версії"
            );
        }

        SoftwareVersion updated = new SoftwareVersion(
                id,
                existing.projectId(),
                version.versionNumber(),
                version.description(),
                version.releaseDate(),
                version.status(),
                null
        );

        updated = validate(updated, id);

        repository.update(updated);

        return requireVersion(id);
    }

    public void delete(int id)
            throws SQLException {

        requireVersion(id);

        if (!repository.delete(id)) {

            throw new IllegalStateException(
                    "Спочатку відв'яжіть завдання " +
                            "та видаліть файли версії"
            );
        }
    }

    public List<VersionRepository.VersionTask> findTasks()
            throws SQLException {

        return repository.findTasks();
    }

    public void attachTask(
            int versionId,
            int taskId
    ) throws SQLException {

        requireVersion(versionId);

        if (!repository.attachTask(versionId, taskId)) {

            throw new IllegalStateException(
                    "Завдання належить іншому проєкту, " +
                            "вже прив'язане до версії або не існує"
            );
        }
    }

    public void detachTask(
            int versionId,
            int taskId
    ) throws SQLException {

        requireVersion(versionId);

        if (!repository.detachTask(versionId, taskId)) {

            throw new NoSuchElementException(
                    "Зв'язок із завданням не знайдено"
            );
        }
    }

    private SoftwareVersion requireVersion(int id)
            throws SQLException {

        SoftwareVersion version = repository.findById(id);

        if (version == null) {

            throw new NoSuchElementException(
                    "Версію не знайдено"
            );
        }

        return version;
    }

    private SoftwareVersion validate(
            SoftwareVersion version,
            int excludedId
    ) throws SQLException {

        if (version == null) {

            throw new IllegalArgumentException(
                    "Не передано дані версії"
            );
        }

        if (version.projectId() <= 0 ||
                !repository.projectExists(version.projectId())) {

            throw new IllegalArgumentException(
                    "Оберіть наявний проєкт"
            );
        }

        String number = version.versionNumber() == null
                ? ""
                : version.versionNumber().trim();

        if (number.isBlank() || number.length() > 50) {

            throw new IllegalArgumentException(
                    "Вкажіть номер версії до 50 символів"
            );
        }

        if (repository.versionExists(
                version.projectId(),
                number,
                excludedId
        )) {

            throw new IllegalStateException(
                    "Версія з таким номером уже існує"
            );
        }

        String description = version.description() == null
                ? ""
                : version.description().trim();

        if (description.length() > 2000) {

            throw new IllegalArgumentException(
                    "Опис не повинен перевищувати 2000 символів"
            );
        }

        String status = version.status() == null
                ? "PLANNED"
                : version.status();

        if (!STATUSES.contains(status)) {

            throw new IllegalArgumentException(
                    "Некоректний статус версії"
            );
        }

        String date = version.releaseDate();

        if (date != null && !date.isBlank()) {

            try {

                LocalDate parsed = LocalDate.parse(date);

                if (parsed.getYear() < 1000 ||
                        parsed.getYear() > 9999) {

                    throw new IllegalArgumentException(
                            "Некоректний рік випуску"
                    );
                }

                date = parsed.toString();

            } catch (DateTimeParseException e) {

                throw new IllegalArgumentException(
                        "Некоректна дата випуску"
                );
            }

        } else {

            date = null;
        }

        return new SoftwareVersion(
                excludedId,
                version.projectId(),
                number,
                description,
                date,
                status,
                null
        );
    }
}