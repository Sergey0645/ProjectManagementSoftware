// Основна логіка клієнтської частини: навігація, повідомлення, головна сторінка та управління вимогами.
const pageMessage = document.getElementById("page-message");

let currentPage = "dashboard";

const pages = {
    dashboard: {
        title: "Головна",
        subtitle: "Система управління проєктами",
        button: "new-project"
    },
    projects: {
        title: "Проєкти",
        subtitle: "Управління проєктами",
        button: "new-project"
    },
    teams: {
        title: "Команди",
        subtitle: "Управління командами та їх учасниками",
        button: "new-team"
    },
    tasks: {
        title: "Завдання",
        subtitle: "Управління завданнями проєктів",
        button: "new-task"
    },
    requirements: {
        title: "Вимоги",
        subtitle: "Управління вимогами проєктів",
        button: "new-requirement"
    }
};

// Збереження фільтрів у поточній вкладці браузера
function readProjectHubFilter(key, fallback = "") {
    try {
        return sessionStorage.getItem(key) ?? fallback;
    } catch (error) {
        return fallback;
    }
}

function saveProjectHubFilter(key, value) {
    try {
        sessionStorage.setItem(key, value);
    } catch (error) {
        // Фільтрація працює і без сховища браузера.
    }
}

// Навігація
function showPage(page) {

    if (!Object.hasOwn(pages, page) ||
        !window.projectHubCanOpenPage(page)) {

        return;
    }

    const previousPage = currentPage;

    if (page !== currentPage) {

        showMessage("");
    }

    currentPage = page;

    try {

        sessionStorage.setItem(
            "projecthub.activePage",
            page
        );

    } catch (error) {
        // Навігація працює і без сховища.
    }

    Object.keys(pages).forEach(key => {

        document.getElementById(
            `${key}-page`
        ).hidden = key !== page;
    });

    document.getElementById("page-title").textContent =
        pages[page].title;

    document.getElementById("page-subtitle").textContent =
        pages[page].subtitle;

    [
        "new-project",
        "new-team",
        "new-task",
        "new-requirement"
    ].forEach(id => {

        const role = window.projectHubUser?.role;

        const allowed = role === "ADMIN" ||
            (role === "PROJECT_MANAGER" &&
                ["new-task", "new-requirement"].includes(id));

        document.getElementById(id).hidden =
            pages[page].button !== id || !allowed;
    });

    document.querySelectorAll("[data-page]")
        .forEach(button => {

            button.classList.toggle(
                "active",
                button.dataset.page === page
            );
        });

    if (page === "teams") {

        loadTeams();

    } else if (page === "tasks") {

        loadTasks();

    } else if (page === "requirements") {

        loadRequirements();

    } else if (previousPage !== page) {

        loadProjects();
    }
}

// Повідомлення
function showMessage(message, type = "success") {
    pageMessage.textContent = message;
    pageMessage.className = type;
}

// HTTP-запити
async function teamRequest(url, method = "GET", data) {

    const options = {
        method,
        cache: "no-store"
    };

    if (data !== undefined) {
        options.headers = {
            "Content-Type": "application/json"
        };

        options.body = JSON.stringify(data);
    }

    const response = await fetch(url, options);
    const result = await response.json();

    if (!response.ok) {
        throw new Error(
            result.error || `Помилка HTTP ${response.status}`
        );
    }

    return result;
}

// Статистика проєктів
function updateDashboard() {

    document.getElementById("total-count").textContent =
        projects.length;

    document.getElementById("active-count").textContent =
        projects.filter(p => p.status === "ACTIVE").length;

    document.getElementById("planned-count").textContent =
        projects.filter(p => p.status === "PLANNED").length;

    document.getElementById("completed-count").textContent =
        projects.filter(p => p.status === "COMPLETED").length;
}

// Управління вимогами
let requirementRows = [];
let requirementProjects = [];
let requirementTasks = [];

let requirementEditing = null;
let requirementLoadId = 0;
let requirementSaving = false;

const reqEl = id => document.getElementById(id);

// Створення інтерфейсу вимог
function setupRequirements() {

    const nav = [
        ...document.querySelectorAll(".navigation .nav-item")
    ].find(button =>
        button.textContent.trim() === "Вимоги"
    );

    nav.disabled = false;
    nav.dataset.page = "requirements";

    reqEl("new-task").insertAdjacentHTML("afterend", `
        <button id="new-requirement"
                class="primary-button"
                hidden>
            + Нова вимога
        </button>
    `);

    reqEl("tasks-page").insertAdjacentHTML("afterend", `
        <section id="requirements-page" hidden>

            <div class="panel">

                <h2>Усі вимоги</h2>

                <label for="req-filter">
                    Проєкт
                </label>

                <select id="req-filter"></select>

                <div id="requirement-list"
                     class="project-list">
                </div>

            </div>

        </section>
    `);

    document.body.insertAdjacentHTML("beforeend", `
        <dialog id="requirement-dialog">

            <form id="requirement-form">

                <div class="dialog-header">

                    <h2 id="requirement-heading">
                        Нова вимога
                    </h2>

                    <button class="close-button"
                            type="button"
                            data-req-close>
                        ×
                    </button>

                </div>

                <label for="req-project">
                    Проєкт
                </label>

                <select id="req-project" required></select>

                <label for="req-title">
                    Назва вимоги
                </label>

                <input id="req-title"
                       maxlength="150"
                       required>

                <label for="req-description">
                    Опис вимоги
                </label>

                <textarea id="req-description"
                          maxlength="2000"
                          rows="4">
                </textarea>

                <div class="form-row">

                    <div>

                        <label for="req-priority">
                            Пріоритет
                        </label>

                        <select id="req-priority">

                            <option value="LOW">
                                Низький
                            </option>

                            <option value="MEDIUM">
                                Середній
                            </option>

                            <option value="HIGH">
                                Високий
                            </option>

                        </select>

                    </div>

                    <div>

                        <label for="req-status">
                            Статус
                        </label>

                        <select id="req-status">

                            <option value="TODO">
                                До виконання
                            </option>

                            <option value="IN_PROGRESS">
                                У процесі
                            </option>

                            <option value="DONE">
                                Виконано
                            </option>

                        </select>

                    </div>

                </div>

                <p id="req-error"
                   class="error-message">
                </p>

                <div class="dialog-actions">

                    <button type="button"
                            class="secondary-button"
                            data-req-close>
                        Скасувати
                    </button>

                    <button id="req-save"
                            class="primary-button"
                            type="submit">
                        Зберегти
                    </button>

                </div>

            </form>

        </dialog>
    `);

    reqEl("new-requirement")
        .addEventListener("click", () => {
            openRequirement();
        });

    reqEl("req-filter")
        .addEventListener("change", () => {

            saveProjectHubFilter(
                "projecthub.requirements.project",
                reqEl("req-filter").value
            );

            renderRequirements();
        });

    reqEl("requirement-form")
        .addEventListener("submit", saveRequirement);

    document.querySelectorAll("[data-req-close]")
        .forEach(button => {

            button.addEventListener("click", () => {

                if (!requirementSaving) {
                    reqEl("requirement-dialog").close();
                }

            });
        });

    reqEl("requirement-dialog")
        .addEventListener("cancel", event => {

            if (requirementSaving) {
                event.preventDefault();
            }

        });
}

// Завантаження вимог
async function loadRequirements() {

    const id = ++requirementLoadId;

    const list = reqEl("requirement-list");

    reqEl("new-requirement").disabled = true;

    list.textContent = "Завантаження...";

    try {

        const [rows, ps, ts] = await Promise.all([

            teamRequest("/api/requirements"),
            teamRequest("/api/projects"),
            teamRequest("/api/tasks")

        ]);

        if (id !== requirementLoadId) {
            return;
        }

        requirementRows = rows;
        requirementProjects = ps;
        requirementTasks = ts;

        const filter = reqEl("req-filter");

        const previous = readProjectHubFilter(
            "projecthub.requirements.project",
            filter.value
        );

        filter.replaceChildren(

            new Option("Усі проєкти", ""),

            ...ps.map(p =>
                new Option(p.name, p.id)
            )
        );

        if (ps.some(p => String(p.id) === previous)) {
            filter.value = previous;
        }

        saveProjectHubFilter(
            "projecthub.requirements.project",
            filter.value
        );

        reqEl("new-requirement").disabled = false;

        renderRequirements();

    } catch (error) {

        if (id === requirementLoadId) {
            list.textContent = error.message;
        }
    }
}

// Відображення вимог
function renderRequirements() {

    const list = reqEl("requirement-list");

    const projectId = reqEl("req-filter").value;

    const linked = new Set(
        requirementRows.flatMap(r => r.taskIds)
    );

    const visible = requirementRows.filter(r =>
        !projectId ||
        String(r.projectId) === projectId
    );

    list.replaceChildren();

    if (!visible.length) {

        list.append(
            teamElement(
                "p",
                "empty-state",
                "Вимог поки немає"
            )
        );
    }

    for (const r of visible) {

        const card = teamElement(
            "article", "project-card"
        );

        const heading = teamElement(
            "div", "project-title"
        );

        heading.append(

            teamElement("h3", "", r.title),

            teamElement(
                "span",
                "status " +
                (taskStatusClasses[r.status] || ""),
                taskStatusNames[r.status] || r.status
            )
        );

        const meta = teamElement(
            "div", "project-meta"
        );

        meta.append(

            teamElement(
                "span", "",
                "Проєкт: " + r.projectName
            ),

            teamElement(
                "span", "",
                "Пріоритет: " + priorityNames[r.priority]
            )
        );

        const actions = teamElement(
            "div", "project-actions"
        );

        actions.append(

            teamButton(
                "Редагувати",
                "edit-button",
                () => openRequirement(r)
            ),

            teamButton(
                "Видалити",
                "delete-button",
                button => {

                    if (confirm(
                        `Видалити вимогу «${r.title}»?`
                    )) {

                        requirementAction(
                            `/api/requirements/${r.id}`,
                            "DELETE",
                            button,
                            "Вимогу видалено."
                        );
                    }
                }
            )
        );

        card.append(

            heading,

            teamElement(
                "p",
                "project-description",
                r.description || "Опис відсутній"
            ),

            meta,

            actions
        );

        card.append(

            teamElement(
                "h3", "",
                "Пов’язані завдання: " + r.taskIds.length
            )
        );

        for (const taskId of r.taskIds) {

            const task = requirementTasks.find(
                t => t.id === taskId
            );

            const row = teamElement(
                "div", "project-actions"
            );

            row.append(

                teamElement(
                    "span", "",
                    task?.title || `Завдання #${taskId}`
                ),

                teamButton(
                    "Відв’язати",
                    "delete-button",
                    button => {

                        requirementAction(
                            `/api/requirements/${r.id}/tasks/${taskId}`,
                            "DELETE",
                            button,
                            "Зв’язок вилучено."
                        );
                    }
                )
            );

            card.append(row);
        }

        const available = requirementTasks.filter(t =>
            t.projectId === r.projectId &&
            !linked.has(t.id)
        );

        if (available.length) {

            const select = teamElement("select");

            select.append(

                ...available.map(t =>
                    new Option(t.title, t.id)
                )
            );

            const button = teamButton(

                "Прив’язати завдання",

                "secondary-button",

                btn => {

                    requirementAction(
                        `/api/requirements/${r.id}/tasks/${select.value}`,
                        "PUT",
                        btn,
                        "Завдання прив’язано."
                    );
                }
            );

            card.append(select, button);
        }

        list.append(card);
    }
}

// Відкриття форми вимоги
function openRequirement(r = null) {

    if (requirementSaving ||
        reqEl("requirement-dialog").open) {
        return;
    }

    if (!requirementProjects.length) {

        showMessage(
            "Спочатку створіть проєкт.",
            "error"
        );

        return;
    }

    requirementEditing = r;

    reqEl("requirement-form").reset();

    reqEl("req-error").textContent = "";

    reqEl("requirement-heading").textContent = r
        ? "Редагування вимоги"
        : "Нова вимога";

    const select = reqEl("req-project");

    select.replaceChildren(

        ...requirementProjects.map(p =>
            new Option(p.name, p.id)
        )
    );

    select.disabled = !!r;

    const projectId =
        r?.projectId || reqEl("req-filter").value;

    if (projectId) {
        select.value = projectId;
    }

    reqEl("req-title").value =
        r?.title || "";

    reqEl("req-description").value =
        r?.description || "";

    reqEl("req-priority").value =
        r?.priority || "MEDIUM";

    reqEl("req-status").value =
        r?.status || "TODO";

    reqEl("requirement-dialog").showModal();
}

// Збереження вимоги
async function saveRequirement(event) {

    event.preventDefault();

    if (requirementSaving) {
        return;
    }

    const r = requirementEditing;

    const data = {

        projectId:
            Number(reqEl("req-project").value),

        title:
            reqEl("req-title").value.trim(),

        description:
        reqEl("req-description").value,

        priority:
        reqEl("req-priority").value,

        status:
        reqEl("req-status").value
    };

    requirementSaving = true;

    reqEl("req-save").disabled = true;

    reqEl("req-error").textContent = "";

    try {

        await teamRequest(

            r
                ? `/api/requirements/${r.id}`
                : "/api/requirements",

            r ? "PUT" : "POST",

            data
        );

        reqEl("requirement-dialog").close();

        showMessage(
            r
                ? "Зміни успішно збережено."
                : "Вимогу успішно створено."
        );

        await loadRequirements();

    } catch (error) {

        reqEl("req-error").textContent =
            error.message;

    } finally {

        requirementSaving = false;

        reqEl("req-save").disabled = false;
    }
}

// Видалення та управління зв'язками
async function requirementAction(
    url,
    method,
    button,
    message
) {

    button.disabled = true;

    try {

        await teamRequest(url, method);

        if (currentPage === "requirements") {

            showMessage(message);

            await loadRequirements();
        }

    } catch (error) {

        if (currentPage === "requirements") {

            showMessage(error.message, "error");
        }

    } finally {

        button.disabled = false;
    }
}

// Початкове завантаження
document.addEventListener("DOMContentLoaded", () => {

    setupRequirements();

    document.querySelectorAll("[data-page]")
        .forEach(button => {

            button.addEventListener("click", () => {

                showPage(button.dataset.page);
            });
        });

    window.addEventListener("load", async () => {

        // Очікування перевірки серверної сесії
        await window.projectHubAuthReady;

        document.querySelectorAll(".navigation [data-page]")
            .forEach(button => {

                button.hidden =
                    !window.projectHubCanOpenPage(
                        button.dataset.page
                    );
            });

        if (window.projectHubUser?.role === "DEVELOPER") {

            pages.tasks.title = "Мої завдання";

            pages.tasks.subtitle =
                "Завдання, призначені вам для виконання";

            document.querySelector(
                "#tasks-page h2"
            ).textContent = "Призначені мені завдання";

            showPage("tasks");

            return;
        }

        if (!window.projectHubCanOpenPage("dashboard")) {

            return;
        }

        let savedPage = "dashboard";

        try {

            savedPage = sessionStorage.getItem(
                "projecthub.activePage"
            ) || "dashboard";

        } catch (error) {
            // Використовуємо головну сторінку.
        }

        const button = [
            ...document.querySelectorAll("[data-page]")
        ].find(item =>

            !item.disabled &&
            !item.hidden &&

            window.projectHubCanOpenPage(
                item.dataset.page
            ) &&

            item.dataset.page === savedPage &&
            Object.hasOwn(pages, savedPage)
        );

        if (button) {

            button.click();

        } else {

            showPage("dashboard");
        }

        if (currentPage === "dashboard") {

            await loadProjects();
        }

    }, { once: true });

});
