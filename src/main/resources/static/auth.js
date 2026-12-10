// Забезпечує вхід і вихід із системи, визначення поточного користувача та відображення інтерфейсу відповідно до його ролі.
(() => {

    const topbar = document.querySelector(".topbar");
    const avatar = topbar.querySelector(".avatar");
    const content = document.querySelector(".workspace .content");
    const navigation = document.querySelector(".navigation");

    const roleNames = {
        ADMIN: "Адміністратор",
        PROJECT_MANAGER: "Керівник проєкту",
        DEVELOPER: "Розробник"
    };

    let currentUser = null;

    window.projectHubUser = null;

    // Розмежування доступу до сторінок
    window.projectHubCanOpenPage = page => {

        const role = window.projectHubUser?.role;

        if (role === "ADMIN") {
            return true;
        }

        if (role === "PROJECT_MANAGER") {

            return [
                "dashboard",
                "projects",
                "tasks",
                "teams",
                "requirements",
                "planning",
                "versions",
                "attachments"
            ].includes(page);
        }

        if (role === "DEVELOPER") {

            return page === "tasks";
        }

        return false;
    };

    const domReady = new Promise(resolve => {

        document.addEventListener(
            "DOMContentLoaded",
            resolve,
            { once: true }
        );
    });

    content.hidden = true;
    navigation.hidden = true;

    // Інформація про поточного користувача
    const actions = document.createElement("div");

    actions.style.cssText = `
        display: flex;
        align-items: center;
        gap: 14px;
    `;

    actions.innerHTML = `
        <div id="auth-profile" hidden
             style="text-align:right">

            <strong id="auth-name"
                    style="color:var(--text)">
            </strong>

            <small id="auth-role"
                   style="display:block">
            </small>

        </div>

        <button id="auth-button"
                class="primary-button"
                type="button"
                disabled>
            Увійти
        </button>
    `;

    topbar.insertBefore(actions, avatar);
    actions.appendChild(avatar);

    // Сторінка для неавторизованого користувача
    const welcome = document.createElement("section");

    welcome.className = "content";

    welcome.innerHTML = `
        <div class="panel"
             style="max-width:560px;
                    margin:60px auto;
                    text-align:center;
                    padding:40px">

            <h1>Ласкаво просимо до ProjectHub</h1>

            <p id="auth-welcome-message"
               style="color:var(--muted)">
                Перевірка облікового запису...
            </p>

            <button id="welcome-login"
                    class="primary-button"
                    type="button"
                    disabled>
                Увійти в систему
            </button>

        </div>
    `;

    content.before(welcome);

    // Діалог входу
    document.body.insertAdjacentHTML("beforeend", `
        <dialog id="auth-dialog">

            <form id="auth-form">

                <div class="dialog-header">

                    <h2>Вхід до ProjectHub</h2>

                    <button id="auth-close"
                            class="close-button"
                            type="button"
                            aria-label="Закрити">
                        ×
                    </button>

                </div>

                <p style="color:var(--muted)">
                    Введіть дані свого облікового запису.
                </p>

                <label for="auth-email">
                    Електронна пошта
                </label>

                <input id="auth-email"
                       type="email"
                       maxlength="150"
                       autocomplete="username"
                       placeholder="name@example.com"
                       required>

                <label for="auth-password">
                    Пароль
                </label>

                <input id="auth-password"
                       type="password"
                       minlength="6"
                       maxlength="128"
                       autocomplete="current-password"
                       placeholder="Введіть пароль"
                       required>

                <p id="auth-error"
                   class="error-message"
                   role="alert"></p>

                <div class="dialog-actions">

                    <button id="auth-cancel"
                            type="button"
                            class="secondary-button">
                        Скасувати
                    </button>

                    <button id="auth-submit"
                            type="submit"
                            class="primary-button">
                        Увійти
                    </button>

                </div>

            </form>

        </dialog>
    `);

    const el = id => document.getElementById(id);

    const dialog = el("auth-dialog");
    const form = el("auth-form");
    const authButton = el("auth-button");
    const welcomeButton = el("welcome-login");
    const errorMessage = el("auth-error");

    // HTTP-запити автентифікації

    async function authRequest(path, method = "GET", data) {

        const options = {
            method,
            credentials: "same-origin",
            cache: "no-store"
        };

        if (data !== undefined) {

            options.headers = {
                "Content-Type": "application/json"
            };

            options.body = JSON.stringify(data);
        }

        const response = await fetch(
            "/api/auth" + path,
            options
        );

        const result = await response.json();

        if (!response.ok) {

            const error = new Error(
                result.error || "Помилка запиту"
            );

            error.status = response.status;

            throw error;
        }

        return result;
    }

    // Відображення стану користувача
    function renderAuth(user) {

        currentUser = user;
        window.projectHubUser = user;

        const isLoggedIn = user !== null;

        const canWork =
            user?.role === "ADMIN" ||
            user?.role === "PROJECT_MANAGER" ||
            user?.role === "DEVELOPER";

        navigation.querySelectorAll("[data-page]")
            .forEach(button => {

                button.hidden =
                    !window.projectHubCanOpenPage(
                        button.dataset.page
                    );
            });

        el("auth-profile").hidden = !isLoggedIn;

        authButton.textContent =
            isLoggedIn ? "Вийти" : "Увійти";

        authButton.disabled = false;
        welcomeButton.disabled = false;

        avatar.textContent = isLoggedIn
            ? ({
                ADMIN: "AD",
                PROJECT_MANAGER: "PM",
                DEVELOPER: "DEV"
            }[user.role] || "?")
            : "?";

        if (isLoggedIn) {

            el("auth-name").textContent =
                user.fullName;

            el("auth-role").textContent =
                roleNames[user.role] || user.role;

            avatar.title = user.fullName;

        } else {

            el("auth-name").textContent = "";
            el("auth-role").textContent = "";
            avatar.title = "Гість";
        }

        content.hidden = !canWork;
        navigation.hidden = !canWork;
        welcome.hidden = canWork;

        welcomeButton.hidden = isLoggedIn;

        el("auth-welcome-message").textContent =
            isLoggedIn
                ? "Доступ для вашої ролі ще налаштовується."
                : "Увійдіть до свого облікового запису, щоб продовжити роботу.";
    }

    // Відкриття та закриття форми
    function openLogin() {

        form.reset();
        errorMessage.textContent = "";

        dialog.showModal();

        el("auth-email").focus();
    }

    function closeLogin() {

        dialog.close();
        form.reset();
        errorMessage.textContent = "";
    }

    el("auth-close").addEventListener(
        "click", closeLogin
    );

    el("auth-cancel").addEventListener(
        "click", closeLogin
    );

    dialog.addEventListener("close", () => {

        form.reset();
        errorMessage.textContent = "";
    });

    welcomeButton.addEventListener(
        "click", openLogin
    );

    // Вхід у систему
    form.addEventListener("submit", async event => {

        event.preventDefault();

        errorMessage.textContent = "";

        const submit = el("auth-submit");

        submit.disabled = true;

        try {

            await authRequest("/login", "POST", {
                email: el("auth-email").value.trim(),
                password: el("auth-password").value
            });

            closeLogin();

            window.location.reload();

        } catch (error) {

            errorMessage.textContent = error.message;

        } finally {

            submit.disabled = false;
        }
    });

    // Вихід із системи
    async function logout() {

        authButton.disabled = true;

        try {

            await authRequest("/logout", "POST");

            window.location.reload();

        } catch (error) {

            alert(error.message);

            authButton.disabled = false;
        }
    }

    authButton.addEventListener("click", () => {

        if (currentUser) {

            logout();

        } else {

            openLogin();
        }
    });

    // Перевірка сесії при відкритті сторінки
    async function initializeAuth() {

        try {

            const user = await authRequest("/me");

            await domReady;

            renderAuth(user);

            return user;

        } catch (error) {

            await domReady;

            renderAuth(null);

            if (error.status !== 401) {

                el("auth-welcome-message").textContent =
                    "Не вдалося перевірити сесію. " +
                    "Спробуйте увійти повторно.";
            }
        }
    }

    window.projectHubAuthReady = initializeAuth();

})();
