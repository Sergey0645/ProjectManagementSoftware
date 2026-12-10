// Забезпечує управління версіями програмного забезпечення та прив'язування до них завдань через вебінтерфейс.
// Управління версіями програмного забезпечення
const verEl = id => document.getElementById(id);

let versionRows = [];
let versionProjects = [];
let versionTasks = [];

let editingVersion = null;
let versionBusy = false;
let versionLoadId = 0;

const versionStatusNames = {
    PLANNED: "Запланована",
    RELEASED: "Випущена"
};

const versionStatusClasses = {
    PLANNED: "planned",
    RELEASED: "completed"
};

// Створення інтерфейсу версій
function setupVersions() {

    const nav = [
        ...document.querySelectorAll(".navigation .nav-item")
    ].find(button =>
        button.textContent.trim() === "Версії"
    );

    nav.disabled = false;
    nav.dataset.page = "versions";

    pages.versions = {
        title: "Версії",
        subtitle: "Управління версіями програмного забезпечення",
        button: null
    };

    verEl("planning-page").insertAdjacentHTML(
        "afterend", `

        <section id="versions-page" hidden>

            <div class="panel">

                <div class="project-title">

                    <h2>Усі версії</h2>

                    <button type="button"
                            id="new-version"
                            class="primary-button">
                        + Нова версія
                    </button>

                </div>

                <label for="version-filter">
                    Проєкт
                </label>

                <select id="version-filter"></select>

                <div id="version-list"
                     class="project-list">
                </div>

            </div>

        </section>
    `);

    document.body.insertAdjacentHTML("beforeend", `

        <dialog id="version-dialog">

            <form id="version-form">

                <div class="dialog-header">

                    <h2 id="version-heading">
                        Нова версія
                    </h2>

                    <button type="button"
                            class="close-button"
                            data-version-close>
                        ×
                    </button>

                </div>

                <label for="version-project">
                    Проєкт
                </label>

                <select id="version-project"
                        required>
                </select>

                <label for="version-number">
                    Номер версії
                </label>

                <input id="version-number"
                       maxlength="50"
                       placeholder="Наприклад: 1.0.0"
                       required>

                <label for="version-description">
                    Опис версії
                </label>

                <textarea id="version-description"
                          rows="4"
                          maxlength="2000">
                </textarea>

                <label for="version-date">
                    Дата випуску
                </label>

                <input type="date"
                       id="version-date">

                <label for="version-status">
                    Статус
                </label>

                <select id="version-status">

                    <option value="PLANNED">
                        Запланована
                    </option>

                    <option value="RELEASED">
                        Випущена
                    </option>

                </select>

                <p id="version-error"
                   class="error-message"
                   role="alert">
                </p>

                <div class="dialog-actions">

                    <button type="button"
                            class="secondary-button"
                            data-version-close>
                        Скасувати
                    </button>

                    <button type="submit"
                            id="version-save"
                            class="primary-button">
                        Зберегти
                    </button>

                </div>

            </form>

        </dialog>
    `);

    document.addEventListener("DOMContentLoaded", () => {

        nav.addEventListener("click", loadVersions);

    });

    verEl("new-version")
        .addEventListener("click", () => openVersion());

    verEl("version-filter")
        .addEventListener("change", () => {

            saveProjectHubFilter(
                "projecthub.versions.project",
                verEl("version-filter").value
            );

            showMessage("");
            renderVersions();

        });

    verEl("version-form")
        .addEventListener("submit", saveVersion);

    verEl("version-dialog")
        .querySelectorAll("[data-version-close]")
        .forEach(button => {

            button.addEventListener("click", () => {

                if (!versionBusy) {

                    verEl("version-dialog").close();
                }
            });
        });

    verEl("version-dialog")
        .addEventListener("cancel", event => {

            if (versionBusy) {

                event.preventDefault();
            }
        });
}

// Завантаження версій, проєктів та завдань
async function loadVersions() {

    const loadId = ++versionLoadId;

    const list = verEl("version-list");

    verEl("new-version").disabled = true;

    list.replaceChildren(
        teamElement(
            "p",
            "empty-state",
            "Завантаження версій..."
        )
    );

    try {

        const [rows, loadedProjects, loadedTasks] =
            await Promise.all([

                teamRequest("/api/versions"),

                teamRequest("/api/projects"),

                teamRequest("/api/versions/tasks")
            ]);

        if (loadId !== versionLoadId ||
            currentPage !== "versions") {

            return;
        }

        versionRows = rows;
        versionProjects = loadedProjects;
        versionTasks = loadedTasks;

        updateVersionFilter();

        renderVersions();

        verEl("new-version").disabled =
            !versionProjects.length || versionBusy;

    } catch (error) {

        if (loadId === versionLoadId &&
            currentPage === "versions") {

            list.replaceChildren(
                teamElement(
                    "p",
                    "error-message",
                    error.message
                )
            );
        }
    }
}

// Фільтрація версій за проєктами
function updateVersionFilter() {

    const filter = verEl("version-filter");

    const previous = readProjectHubFilter(
        "projecthub.versions.project",
        filter.value
    );

    filter.replaceChildren(
        new Option("Усі проєкти", "")
    );

    versionProjects.forEach(project => {

        filter.append(
            new Option(
                project.name,
                String(project.id)
            )
        );
    });

    if (versionProjects.some(
        project => String(project.id) === previous
    )) {

        filter.value = previous;
    }

    saveProjectHubFilter(
        "projecthub.versions.project",
        filter.value
    );
}

// Відображення списку версій
function renderVersions() {

    const list = verEl("version-list");

    const projectId = verEl("version-filter").value;

    const visible = versionRows.filter(version =>

        !projectId ||
        String(version.projectId) === projectId
    );

    list.replaceChildren();

    if (!visible.length) {

        list.append(
            teamElement(
                "p",
                "empty-state",
                "Версій поки немає"
            )
        );

        return;
    }

    visible.forEach(version => {

        list.append(createVersionCard(version));

    });
}

// Формування картки версії
function createVersionCard(version) {

    const card = teamElement(
        "article",
        "project-card"
    );

    const heading = teamElement(
        "div",
        "project-title"
    );

    heading.append(

        teamElement(
            "h3",
            "",
            "Версія " + version.versionNumber
        ),

        teamElement(
            "span",
            "status " +
            (versionStatusClasses[version.status] || ""),
            versionStatusNames[version.status] ||
            version.status
        )
    );

    const description = teamElement(

        "p",
        "project-description",
        version.description || "Опис відсутній"
    );

    const meta = teamElement(
        "div",
        "project-meta"
    );

    meta.append(

        teamElement(
            "span",
            "",
            "Проєкт: " +
            (version.projectName || version.projectId)
        ),

        teamElement(
            "span",
            "",
            "Дата випуску: " +
            (version.releaseDate || "Не визначено")
        )
    );

    const actions = teamElement(
        "div",
        "project-actions"
    );

    actions.append(

        teamButton(
            "Редагувати",
            "edit-button",
            () => openVersion(version)
        ),

        teamButton(
            "Видалити",
            "delete-button",
            () => deleteVersion(version)
        )
    );

    card.append(
        heading,
        description,
        meta,
        actions
    );

    appendVersionTasks(card, version);

    return card;
}

// Пов'язані завдання
function appendVersionTasks(card, version) {

    const linked = versionTasks.filter(task =>

        Number(task.versionId) === Number(version.id)
    );

    const available = versionTasks.filter(task =>

        Number(task.projectId) === Number(version.projectId)
        && task.versionId == null
    );

    const heading = teamElement(
        "h3",
        "",
        "Пов’язані завдання: " + linked.length
    );

    heading.style.marginTop = "24px";

    card.append(heading);

    if (linked.length) {

        linked.forEach(task => {

            const row = teamElement(
                "div",
                "project-actions"
            );

            row.append(

                teamElement(
                    "span",
                    "",
                    task.title
                ),

                teamButton(
                    "Відв’язати",
                    "delete-button",
                    () => versionAction(

                        `/api/versions/${version.id}/tasks/${task.id}`,

                        "DELETE",

                        "Зв’язок вилучено."
                    )
                )
            );

            card.append(row);

        });
    }

    if (available.length) {

        const select = teamElement("select");

        available.forEach(task => {

            select.append(
                new Option(
                    task.title,
                    String(task.id)
                )
            );
        });

        const button = teamButton(

            "Прив’язати завдання",

            "secondary-button",

            () => versionAction(

                `/api/versions/${version.id}/tasks/${select.value}`,

                "PUT",

                "Завдання прив’язано."
            )
        );

        card.append(select, button);
    }
}

// Відкриття форми створення або редагування
function openVersion(version = null) {

    if (versionBusy) return;

    if (!versionProjects.length) {

        showMessage(
            "Спочатку створіть проєкт.",
            "error"
        );

        return;
    }

    editingVersion = version;

    const form = verEl("version-form");

    form.reset();

    verEl("version-error").textContent = "";

    verEl("version-heading").textContent =
        version
            ? "Редагування версії"
            : "Нова версія";

    const select = verEl("version-project");

    select.replaceChildren();

    versionProjects.forEach(project => {

        select.append(
            new Option(
                project.name,
                String(project.id)
            )
        );
    });

    const projectId = version
        ? String(version.projectId)
        : verEl("version-filter").value;

    if (projectId) {

        select.value = projectId;
    }

    select.disabled = Boolean(version);

    verEl("version-number").value =
        version?.versionNumber || "";

    verEl("version-description").value =
        version?.description || "";

    verEl("version-date").value =
        version?.releaseDate || "";

    verEl("version-status").value =
        version?.status || "PLANNED";

    verEl("version-dialog").showModal();
}

// Блокування повторного виконання операцій
function setVersionBusy(busy) {

    versionBusy = busy;

    verEl("version-save").disabled = busy;

    verEl("new-version").disabled =
        busy || !versionProjects.length;

    verEl("version-dialog")
        .querySelectorAll("[data-version-close]")
        .forEach(button => {

            button.disabled = busy;
        });
}

// Збереження версії
async function saveVersion(event) {

    event.preventDefault();

    if (versionBusy) return;

    const data = {

        projectId: Number(
            verEl("version-project").value
        ),

        versionNumber:
            verEl("version-number").value.trim(),

        description:
            verEl("version-description").value.trim(),

        releaseDate:
            verEl("version-date").value || null,

        status:
        verEl("version-status").value
    };

    const errorEl = verEl("version-error");

    errorEl.textContent = "";

    if (!data.projectId || !data.versionNumber) {

        errorEl.textContent =
            "Оберіть проєкт та вкажіть номер версії.";

        return;
    }

    const version = editingVersion;

    setVersionBusy(true);

    try {

        await teamRequest(

            version
                ? `/api/versions/${version.id}`
                : "/api/versions",

            version ? "PUT" : "POST",

            data
        );

        verEl("version-dialog").close();

        if (currentPage === "versions") {

            showMessage(

                version
                    ? "Зміни успішно збережено."
                    : "Версію успішно створено."
            );

            await loadVersions();
        }

    } catch (error) {

        errorEl.textContent = error.message;

    } finally {

        setVersionBusy(false);
    }
}

// Видалення версії
function deleteVersion(version) {

    if (versionBusy) return;

    const confirmed = confirm(

        `Видалити версію «${version.versionNumber}»?`
    );

    if (!confirmed) return;

    versionAction(

        `/api/versions/${version.id}`,

        "DELETE",

        "Версію видалено."
    );
}

// Виконання операцій із версіями
async function versionAction(
    url,
    method,
    message
) {

    if (versionBusy) return;

    setVersionBusy(true);

    try {

        await teamRequest(url, method);

        if (currentPage === "versions") {

            showMessage(message);

            await loadVersions();
        }

    } catch (error) {

        if (currentPage === "versions") {

            showMessage(
                error.message,
                "error"
            );
        }

    } finally {

        setVersionBusy(false);
    }
}

// Підключення розділу версій
setupVersions();
