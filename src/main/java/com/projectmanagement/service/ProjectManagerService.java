// Реалізує бізнес-логіку призначення та зміни відповідальних керівників проєктів.
package com.projectmanagement.service;

import com.projectmanagement.repository.ProjectManagerRepository;

import java.sql.SQLException;
import java.util.List;

public class ProjectManagerService {

    private final ProjectManagerRepository repository =
            new ProjectManagerRepository();

    public List<ProjectManagerRepository.Assignment> findAll()
            throws SQLException {

        return repository.findAll();
    }

    public void assign(
            int projectId,
            Integer managerId
    ) throws SQLException {

        if (projectId <= 0
                || (managerId != null && managerId <= 0)) {

            throw new IllegalArgumentException(
                    "Некоректний ID"
            );
        }

        repository.assign(projectId, managerId);
    }
}
