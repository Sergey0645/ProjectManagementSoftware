// Замісник справжнього сервісу завдань. Створює його лише під час першого звернення та передає йому операції.
package com.projectmanagement.service.proxy;

import com.projectmanagement.model.Task;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public class TaskServiceProxy implements TaskOperations {

    private final Supplier<? extends TaskOperations> factory;

    private TaskOperations realService;

    public TaskServiceProxy() {

        this(RealTaskService::new);
    }

    public TaskServiceProxy(
            Supplier<? extends TaskOperations> factory
    ) {

        this.factory = Objects.requireNonNull(factory);
    }

    // Створення реального сервісу при першому зверненні
    private synchronized TaskOperations getRealService() {

        if (realService == null) {

            realService = Objects.requireNonNull(
                    factory.get()
            );

            System.out.println(
                    "[Proxy] TaskService initialized"
            );
        }

        return realService;
    }

    // Отримання завдань
    @Override
    public List<Task> findAll() throws SQLException {

        return getRealService().findAll();
    }

    // Створення завдання
    @Override
    public Task create(Task task) throws SQLException {

        return getRealService().create(task);
    }

    // Редагування завдання
    @Override
    public Task update(int id, Task task)
            throws SQLException {

        return getRealService().update(id, task);
    }

    // Видалення завдання
    @Override
    public boolean delete(int id) throws SQLException {

        return getRealService().delete(id);
    }
}