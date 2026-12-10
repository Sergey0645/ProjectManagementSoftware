// Справжній сервіс управління завданнями, який успадковує бізнес-логіку TaskService та реалізує TaskOperations.
package com.projectmanagement.service.proxy;

import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.service.TaskService;

public class RealTaskService extends TaskService
        implements TaskOperations {

    public RealTaskService() {
        super();
    }

    public RealTaskService(TaskRepository repository) {
        super(repository);
    }
}