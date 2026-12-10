// Відображає плани Agile, Kanban та RUP і забезпечує взаємодію користувача зі спринтами, ітераціями та завданнями.
// Планування проєктів: Agile, Kanban, RUP
const planEl = id => document.getElementById(id);

const phaseNames = {
    INCEPTION: "Початок",
    ELABORATION: "Уточнення",
    CONSTRUCTION: "Побудова",
    TRANSITION: "Впровадження"
};

let currentPlan = null;
let planLoadId = 0;
let planBusy = false;
let editingIteration = null;

// Створення інтерфейсу планування
function setupPlanning() {

    const nav = [
        ...document.querySelectorAll(".navigation .nav-item")
    ].find(b =>
        b.textContent.trim() === "Планування"
    );

    nav.disabled = false;
    nav.dataset.page = "planning";

    pages.planning = {
        title: "Планування",
        subtitle: "Планування робіт за методологією проєкту",
        button: null
    };

    planEl("teams-page").insertAdjacentHTML(
        "afterend", `

        <section id="planning-page" hidden>

            <div class="panel">

                <label for="plan-project">
                    Проєкт
                </label>

                <select id="plan-project"></select>

                <div class="project-title">

                    <h2 id="plan-heading">
                        План проєкту
                    </h2>

                    <button type="button"
                            id="new-iteration"
                            class="primary-button"
                            hidden>
                        + Нова ітерація
                    </button>

                </div>

                <p id="plan-summary"
                   class="project-description">
                </p>

                <div id="plan-content"
                     class="project-list">
                </div>

            </div>

        </section>
    `);

    document.body.insertAdjacentHTML("beforeend", `

        <dialog id="iteration-dialog"
                aria-labelledby="iteration-heading">

            <form id="iteration-form">

                <div class="dialog-header">

                    <h2 id="iteration-heading">
                        Нова ітерація
                    </h2>

                    <button type="button"
                            class="close-button"
                            data-iteration-close
                            aria-label="Закрити">
                        ×
                    </button>

                </div>

                <label for="iteration-name">
                    Назва
                </label>

                <input id="iteration-name"
                       maxlength="150"
                       required>

                <label for="iteration-description">
                    Опис
                </label>

                <textarea id="iteration-description"
                          rows="3"
                          maxlength="2000"></textarea>

                <div id="iteration-phase-row" hidden>

                    <label for="iteration-phase">
                        Фаза RUP
                    </label>

                    <select id="iteration-phase">

                        <option value="INCEPTION">
                            Початок
                        </option>

                        <option value="ELABORATION">
                            Уточнення
                        </option>

                        <option value="CONSTRUCTION">
                            Побудова
                        </option>

                        <option value="TRANSITION">
                            Впровадження
                        </option>

                    </select>

                </div>

                <div class="form-row">

                    <div>

                        <label for="iteration-start">
                            Дата початку
                        </label>

                        <input id="iteration-start"
                               type="date">

                    </div>

                    <div>

                        <label for="iteration-end">
                            Дата завершення
                        </label>

                        <input id="iteration-end"
                               type="date">

                    </div>

                </div>

                <label for="iteration-status">
                    Статус
                </label>

                <select id="iteration-status">

                    <option value="PLANNED">
                        Запланована
                    </option>

                    <option value="ACTIVE">
                        Активна
                    </option>

                    <option value="COMPLETED">
                        Завершена
                    </option>

                </select>

                <p id="iteration-error"
                   class="error-message"
                   role="alert">
                </p>

                <div class="dialog-actions">

                    <button type="button"
                            class="secondary-button"
                            data-iteration-close>
                        Скасувати
                    </button>

                    <button type="submit"
                            id="iteration-save"
                            class="primary-button">
                        Зберегти
                    </button>

                </div>

            </form>

        </dialog>
    `);

    document.addEventListener("DOMContentLoaded", () => {

        nav.addEventListener("click", loadPlanning);
    });

    planEl("plan-project")
        .addEventListener("change", () => {

            showMessage("");
            loadSelectedPlan();
        });

    planEl("new-iteration")
        .addEventListener("click", () => openIteration());

    planEl("iteration-form")
        .addEventListener("submit", saveIteration);

    planEl("iteration-dialog")
        .querySelectorAll("[data-iteration-close]")
        .forEach(b => {

            b.addEventListener("click", () => {

                if (!planBusy) {
                    planEl("iteration-dialog").close();
                }
            });
        });

    planEl("iteration-dialog")
        .addEventListener("cancel", event => {

            if (planBusy) event.preventDefault();
        });
}

// Очищення плану
function resetPlan(message) {

    currentPlan = null;

    planEl("new-iteration").hidden = true;

    planEl("plan-heading").textContent =
        "План проєкту";

    planEl("plan-summary").textContent = "";

    planEl("plan-content").style.gridTemplateColumns = "";

    planEl("plan-content").replaceChildren(
        teamElement("p", "empty-state", message)
    );
}

// Завантаження проєктів для планування
async function loadPlanning() {

    const requestId = ++planLoadId;

    const select = planEl("plan-project");

    let old = select.value;

    if (!old) {
        try {
            old = sessionStorage.getItem(
                "projecthub.planningProject"
            ) || "";
        } catch (error) {
            // Use the default project.
        }
    }

    select.disabled = true;

    resetPlan("Завантаження проєктів…");

    try {

        const items = await teamRequest("/api/projects");

        if (requestId !== planLoadId ||
            currentPage !== "planning") return;

        select.replaceChildren(
            new Option("Оберіть проєкт", "")
        );

        items.forEach(p => {

            select.append(
                new Option(p.name, String(p.id))
            );
        });

        if (items.some(p => String(p.id) === old)) {

            select.value = old;

        } else if (items.length) {

            select.value = String(
                (items.find(p => p.status === "ACTIVE")
                    || items[0]).id
            );
        }

        await loadSelectedPlan();

    } catch (error) {

        if (requestId === planLoadId &&
            currentPage === "planning") {

            select.replaceChildren(
                new Option(
                    "Не вдалося завантажити проєкти", ""
                )
            );

            resetPlan(error.message);
        }

    } finally {

        select.disabled = planBusy;
    }
}

// Отримання плану від сервера
async function loadSelectedPlan() {

    const requestId = ++planLoadId;

    const id = getValue("plan-project");

    if (id) {
        try {
            sessionStorage.setItem(
                "projecthub.planningProject",
                id
            );
        } catch (error) {
            // Planning remains available without storage.
        }
    }

    resetPlan(
        id
            ? "Завантаження плану…"
            : "Оберіть або створіть проєкт."
    );

    if (!id) return;

    try {

        const plan = await teamRequest(
            `/api/planning/${id}`
        );

        if (requestId !== planLoadId ||
            currentPage !== "planning") return;

        currentPlan = plan;

        renderPlan(plan);

    } catch (error) {

        if (requestId === planLoadId &&
            currentPage === "planning") {

            resetPlan(error.message);
        }
    }
}

// Відображення плану відповідно до методології
function renderPlan(plan) {

    const root = planEl("plan-content");

    root.replaceChildren();

    const kanban = plan.methodology === "KANBAN";
    const agile = plan.methodology === "AGILE";

    const heading = kanban
        ? "Kanban-дошка"
        : agile
            ? "Спринти Agile"
            : "Фази RUP";

    planEl("plan-heading").textContent = heading;

    planEl("plan-summary").textContent =
        "Методологія: " +
        methodologyNames[plan.methodology] +
        " · Завдань: " + plan.tasks.length +
        " · Виконано: " +
        plan.tasks.filter(t => t.status === "DONE").length;

    const add = planEl("new-iteration");

    add.hidden = kanban;

    add.textContent = agile
        ? "+ Новий спринт"
        : "+ Нова ітерація";

    root.style.gridTemplateColumns = kanban
        ? "repeat(auto-fit, minmax(min(100%, 190px), 1fr))"
        : "";

    root.style.alignItems = "start";

    // Kanban
    if (kanban) {

        plan.groups.forEach(group => {

            const column = planGroup(
                group.title,
                group.tasks.length
            );

            group.tasks.forEach(task => {

                column.append(
                    planTask(task, plan, null, true)
                );
            });

            if (!group.tasks.length) {

                column.append(
                    teamElement(
                        "p", "empty-state", "Немає завдань"
                    )
                );
            }

            root.append(column);
        });

        if (plan.iterations.length) {

            const old = planGroup(
                "Раніше створені ітерації",
                plan.iterations.length
            );

            old.append(
                teamElement(
                    "p",
                    "project-description",
                    "Перед видаленням відв’яжіть завдання."
                )
            );

            plan.iterations.forEach(i => {

                old.append(
                    iterationCard(
                        i,
                        plan.tasks.filter(
                            t => t.iterationId === i.id
                        ),
                        plan,
                        false
                    )
                );
            });

            root.append(old);
        }

        // Agile
    } else if (agile) {

        plan.groups.forEach(group => {

            const iteration = plan.iterations.find(
                i => String(i.id) === group.key
            );

            if (iteration) {

                root.append(
                    iterationCard(
                        iteration,
                        group.tasks,
                        plan
                    )
                );

            } else {

                root.append(backlogCard(group, plan));
            }
        });

        // RUP
    } else {

        plan.groups.forEach(group => {

            if (group.key === "BACKLOG") {

                const unclassified = plan.iterations.filter(
                    i => !Object.hasOwn(phaseNames, i.phase)
                );

                root.append(
                    backlogCard(
                        {
                            ...group,
                            tasks: group.tasks.filter(
                                t => t.iterationId == null
                            )
                        },
                        plan
                    )
                );

                if (unclassified.length) {

                    const old = planGroup(
                        "Ітерації без фази",
                        unclassified.length
                    );

                    unclassified.forEach(i => {

                        old.append(
                            iterationCard(
                                i,
                                group.tasks.filter(
                                    t => t.iterationId === i.id
                                ),
                                plan
                            )
                        );
                    });

                    root.append(old);
                }

                return;
            }

            const groupCard = planGroup(
                group.title,
                group.tasks.length
            );

            const iterations = plan.iterations.filter(
                i => i.phase === group.key
            );

            iterations.forEach(i => {

                groupCard.append(
                    iterationCard(
                        i,
                        group.tasks.filter(
                            t => t.iterationId === i.id
                        ),
                        plan
                    )
                );
            });

            if (!iterations.length) {

                groupCard.append(
                    teamElement(
                        "p",
                        "empty-state",
                        "Ітерацій ще немає"
                    )
                );
            }

            root.append(groupCard);
        });
    }
}

// Створення групи планування
function planGroup(title, count) {

    const card = teamElement(
        "article", "project-card project-list"
    );

    card.style.background = "#f8fafc";
    card.style.minWidth = "0";

    card.append(
        teamElement("h3", "", `${title} (${count})`)
    );

    return card;
}

// Картка завдання в плані
function planTask(
    task,
    plan,
    iterationId = null,
    kanban = false
) {

    const card = teamElement("div", "project-card");

    card.style.background = "white";

    card.append(

        teamElement("strong", "", task.title),

        teamElement(
            "p",
            "project-description",
            "Пріоритет: " +
            (priorityNames[task.priority] || task.priority)
        ),

        teamElement(
            "span",
            "status " + (taskStatusClasses[task.status] || ""),
            taskStatusNames[task.status] || task.status
        )
    );

    if (kanban) {

        const select = teamElement("select", "");

        select.setAttribute(
            "aria-label",
            "Статус: " + task.title
        );

        select.style.margin = "12px 0 0";

        Object.entries(taskStatusNames)
            .forEach(([key, name]) => {

                select.append(new Option(name, key));
            });

        select.value = task.status;

        select.addEventListener("change", async () => {

            const status = select.value;

            select.value = task.status;

            await planAction(
                `/api/planning/${plan.projectId}/tasks/${task.id}`,
                "PUT",
                {status},
                "Статус завдання змінено."
            );
        });

        card.append(select);

    } else if (iterationId != null) {

        const actions =
            teamElement("div", "project-actions");

        actions.append(

            teamButton(
                "Відв’язати",
                "delete-button",
                () => planAction(
                    `/api/iterations/${iterationId}/tasks/${task.id}`,
                    "DELETE",
                    undefined,
                    "Завдання відв’язано."
                )
            )
        );

        card.append(actions);
    }

    return card;
}

// Нерозподілені завдання
function backlogCard(group, plan) {

    const card = planGroup(
        group.title,
        group.tasks.length
    );

    group.tasks.forEach(t => {

        card.append(planTask(t, plan));
    });

    if (!group.tasks.length) {

        card.append(
            teamElement(
                "p", "empty-state", "Немає завдань"
            )
        );
    }

    return card;
}

// Картка ітерації
function iterationCard(
    iteration,
    linked,
    plan,
    editable = true
) {

    const card = teamElement(
        "article", "project-card project-list"
    );

    card.style.background = "white";

    const title =
        teamElement("div", "project-title");

    title.append(

        teamElement("h3", "", iteration.name),

        teamElement(
            "span",
            "status " + iteration.status.toLowerCase(),
            statusNames[iteration.status] || iteration.status
        )
    );

    card.append(

        title,

        teamElement(
            "p",
            "project-description",
            iteration.description || "Опис відсутній"
        ),

        teamElement(
            "p",
            "project-meta",
            (iteration.startDate || "Без дати початку") +
            " — " +
            (iteration.endDate || "Без дати завершення")
        )
    );

    const actions =
        teamElement("div", "project-actions");

    if (editable) {

        actions.append(

            teamButton(
                "Редагувати",
                "edit-button",
                () => openIteration(iteration)
            )
        );
    }

    actions.append(

        teamButton(
            "Видалити",
            "delete-button",
            () => {

                if (window.confirm(
                    `Видалити ітерацію «${iteration.name}»?`
                )) {

                    planAction(
                        `/api/iterations/${iteration.id}`,
                        "DELETE",
                        undefined,
                        "Ітерацію видалено."
                    );
                }
            }
        )
    );

    card.append(

        actions,

        teamElement(
            "h3",
            "",
            `Пов’язані завдання: ${linked.length}`
        )
    );

    linked.forEach(t => {

        card.append(
            planTask(t, plan, iteration.id)
        );
    });

    const available = plan.tasks.filter(
        t => t.iterationId == null
    );

    if (editable && available.length) {

        const select = teamElement("select", "");

        select.setAttribute(
            "aria-label",
            "Завдання для ітерації " + iteration.name
        );

        available.forEach(t => {

            select.append(
                new Option(t.title, String(t.id))
            );
        });

        card.append(

            select,

            teamButton(
                "Додати завдання",
                "edit-button",
                () => planAction(
                    `/api/iterations/${iteration.id}/tasks/${select.value}`,
                    "PUT",
                    undefined,
                    "Завдання додано до ітерації."
                )
            )
        );
    }

    return card;
}

// Відкриття форми ітерації
function openIteration(iteration = null) {

    if (!currentPlan ||
        planBusy ||
        currentPlan.methodology === "KANBAN") return;

    editingIteration = iteration;

    const rup = currentPlan.methodology === "RUP";

    planEl("iteration-form").reset();

    planEl("iteration-error").textContent = "";

    planEl("iteration-heading").textContent =
        iteration
            ? "Редагування ітерації"
            : rup
                ? "Нова ітерація"
                : "Новий спринт";

    planEl("iteration-phase-row").hidden = !rup;

    setValue("iteration-name", iteration?.name);

    setValue(
        "iteration-description",
        iteration?.description
    );

    setValue("iteration-start", iteration?.startDate);
    setValue("iteration-end", iteration?.endDate);

    setValue(
        "iteration-phase",
        iteration?.phase || "INCEPTION"
    );

    setValue(
        "iteration-status",
        iteration?.status || "PLANNED"
    );

    planEl("iteration-dialog").showModal();
}

// Блокування повторних операцій
function setPlanBusy(busy) {

    planBusy = busy;

    planEl("plan-project").disabled = busy;

    planEl("new-iteration").disabled = busy;

    planEl("plan-content").inert = busy;

    planEl("iteration-save").disabled = busy;

    planEl("iteration-dialog")
        .querySelectorAll("[data-iteration-close]")
        .forEach(b => b.disabled = busy);
}

// Створення та редагування ітерації
async function saveIteration(event) {

    event.preventDefault();

    if (planBusy || !currentPlan) return;

    const data = {

        projectId: currentPlan.projectId,

        name: getValue("iteration-name").trim(),

        description:
            getValue("iteration-description"),

        phase:
            currentPlan.methodology === "RUP"
                ? getValue("iteration-phase")
                : null,

        startDate:
            getValue("iteration-start") || null,

        endDate:
            getValue("iteration-end") || null,

        status:
            getValue("iteration-status")
    };

    const errorEl = planEl("iteration-error");

    errorEl.textContent = "";

    if (!data.name) {

        errorEl.textContent = "Вкажіть назву.";

        return;
    }

    if (data.startDate &&
        data.endDate &&
        data.endDate < data.startDate) {

        errorEl.textContent =
            "Дата завершення раніше дати початку.";

        return;
    }

    const editing = editingIteration;

    setPlanBusy(true);

    try {

        await teamRequest(

            editing
                ? `/api/iterations/${editing.id}`
                : "/api/iterations",

            editing ? "PUT" : "POST",

            data
        );

        planEl("iteration-dialog").close();

        showMessage(
            editing
                ? "Зміни збережено."
                : "Ітерацію створено."
        );

        await loadSelectedPlan();

    } catch (error) {

        errorEl.textContent = error.message;

    } finally {

        setPlanBusy(false);
    }
}

// Виконання операцій планування
async function planAction(
    url,
    method,
    data,
    message
) {

    if (planBusy || !currentPlan) return;

    setPlanBusy(true);

    try {

        await teamRequest(url, method, data);

        if (currentPage === "planning") {

            showMessage(message);

            await loadSelectedPlan();
        }

    } catch (error) {

        if (currentPage === "planning") {

            showMessage(error.message, "error");
        }

    } finally {

        setPlanBusy(false);
    }
}

// Підключення розділу планування
setupPlanning();