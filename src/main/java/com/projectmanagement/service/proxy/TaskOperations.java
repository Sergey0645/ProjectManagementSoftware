// Спільний інтерфейс операцій із завданнями для справжнього сервісу та його замісника.
package com.projectmanagement.service.proxy;

import com.projectmanagement.model.Task;

import java.sql.SQLException;
import java.util.List;

public interface TaskOperations {

    List<Task> findAll() throws SQLException;

    Task create(Task task) throws SQLException;

    Task update(int id, Task task) throws SQLException;

    boolean delete(int id) throws SQLException;
}