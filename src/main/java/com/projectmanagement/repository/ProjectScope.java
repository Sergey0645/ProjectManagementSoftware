// Формує обмеження для SQL-запитів, щоб керівник мав доступ лише до призначених йому проєктів.
package com.projectmanagement.repository;

import java.sql.*;

// Обмеження SQL-запитів проєктами керівника.
final class ProjectScope {

    private final Integer managerId;

    ProjectScope(Integer managerId) {

        if (managerId != null && managerId <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID керівника"
            );
        }

        this.managerId = managerId;
    }

    String filter(String column) {

        return managerId == null ? "" :
                " AND " + column +
                        " IN (SELECT id FROM projects WHERE manager_id = ?) ";
    }

    void bind(PreparedStatement ps, int index)
            throws SQLException {

        if (managerId != null) {
            ps.setInt(index, managerId);
        }
    }
}