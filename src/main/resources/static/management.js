// Забезпечує управління проєктами, командами, їхніми учасниками та призначення керівників через вебінтерфейс.
// Управління проєктами, командами та учасниками
const dialog = document.getElementById("project-dialog");
const form = document.getElementById("project-form");

const teamDialog = document.getElementById("team-dialog");
const teamForm = document.getElementById("team-form");

const memberDialog = document.getElementById("member-dialog");
const memberForm = document.getElementById("member-form");

let projects = [];
let projectTeams = [];

let editingProject = null;
let editingTeam = null;

let selectedTeam = null;
let selectedMember = null;

let projectLoadId = 0;
let teamLoadId = 0;
let projectDialogLoading = false;

const statusNames = {
    PLANNED: "Запланований",
    ACTIVE: "Активний",
    COMPLETED: "Завершений"
};

const methodologyNames = {
    AGILE: "Agile",
    KANBAN: "Kanban",
    RUP: "RUP"
};

// Допоміжні функції
function teamElement(tag, className = "", text) {
    const element = document.createElement(tag);

    element.className = className;

    if (text !== undefined) {
        element.textContent = text;
    }

    return element;
}

function teamButton(label, className, action) {
    const button = teamElement(
        "button", className, label
    );

    button.type = "button";

    button.addEventListener("click", () => {
        action(button);
    });

    return button;
}

function setValue(id, value) {
    document.getElementById(id).value = value ?? "";
}

function getValue(id) {
    return document.getElementById(id).value;
}

// Завантаження проєктів
async function loadProjects() {

    const requestId = ++projectLoadId;

    const user = window.projectHubUser;

    if (!user ||
        !window.projectHubCanOpenPage("projects")) {
        return;
    }

    const isAdmin = user.role === "ADMIN";

    try {

        const [
            loadedProjects,
            loadedTeams,
            loadedManagers
        ] = await Promise.allSettled([

            teamRequest("/api/projects"),

            teamRequest("/api/teams"),

            isAdmin
                ? teamRequest("/api/project-managers")
                : Promise.resolve([])

        ]);

        if (requestId !== projectLoadId) {
            return;
        }

        if (loadedProjects.status === "rejected") {
            throw loadedProjects.reason;
        }

        projects = loadedProjects.value;

        projectTeams =
            loadedTeams.status === "fulfilled"
                ? loadedTeams.value
                : [];

        if (isAdmin) {

            projectManagerAssignments =
                loadedManagers.status === "fulfilled"
                    ? new Map(
                        loadedManagers.value.map(item => [
                            Number(item.projectId),
                            item
                        ])
                    )
                    : null;

        } else {

            projectManagerAssignments = new Map(
                projects.map(project => [
                    Number(project.id),
                    {
                        managerId: user.id,
                        managerName: user.fullName
                    }
                ])
            );
        }

        updateDashboard();
        renderProjects();

    } catch (error) {

        if (requestId === projectLoadId &&
            ["dashboard", "projects"].includes(currentPage)) {

            showMessage(
                "Помилка завантаження: " + error.message,
                "error"
            );
        }
    }
}

// Створення картки проєкту
function createProjectCard(project, showActions = false) {

    showActions = showActions &&
        window.projectHubUser?.role === "ADMIN";

    const card = teamElement("article", "project-card");

    const title = teamElement("div", "project-title");

    title.append(
        teamElement("h3", "", project.name),
        teamElement(
            "span",
            "status " + project.status.toLowerCase(),
            statusNames[project.status] || project.status
        )
    );

    const description = teamElement(
        "p",
        "project-description",
        project.description || "Опис відсутній"
    );

    const meta = teamElement("div", "project-meta");

    const team = projectTeams.find(
        item => Number(item.id) === Number(project.teamId)
    );

    const teamName = team?.name ||
        (project.teamId == null
            ? "Не призначено"
            : `#${project.teamId}`);

    meta.append(

        teamElement(
            "span", "",
            "Методологія: " +
            (methodologyNames[project.methodology] ||
                project.methodology)
        ),

        teamElement(
            "span", "",
            "Команда: " + teamName
        ),

        teamElement(
            "span", "",
            (project.startDate || "Без дати початку") +
            " — " +
            (project.endDate || "Без дати завершення")
        )
    );

    card.append(title, description, meta);

    if (showActions) {

        const actions = teamElement(
            "div", "project-actions"
        );

        actions.append(

            teamButton(
                "Редагувати",
                "edit-button",
                () => openProjectDialog(project)
            ),

            teamButton(
                "Видалити",
                "delete-button",
                button => deleteProject(project, button)
            )
        );

        card.append(actions);
    }

    appendProjectManager(card, project, showActions);

    return card;
}

// Відображення проєктів
function renderProjectList(id, items, message, actions) {

    const container = document.getElementById(id);

    container.replaceChildren();

    if (!items.length) {

        container.append(
            teamElement("p", "empty-state", message)
        );

        return;
    }

    items.forEach(project => {

        container.append(
            createProjectCard(project, actions)
        );
    });
}

function renderProjects() {

    renderProjectList(
        "project-list",
        projects,
        "Проєкти ще не створено",
        true
    );

    renderProjectList(
        "active-projects",
        projects.filter(p => p.status === "ACTIVE"),
        "Немає активних проєктів",
        false
    );
}

// Форма створення та редагування проєкту
async function openProjectDialog(project = null) {

    if (window.projectHubUser?.role !== "ADMIN") {
        return;
    }

    if (dialog.open || projectDialogLoading) {
        return;
    }

    projectDialogLoading = true;

    try {

        projectTeams = await teamRequest("/api/teams");

        if (!["dashboard", "projects"].includes(currentPage)) {
            return;
        }

        editingProject = project;

        form.reset();

        form.querySelector(".error-message").textContent = "";

        dialog.querySelector("h2").textContent = project
            ? "Редагування проєкту"
            : "Створення проєкту";

        form.querySelector('[type="submit"]').textContent =
            project ? "Зберегти зміни" : "Створити проєкт";

        const select =
            document.getElementById("project-team");

        select.replaceChildren(
            new Option("Без команди", "")
        );

        projectTeams.forEach(team => {

            select.append(
                new Option(team.name, String(team.id))
            );
        });

        if (project) {

            setValue("name", project.name);
            setValue("description", project.description);
            setValue("methodology", project.methodology);
            setValue("status", project.status);
            setValue("start-date", project.startDate);
            setValue("end-date", project.endDate);

            if (project.teamId != null &&
                !projectTeams.some(
                    team => team.id === project.teamId
                )) {

                select.append(
                    new Option(
                        `Команда #${project.teamId} (недоступна)`,
                        String(project.teamId)
                    )
                );
            }

            setValue("project-team", project.teamId);
        }

        dialog.showModal();

    } catch (error) {

        showMessage(
            "Не вдалося завантажити команди: " +
            error.message,
            "error"
        );

    } finally {

        projectDialogLoading = false;
    }
}

document.getElementById("new-project")
    .addEventListener("click", () => openProjectDialog());

// Спільна логіка діалогових форм
function bindManagementForm(
    dialogElement,
    formElement,
    saveAction,
    afterSave
) {

    let busy = false;

    const errorElement =
        formElement.querySelector(".error-message");

    const buttons =
        [...formElement.querySelectorAll("button")];

    formElement.querySelectorAll("[data-close]")
        .forEach(button => {

            button.addEventListener("click", () => {

                if (!busy) {
                    dialogElement.close();
                }
            });
        });

    dialogElement.addEventListener("cancel", event => {

        if (busy) {
            event.preventDefault();
        }
    });

    formElement.addEventListener("submit", async event => {

        event.preventDefault();

        if (busy) {
            return;
        }

        busy = true;

        errorElement.textContent = "";

        buttons.forEach(button => button.disabled = true);

        try {

            const message = await saveAction();

            dialogElement.close();

            await afterSave(message);

        } catch (error) {

            if (dialogElement.open) {

                errorElement.textContent = error.message;

            } else {

                showMessage(error.message, "error");
            }

        } finally {

            busy = false;

            buttons.forEach(
                button => button.disabled = false
            );
        }
    });
}

// Збереження проєкту
bindManagementForm(

    dialog,
    form,

    async () => {

        const name = getValue("name").trim();

        if (!name) {

            throw new Error("Вкажіть назву проєкту");
        }

        const data = {

            name,

            description: getValue("description"),

            methodology: getValue("methodology"),

            status: getValue("status"),

            teamId: getValue("project-team")
                ? Number(getValue("project-team"))
                : null,

            startDate: getValue("start-date") || null,

            endDate: getValue("end-date") || null
        };

        const isEditing = editingProject !== null;

        await teamRequest(

            isEditing
                ? `/api/projects/${editingProject.id}`
                : "/api/projects",

            isEditing ? "PUT" : "POST",

            data
        );

        return isEditing
            ? "Зміни успішно збережено."
            : "Проєкт успішно створено.";
    },

    async message => {

        showPage("projects");

        await loadProjects();

        showMessage(message);
    }
);

// Видалення ресурсів
async function deleteManagementResource(
    url,
    button,
    message,
    reload,
    page
) {

    button.disabled = true;

    try {

        await teamRequest(url, "DELETE");

        if (currentPage === page) {

            await reload();

            showMessage(message);
        }

    } catch (error) {

        if (currentPage === page) {

            showMessage(error.message, "error");
        }

    } finally {

        button.disabled = false;
    }
}

async function deleteProject(project, button) {

    if (!window.confirm(
        `Видалити проєкт «${project.name}»?`
    )) {
        return;
    }

    await deleteManagementResource(
        `/api/projects/${project.id}`,
        button,
        "Проєкт успішно видалено.",
        loadProjects,
        "projects"
    );
}

// Завантаження команд
async function loadTeams() {

    const requestId = ++teamLoadId;

    const user = window.projectHubUser;

    if (!user || !window.projectHubCanOpenPage("teams")) {
        return;
    }

    const teamList =
        document.getElementById("team-list");

    try {

        const teams = await teamRequest("/api/teams");

        const members = await Promise.allSettled(

            teams.map(team =>

                teamRequest(`/api/team-members/${team.id}` +

                    (user.role === "PROJECT_MANAGER"
                        ? "/roster"
                        : "")
                )
            )
        );

        if (requestId !== teamLoadId ||
            window.projectHubUser !== user) {

            return;
        }

        projectTeams = teams;

        teamList.replaceChildren();

        if (!teams.length) {

            teamList.append(

                teamElement(
                    "p",
                    "empty-state",
                    "Команди ще не створено"
                )
            );

            return;
        }

        teams.forEach((team, index) => {

            teamList.append(
                createTeamCard(team, members[index])
            );
        });

    } catch (error) {

        if (requestId === teamLoadId) {

            teamList.replaceChildren(

                teamElement(
                    "p",
                    "error-message",
                    error.message
                )
            );
        }
    }
}

// Картка команди
function createTeamCard(team, membersResult) {

    const card = teamElement("article", "project-card");

    const title = teamElement("div", "project-title");

    title.append(
        teamElement("h3", "", team.name)
    );

    const role = window.projectHubUser?.role;

    const isAdmin = role === "ADMIN";

    const isManager = role === "PROJECT_MANAGER";

    const loaded = membersResult.status === "fulfilled";

    const roster =
        loaded && isManager
            ? membersResult.value
            : null;

    const members = loaded
        ? (isAdmin ? membersResult.value : roster?.members)
        : [];

    const validMembers =
        loaded && Array.isArray(members);

    const canManage =
        validMembers && (
            isAdmin ||
            (isManager && roster?.canManage === true)
        );

    if (validMembers) {

        title.append(

            teamElement(
                "span",
                "team-count",
                `Учасників: ${members.length}`
            )
        );
    }

    card.append(

        title,

        teamElement(
            "p",
            "project-description",
            team.description || "Опис відсутній"
        )
    );

    // Створення, редагування та видалення команд — лише ADMIN
    if (isAdmin) {

        const actions =
            teamElement("div", "project-actions");

        actions.append(

            teamButton(
                "Редагувати",
                "edit-button",
                () => openTeamDialog(team)
            ),

            teamButton(
                "Видалити",
                "delete-button",
                button => removeTeam(team, button)
            )
        );

        card.append(actions);
    }

    // Управління учасниками команди
    const header =
        teamElement("div", "members-header");

    header.append(
        teamElement("h4", "", "Учасники команди")
    );

    if (canManage) {

        header.append(

            teamButton(
                "+ Додати учасника",
                "edit-button",
                () => isAdmin
                    ? openMemberDialog(team)
                    : openManagerMemberDialog(team)
            )
        );
    }

    card.append(header);

    if (isManager && validMembers && !canManage) {

        card.append(

            teamElement(
                "p",
                "project-description",
                "Склад спільної команди може змінювати лише адміністратор."
            )
        );
    }

    const list = teamElement("div", "member-list");

    if (!validMembers) {

        list.append(

            teamElement(
                "p",
                "error-message",
                "Не вдалося завантажити учасників: " +
                (membersResult.reason?.message ||
                    "Некоректна відповідь сервера")
            )
        );

    } else if (!members.length) {

        list.append(

            teamElement(
                "p",
                "project-description",
                "У команді ще немає учасників"
            )
        );

    } else {

        const developerIds = new Set(
            (roster?.developerIds || []).map(Number)
        );

        members.forEach(member => {

            const canRemove = canManage && (

                isAdmin ||

                developerIds.has(Number(member.userId))
            );

            list.append(
                createMemberRow(team, member, canRemove)
            );
        });
    }

    card.append(list);

    return card;
}

// Відображення учасника команди
function createMemberRow(team, member, canRemove = false) {

    const row = teamElement("div", "member-row");

    const identity =
        teamElement("div", "member-identity");

    const initials = (member.fullName || "?")

        .trim()
        .split(/\s+/)
        .slice(0, 2)
        .map(word => word[0] || "")
        .join("")
        .toUpperCase();

    const avatar =
        teamElement("div", "member-avatar", initials);

    const info =
        teamElement("div", "member-info");

    info.append(

        teamElement(
            "strong",
            "",
            member.fullName
        ),

        teamElement(
            "span",
            "member-email",
            member.email
        ),

        teamElement(
            "span",
            "member-role",
            member.memberRole
        )
    );

    identity.append(avatar, info);

    const actions =
        teamElement("div", "member-actions");

    if (window.projectHubUser?.role === "ADMIN") {

        actions.append(

            teamButton(
                "Змінити роль",
                "edit-button",
                () => openMemberDialog(team, member)
            )
        );
    }

    if (canRemove) {

        actions.append(

            teamButton(
                "Вилучити",
                "delete-button",
                button => removeMember(team, member, button)
            )
        );
    }

    row.append(identity, actions);

    return row;
}

// Форма команди
function openTeamDialog(team = null) {

    if (window.projectHubUser?.role !== "ADMIN") {
        return;
    }

    editingTeam = team;

    teamForm.reset();

    teamForm.querySelector(".error-message").textContent = "";

    document.getElementById("team-dialog-title").textContent =
        team
            ? "Редагування команди"
            : "Створення команди";

    setValue("team-name", team?.name);

    setValue("team-description", team?.description);

    teamForm.querySelector('[type="submit"]').textContent =
        team
            ? "Зберегти зміни"
            : "Створити команду";

    teamDialog.showModal();
}

document.getElementById("new-team")
    .addEventListener("click", () => openTeamDialog());

// Форма учасника команди
function openMemberDialog(team, member = null) {

    if (window.projectHubUser?.role !== "ADMIN") {
        return;
    }

    selectedTeam = team;

    selectedMember = member;

    memberForm.reset();

    memberForm.querySelector(".error-message").textContent = "";

    document.getElementById("member-dialog-title").textContent =
        member
            ? "Зміна ролі учасника"
            : "Додавання учасника";

    document.getElementById("member-identity").hidden =
        member !== null;

    document.getElementById("member-name").disabled =
        member !== null;

    document.getElementById("member-email").disabled =
        member !== null;

    setValue(
        "member-role",
        member?.memberRole || "Developer"
    );

    memberForm.querySelector('[type="submit"]').textContent =
        member
            ? "Зберегти зміни"
            : "Додати учасника";

    memberDialog.showModal();
}

// Збереження команди
bindManagementForm(

    teamDialog,
    teamForm,

    async () => {

        const name = getValue("team-name").trim();

        if (!name) {

            throw new Error("Вкажіть назву команди");
        }

        const data = {

            name,

            description: getValue("team-description")
        };

        await teamRequest(

            editingTeam
                ? `/api/teams/${editingTeam.id}`
                : "/api/teams",

            editingTeam ? "PUT" : "POST",

            data
        );

        return editingTeam
            ? "Зміни успішно збережено."
            : "Команду успішно створено.";
    },

    async message => {

        await loadTeams();

        showMessage(message);
    }
);

// Збереження учасника
bindManagementForm(

    memberDialog,
    memberForm,

    async () => {

        const base =
            `/api/team-members/${selectedTeam.id}`;

        const memberRole =
            getValue("member-role").trim();

        if (!memberRole) {

            throw new Error("Вкажіть роль учасника");
        }

        if (selectedMember) {

            await teamRequest(

                `${base}/${selectedMember.userId}`,

                "PUT",

                {memberRole}
            );

            return "Роль учасника змінено.";
        }

        const fullName =
            getValue("member-name").trim();

        if (!fullName) {

            throw new Error("Вкажіть повне ім'я учасника");
        }

        await teamRequest(base, "POST", {

            fullName,

            email: getValue("member-email").trim(),

            memberRole
        });

        return "Учасника успішно додано.";
    },

    async message => {

        await loadTeams();

        showMessage(message);
    }
);

// Видалення команди
async function removeTeam(team, button) {

    if (!window.confirm(

        `Видалити команду «${team.name}»? ` +

        "Це може вплинути на пов'язані дані."

    )) {
        return;
    }

    await deleteManagementResource(

        `/api/teams/${team.id}`,

        button,

        "Команду успішно видалено.",

        loadTeams,

        "teams"
    );
}

// Вилучення учасника
async function removeMember(team, member, button) {

    if (!window.confirm(

        `Вилучити учасника «${member.fullName}» зі складу команди?`

    )) {
        return;
    }

    await deleteManagementResource(

        `/api/team-members/${team.id}/${member.userId}`,

        button,

        "Учасника вилучено.",

        loadTeams,

        "teams"
    );
}

// Призначення керівників проєктів
let projectManagerAssignments = null;

let managerProjectId = null;

let managerDialogLoading = false;

function appendProjectManager(card, project, showActions) {

    const assignment =
        projectManagerAssignments?.get(Number(project.id));

    const name = !assignment
        ? "Дані недоступні"
        : assignment.managerName || "Не призначено";

    card.querySelector(".project-meta").append(

        teamElement(
            "span",
            "",
            "Керівник: " + name
        )
    );

    if (showActions && assignment) {

        card.querySelector(".project-actions").append(

            teamButton(

                assignment.managerId == null
                    ? "Призначити керівника"
                    : "Змінити керівника",

                "edit-button",

                () => openProjectManagerDialog(project)
            )
        );
    }
}

// Створення діалогового вікна призначення керівника
document.body.insertAdjacentHTML("beforeend", `

    <dialog id="manager-dialog">

        <form id="manager-form">

            <div class="dialog-header">

                <h2>Призначення керівника</h2>

                <button type="button"
                        class="close-button"
                        data-close
                        aria-label="Закрити">
                    ×
                </button>

            </div>

            <p id="manager-project-name"
               class="project-description"></p>

            <label for="manager-select">
                Керівник проєкту
            </label>

            <select id="manager-select"></select>

            <p id="manager-hint"
               class="project-description"></p>

            <p class="error-message"
               role="alert"></p>

            <div class="dialog-actions">

                <button type="button"
                        class="secondary-button"
                        data-close>
                    Скасувати
                </button>

                <button type="submit"
                        class="primary-button">
                    Зберегти
                </button>

            </div>

        </form>

    </dialog>
`);

const managerDialog =
    document.getElementById("manager-dialog");

const managerForm =
    document.getElementById("manager-form");

const managerSelect =
    document.getElementById("manager-select");

// Відкриття форми призначення керівника
async function openProjectManagerDialog(project) {

    if (window.projectHubUser?.role !== "ADMIN") {
        return;
    }

    if (managerDialog.open || managerDialogLoading) {
        return;
    }

    managerDialogLoading = true;

    try {

        const [assignments, users] = await Promise.all([

            teamRequest("/api/project-managers"),

            teamRequest("/api/users")
        ]);

        if (currentPage !== "projects") {
            return;
        }

        const assignment = assignments.find(

            item => Number(item.projectId) === Number(project.id)
        );

        if (!assignment) {

            throw new Error("Проєкт не знайдено");
        }

        // Лише активні керівники з установленим паролем
        const managers = users.filter(user =>

            user.role === "PROJECT_MANAGER" &&

            user.active &&

            user.hasPassword
        );

        managerProjectId = project.id;

        managerForm.reset();

        managerForm.querySelector(
            ".error-message"
        ).textContent = "";

        document.getElementById(
            "manager-project-name"
        ).textContent = assignment.projectName;

        managerSelect.replaceChildren(
            new Option("Без керівника", "")
        );

        for (const manager of managers) {

            managerSelect.append(

                new Option(

                    manager.fullName + " (" + manager.email + ")",

                    String(manager.id)
                )
            );
        }

        if (assignment.managerId != null && !managers.some(

            manager => Number(manager.id) ===
                Number(assignment.managerId)

        )) {

            managerSelect.append(

                new Option(

                    "Поточний керівник (недоступний)",

                    String(assignment.managerId)
                )
            );
        }

        managerSelect.value =
            assignment.managerId == null
                ? ""
                : String(assignment.managerId);

        document.getElementById(
            "manager-hint"
        ).textContent = managers.length

            ? "Оберіть активного керівника або залиште проєкт без керівника."

            : "Немає активних керівників з установленим паролем.";

        managerDialog.showModal();

    } catch (error) {

        showMessage(error.message, "error");

    } finally {

        managerDialogLoading = false;
    }
}

// Збереження призначення керівника
bindManagementForm(

    managerDialog,
    managerForm,

    async () => {

        const value = managerSelect.value;

        await teamRequest(

            `/api/project-managers/${managerProjectId}`,

            "PUT",

            {
                managerId: value === ""
                    ? null
                    : Number(value)
            }
        );

        return "Призначення керівника збережено.";
    },

    async message => {

        await loadProjects();

        showMessage(message);
    }
);

// Додавання зареєстрованого розробника керівником
let managerSelectedTeam = null;

document.body.insertAdjacentHTML("beforeend", `

    <dialog id="manager-member-dialog"
            aria-labelledby="manager-member-title">

        <form id="manager-member-form">

            <div class="dialog-header">

                <h2 id="manager-member-title">
                    Додавання розробника
                </h2>

                <button type="button"
                        class="close-button"
                        data-close
                        aria-label="Закрити">
                    ×
                </button>

            </div>

            <p id="manager-member-team"
               class="project-description"></p>

            <label for="manager-member-email">
                Електронна пошта розробника
            </label>

            <input id="manager-member-email"
                   type="email"
                   maxlength="150"
                   required>

            <p class="project-description">

                Обліковий запис має бути створений адміністратором,
                активний і з установленим паролем.

            </p>

            <p class="error-message"
               role="alert"></p>

            <div class="dialog-actions">

                <button type="button"
                        class="secondary-button"
                        data-close>
                    Скасувати
                </button>

                <button type="submit"
                        class="primary-button">
                    Додати
                </button>

            </div>

        </form>

    </dialog>
`);

const managerMemberDialog =
    document.getElementById("manager-member-dialog");

const managerMemberForm =
    document.getElementById("manager-member-form");

// Відкриття форми додавання розробника
function openManagerMemberDialog(team) {

    if (window.projectHubUser?.role !== "PROJECT_MANAGER" ||
        currentPage !== "teams" ||
        managerMemberDialog.open) {

        return;
    }

    managerSelectedTeam = team;

    managerMemberForm.reset();

    managerMemberForm.querySelector(
        ".error-message"
    ).textContent = "";

    document.getElementById(
        "manager-member-team"
    ).textContent = team.name;

    managerMemberDialog.showModal();
}

// Збереження нового учасника керівником
bindManagementForm(

    managerMemberDialog,
    managerMemberForm,

    async () => {

        if (window.projectHubUser?.role !== "PROJECT_MANAGER" ||
            !managerSelectedTeam) {

            throw new Error("Недостатньо прав доступу");
        }

        const email =
            getValue("manager-member-email").trim();

        if (!email) {

            throw new Error("Вкажіть електронну пошту");
        }

        await teamRequest(

            `/api/team-members/${managerSelectedTeam.id}`,

            "POST",

            { email }
        );

        return "Розробника успішно додано до команди.";
    },

    async message => {

        await loadTeams();

        showMessage(message);
    }
);
