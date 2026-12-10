// Забезпечує відображення, створення, редагування, видалення та фільтрацію завдань.
// Управління завданнями
const taskDialog = document.getElementById("task-dialog");
const taskForm = document.getElementById("task-form");
const taskList = document.getElementById("task-list");
const taskError = document.getElementById("task-error");

const taskProjectSelect =
    document.getElementById("task-project");

const taskAssigneeSelect =
    document.getElementById("task-assignee");

const taskSaveButton =
    document.getElementById("save-task");

let tasks = [], taskProjects = [];
let editingTask = null;

let taskLoadId = 0, assigneeLoadId = 0;

let taskDialogLoading = false;
let assigneesLoading = false;
let assigneesFailed = false;
let taskSaving = false;

const taskStatusNames = {
    TODO: "До виконання",
    IN_PROGRESS: "У процесі",
    DONE: "Виконано"
};

const taskStatusClasses = {
    TODO: "planned",
    IN_PROGRESS: "active",
    DONE: "completed"
};

const priorityNames = {
    LOW: "Низький",
    MEDIUM: "Середній",
    HIGH: "Високий"
};

// Завантаження завдань
async function loadTasks() {

    const requestId = ++taskLoadId;
    const user = window.projectHubUser;
    const isDeveloper = user?.role === "DEVELOPER";

    try {

        const [loadedTasks, loadedProjects] =
            await Promise.all([

                teamRequest("/api/tasks"),

                isDeveloper
                    ? Promise.resolve([])
                    : teamRequest("/api/projects")
            ]);

        if (requestId !== taskLoadId ||
            window.projectHubUser !== user) return;

        tasks = loadedTasks;

        taskProjects = isDeveloper

            ? [...new Map(tasks.map(task => [

                task.projectId,

                {
                    id: task.projectId,

                    name: task.projectName ||
                        `#${task.projectId}`
                }

            ])).values()]

            : loadedProjects;

        updateTaskProjectFilter();

        const statusFilter =
            document.getElementById("task-status-filter");

        const savedStatus = readProjectHubFilter(
            "projecthub.tasks.status",
            statusFilter.value
        );

        statusFilter.value =
            Object.hasOwn(taskStatusNames, savedStatus)
                ? savedStatus
                : "";

        saveProjectHubFilter(
            "projecthub.tasks.status",
            statusFilter.value
        );

        renderTasks();

    } catch (error) {

        if (requestId === taskLoadId) {

            tasks = [];
            taskProjects = [];

            taskList.replaceChildren(
                teamElement(
                    "p", "error-message", error.message
                )
            );
        }
    }
}

// Заповнення фільтра проєктів
function updateTaskProjectFilter() {

    const filter =
        document.getElementById("task-project-filter");

    const previousValue = readProjectHubFilter(
        "projecthub.tasks.project",
        filter.value
    );

    filter.replaceChildren(
        new Option("Усі проєкти", "")
    );

    taskProjects.forEach(p =>
        filter.append(new Option(p.name, String(p.id)))
    );

    if (taskProjects.some(
        p => String(p.id) === previousValue
    )) {

        filter.value = previousValue;
    }

    saveProjectHubFilter(
        "projecthub.tasks.project",
        filter.value
    );
}

// Фільтрація завдань
function renderTasks() {

    const projectId = getValue("task-project-filter");
    const status = getValue("task-status-filter");

    const filtered = tasks.filter(t =>
        (!projectId || String(t.projectId) === projectId)
        && (!status || t.status === status)
    );

    taskList.replaceChildren();

    if (!filtered.length) {

        taskList.append(
            teamElement(
                "p", "empty-state", "Завдань не знайдено"
            )
        );

    } else {

        filtered.forEach(t =>
            taskList.append(createTaskCard(t))
        );
    }
}

// Картка завдання
function createTaskCard(task) {

    const card =
        teamElement("article", "project-card");

    const title =
        teamElement("div", "project-title");

    title.append(

        teamElement("h3", "", task.title),

        teamElement(
            "span",
            "status " + (taskStatusClasses[task.status] || ""),
            taskStatusNames[task.status] || task.status
        )
    );

    const description = teamElement(
        "p",
        "project-description",
        task.description || "Опис відсутній"
    );

    const meta = teamElement("div", "project-meta");

    meta.append(

        teamElement(
            "span", "",
            "Проєкт: " +
            (task.projectName || task.projectId)
        ),

        teamElement(
            "span", "",
            "Пріоритет: " +
            (priorityNames[task.priority] || task.priority)
        ),

        teamElement(
            "span", "",
            "Виконавець: " +
            (task.assigneeName || "Не призначено")
        ),

        teamElement(
            "span", "",
            "Термін: " + (task.dueDate || "Не вказано")
        )
    );

    const actions =
        teamElement("div", "project-actions");

    // Повноваження розробника
    if (window.projectHubUser?.role === "DEVELOPER") {

        const select = teamElement("select");

        select.setAttribute(
            "aria-label",
            "Новий статус завдання"
        );

        Object.entries(taskStatusNames)
            .forEach(([value, name]) => {

                select.append(
                    new Option(name, value)
                );
            });

        select.value = task.status;

        const saveButton = teamButton(

            "Змінити статус",

            "edit-button",

            async button => {

                button.disabled = true;
                select.disabled = true;

                try {

                    await teamRequest(

                        `/api/tasks/${task.id}/status`,

                        "PUT",

                        {
                            status: select.value
                        }
                    );

                    await loadTasks();

                    showMessage(
                        "Статус завдання успішно змінено."
                    );

                } catch (error) {

                    showMessage(
                        error.message, "error"
                    );

                } finally {

                    select.disabled = false;

                    button.disabled =
                        select.value === task.status;
                }
            }
        );

        saveButton.disabled = true;

        select.addEventListener("change", () => {

            saveButton.disabled =
                select.value === task.status;
        });

        actions.append(select, saveButton);

    } else {

        // Повноваження адміністратора та керівника
        actions.append(

            teamButton(
                "Редагувати",
                "edit-button",
                () => openTaskDialog(task)
            ),

            teamButton(
                "Видалити",
                "delete-button",
                b => deleteTask(task, b)
            )
        );
    }

    card.append(title, description, meta, actions);

    if (window.projectHubUser?.role === "DEVELOPER") {

        card.append(
            createDeveloperAttachments(task)
        );
    }

    return card;
}

// Доступність кнопки збереження
function updateTaskSaveButton() {

    taskSaveButton.disabled =
        taskSaving ||
        assigneesLoading ||
        assigneesFailed;
}

// Завантаження виконавців
async function loadTaskAssignees(selectedId = null) {

    const requestId = ++assigneeLoadId;

    assigneesLoading = true;
    assigneesFailed = false;

    updateTaskSaveButton();

    taskAssigneeSelect.replaceChildren(
        new Option("Не призначено", "")
    );

    taskAssigneeSelect.disabled = true;

    const project = taskProjects.find(
        p => String(p.id) === taskProjectSelect.value
    );

    try {

        if (!project || project.teamId == null) {

            if (selectedId != null) {

                taskError.textContent =
                    "Попередній виконавець більше не належить до команди проєкту.";
            }

            return;
        }

        const members = await teamRequest(
            `/api/team-members/${project.teamId}`
        );

        if (requestId !== assigneeLoadId) return;

        members.forEach(m => {

            taskAssigneeSelect.append(
                new Option(
                    `${m.fullName} — ${m.memberRole}`,
                    String(m.userId)
                )
            );
        });

        taskAssigneeSelect.disabled = false;

        if (selectedId != null) {

            if (members.some(
                m => String(m.userId) === String(selectedId)
            )) {

                taskAssigneeSelect.value =
                    String(selectedId);

            } else {

                taskError.textContent =
                    "Попередній виконавець більше не належить до команди проєкту. Оберіть іншого.";
            }
        }

    } catch (error) {

        if (requestId === assigneeLoadId) {

            assigneesFailed = true;

            taskError.textContent =
                "Не вдалося завантажити виконавців: " +
                error.message;
        }

    } finally {

        if (requestId === assigneeLoadId) {

            assigneesLoading = false;

            updateTaskSaveButton();
        }
    }
}

// Відкриття форми завдання
async function openTaskDialog(task = null) {

    if (!["ADMIN", "PROJECT_MANAGER"].includes(
        window.projectHubUser?.role
    )) return;

    if (taskDialog.open ||
        taskDialogLoading ||
        taskSaving) return;

    taskDialogLoading = true;

    try {

        taskProjects =
            await teamRequest("/api/projects");

        if (currentPage !== "tasks") return;

        if (!taskProjects.length) {

            return showMessage(
                "Спочатку створіть проєкт.",
                "error"
            );
        }

        if (task && !taskProjects.some(
            p => p.id === task.projectId
        )) {

            return showMessage(
                "Проєкт завдання більше не існує.",
                "error"
            );
        }

        editingTask = task;

        taskForm.reset();

        taskError.textContent = "";

        document.getElementById(
            "task-dialog-title"
        ).textContent = task

            ? "Редагування завдання"

            : "Нове завдання";

        taskSaveButton.textContent = task

            ? "Зберегти зміни"

            : "Створити завдання";

        taskProjectSelect.replaceChildren();

        taskProjects.forEach(p => {

            taskProjectSelect.append(
                new Option(p.name, String(p.id))
            );
        });

        taskProjectSelect.disabled = task !== null;

        if (task) {

            setValue("task-project", task.projectId);

            setValue("task-title", task.title);

            setValue("task-description", task.description);

            setValue("task-priority", task.priority);

            setValue("task-status", task.status);

            setValue("task-due-date", task.dueDate);

        } else {

            setValue("task-priority", "MEDIUM");

            setValue("task-status", "TODO");

            const selected =
                getValue("task-project-filter");

            if (taskProjects.some(
                p => String(p.id) === selected
            )) {

                taskProjectSelect.value = selected;
            }
        }

        taskDialog.showModal();

        await loadTaskAssignees(
            task?.assigneeId ?? null
        );

    } catch (error) {

        showMessage(error.message, "error");

    } finally {

        taskDialogLoading = false;
    }
}

// Збереження завдання
taskForm.addEventListener("submit", async event => {

    event.preventDefault();

    if (!["ADMIN", "PROJECT_MANAGER"].includes(
        window.projectHubUser?.role
    )) return;

    if (taskSaving ||
        assigneesLoading ||
        assigneesFailed) return;

    taskError.textContent = "";

    const data = {

        projectId:
            Number(getValue("task-project")),

        title:
            getValue("task-title").trim(),

        description:
            getValue("task-description"),

        priority:
            getValue("task-priority"),

        status:
            getValue("task-status"),

        assigneeId:
            getValue("task-assignee")

                ? Number(getValue("task-assignee"))

                : null,

        dueDate:
            getValue("task-due-date") || null
    };

    if (!data.title) {

        taskError.textContent =
            "Вкажіть назву завдання.";

        return;
    }

    const isEditing = editingTask !== null;

    const url = isEditing

        ? `/api/tasks/${editingTask.id}`

        : "/api/tasks";

    taskSaving = true;

    updateTaskSaveButton();

    taskForm.querySelectorAll("[data-task-close]")
        .forEach(b => b.disabled = true);

    try {

        await teamRequest(

            url,

            isEditing ? "PUT" : "POST",

            data
        );

        taskDialog.close();

        showMessage(

            isEditing

                ? "Зміни успішно збережено."

                : "Завдання успішно створено."
        );

        await loadTasks();

    } catch (error) {

        taskError.textContent = error.message;

    } finally {

        taskSaving = false;

        updateTaskSaveButton();

        taskForm.querySelectorAll("[data-task-close]")
            .forEach(b => b.disabled = false);
    }
});

// Видалення завдання
async function deleteTask(task, button) {

    if (!["ADMIN", "PROJECT_MANAGER"].includes(
        window.projectHubUser?.role
    )) return;

    if (!window.confirm(

        `Видалити завдання «${task.title}»?`

    )) return;

    await deleteManagementResource(

        `/api/tasks/${task.id}`,

        button,

        "Завдання успішно видалено.",

        loadTasks,

        "tasks"
    );
}

// Обробники подій завдань
document.getElementById("new-task")
    .addEventListener("click", () => openTaskDialog());

document.getElementById("task-project-filter")
    .addEventListener("change", () => {

        saveProjectHubFilter(

            "projecthub.tasks.project",

            getValue("task-project-filter")
        );

        renderTasks();
    });

document.getElementById("task-status-filter")
    .addEventListener("change", () => {

        saveProjectHubFilter(

            "projecthub.tasks.status",

            getValue("task-status-filter")
        );

        renderTasks();
    });

taskProjectSelect.addEventListener("change", () => {

    taskError.textContent = "";

    loadTaskAssignees();
});

taskForm.querySelectorAll("[data-task-close]")
    .forEach(b => {

        b.addEventListener("click", () => {

            if (!taskSaving) taskDialog.close();
        });
    });

taskDialog.addEventListener("cancel", event => {

    if (taskSaving) event.preventDefault();
});

taskDialog.addEventListener("close", () => {

    editingTask = null;

    taskError.textContent = "";

    assigneeLoadId++;

    assigneesLoading = false;

    assigneesFailed = false;

    updateTaskSaveButton();
});


// Вкладення власних завдань розробника
function createDeveloperAttachments(task) {

    const panel = teamElement("details");

    panel.style.marginTop = "16px";

    panel.append(
        teamElement(
            "summary",
            "",
            "Вкладення завдання"
        )
    );

    const list = teamElement(
        "div", "project-list"
    );

    const message = teamElement(
        "p", "project-description"
    );

    message.setAttribute("role", "status");

    const input = teamElement("input");

    input.type = "file";

    input.setAttribute(
        "aria-label", "Файл завдання"
    );

    const upload = teamElement(
        "button",
        "primary-button",
        "Прикріпити файл"
    );

    upload.type = "button";

    panel.append(
        list,
        input,
        upload,
        message
    );

    let busy = false;

    // Запит до сервера
    async function request(url, options = {}) {

        const response = await fetch(url, {

            credentials: "same-origin",

            cache: "no-store",

            ...options
        });

        const data = await response.json();

        if (!response.ok) {

            throw new Error(
                data.error ||
                "Помилка HTTP " + response.status
            );
        }

        return data;
    }

    // Отримання вкладень завдання
    async function refresh() {

        const files = await request(
            "/api/attachments"
        );

        const ownFiles = files.filter(
            file =>
                Number(file.parentId) === Number(task.id)
        );

        list.replaceChildren();

        if (!ownFiles.length) {

            list.append(

                teamElement(
                    "p",
                    "empty-state",
                    "Вкладень поки немає"
                )
            );
        }

        ownFiles.forEach(file => {

            const row = teamElement(
                "div", "project-meta"
            );

            const link = teamElement(
                "a",
                "secondary-button",
                "Скачати"
            );

            link.href =
                `/api/attachments/${file.id}/download`;

            link.download = file.fileName;

            row.append(

                teamElement(
                    "span",
                    "",
                    `${file.fileName} (${file.fileSize} Б)`
                ),

                link
            );

            list.append(row);
        });
    }

    // Відкриття списку вкладень
    panel.addEventListener("toggle", async () => {

        if (!panel.open || busy) return;

        try {

            await refresh();

        } catch (error) {

            list.replaceChildren();

            message.textContent = error.message;
        }
    });

    // Прикріплення нового файлу
    upload.addEventListener("click", async () => {

        if (busy) return;

        const file = input.files[0];

        if (!file ||
            file.size === 0 ||
            file.size > 10 * 1024 * 1024) {

            message.textContent =
                "Оберіть непорожній файл до 10 МБ.";

            return;
        }

        busy = true;

        upload.disabled = true;

        input.disabled = true;

        message.textContent = "Завантаження...";

        try {

            const query = new URLSearchParams({

                parentId: String(task.id),

                fileName: file.name
            });

            await request(
                "/api/attachments?" + query,
                {

                    method: "POST",

                    headers: {

                        "Content-Type":
                            "application/octet-stream"
                    },

                    body: file
                }
            );

            input.value = "";

            message.textContent =
                "Файл успішно прикріплено.";

            try {

                await refresh();

            } catch (error) {

                message.textContent +=
                    " Не вдалося оновити список: "
                    + error.message;
            }

        } catch (error) {

            message.textContent = error.message;

        } finally {

            busy = false;

            upload.disabled = false;

            input.disabled = false;
        }
    });

    return panel;
}
