// Забезпечує відображення, створення та редагування облікових записів користувачів через вебінтерфейс.
(() => {
    const el = id => document.getElementById(id);
    const roles = {
        ADMIN: 'Адміністратор',
        PROJECT_MANAGER: 'Керівник проєкту',
        DEVELOPER: 'Розробник'
    };

    let currentUser = null;
    let editingUser = null;

    // Додавання розділу до навігації
    const nav = document.createElement('button');
    nav.type = 'button';
    nav.className = 'nav-item';
    nav.dataset.page = 'users';
    nav.textContent = 'Користувачі';

    document.querySelector('.navigation').append(nav);

    pages.users = {
        title: 'Користувачі',
        subtitle: 'Управління обліковими записами',
        button: null
    };

    el('teams-page').insertAdjacentHTML('afterend', `
        <section id="users-page" hidden>
            <div class="panel">
                <div class="project-title">
                    <h2>Усі користувачі</h2>

                    <button id="new-account" type="button"
                            class="primary-button" disabled>
                        + Новий користувач
                    </button>
                </div>

                <div id="account-list"
                     class="project-list"></div>
            </div>
        </section>
    `);

    // Спільна форма створення та редагування
    document.body.insertAdjacentHTML('beforeend', `
        <dialog id="account-dialog">

            <form id="account-form">

                <div class="dialog-header">

                    <h2 id="account-title">
                        Новий користувач
                    </h2>

                    <button type="button"
                            class="close-button"
                            data-account-close
                            aria-label="Закрити">
                        ×
                    </button>

                </div>

                <label for="account-name">
                    Ім'я та прізвище
                </label>

                <input id="account-name"
                       maxlength="150"
                       required>

                <label for="account-email">
                    Електронна пошта
                </label>

                <input id="account-email"
                       type="email"
                       maxlength="150"
                       autocomplete="off"
                       required>

                <label id="account-password-label"
                       for="account-password">
                    Пароль
                </label>

                <input id="account-password"
                       type="password"
                       minlength="6"
                       maxlength="128"
                       autocomplete="new-password"
                       required>

                <small id="account-password-hint"></small>

                <label for="account-role">
                    Роль
                </label>

                <select id="account-role">

                    <option value="DEVELOPER">
                        Розробник
                    </option>

                    <option value="PROJECT_MANAGER">
                        Керівник проєкту
                    </option>

                    <option value="ADMIN">
                        Адміністратор
                    </option>

                </select>

                <div id="account-state" hidden>

                    <label for="account-active">
                        Стан облікового запису
                    </label>

                    <select id="account-active">

                        <option value="true">
                            Активний
                        </option>

                        <option value="false">
                            Заблокований
                        </option>

                    </select>

                </div>

                <p id="account-note"></p>

                <p id="account-error"
                   class="error-message"
                   role="alert"></p>

                <div class="dialog-actions">

                    <button type="button"
                            class="secondary-button"
                            data-account-close>
                        Скасувати
                    </button>

                    <button id="account-save"
                            type="submit"
                            class="primary-button">
                        Створити
                    </button>

                </div>

            </form>

        </dialog>
    `);

    const dialog = el('account-dialog');
    const form = el('account-form');
    const save = el('account-save');

    // Безпечне створення текстових елементів
    function textElement(tag, className, text) {

        const node = document.createElement(tag);

        node.className = className;
        node.textContent = text;

        return node;
    }

    // Завантаження списку акаунтів
    async function loadAccounts() {

        const list = el('account-list');

        el('new-account').disabled = true;
        currentUser = null;

        list.replaceChildren(
            textElement(
                'p',
                'empty-state',
                'Завантаження...'
            )
        );

        try {

            const [actor, users] = await Promise.all([
                teamRequest('/api/auth/me'),
                teamRequest('/api/users')
            ]);

            if (actor.role !== 'ADMIN') {

                throw new Error(
                    'Недостатньо прав доступу'
                );
            }

            currentUser = actor;

            list.replaceChildren();

            el('new-account').disabled = false;

            if (!users.length) {

                list.append(
                    textElement(
                        'p',
                        'empty-state',
                        'Користувачів немає'
                    )
                );
            }

            for (const user of users) {

                const card =
                    document.createElement('article');

                card.className = 'project-card';

                const header =
                    document.createElement('div');

                header.className = 'project-title';

                const status = textElement(
                    'span',
                    'status ' + (
                        user.active
                            ? 'completed'
                            : 'planned'
                    ),
                    user.active
                        ? 'Активний'
                        : 'Заблокований'
                );

                header.append(
                    textElement('h3', '', user.fullName),
                    status
                );

                const meta =
                    document.createElement('div');

                meta.className = 'project-meta';

                meta.append(

                    textElement(
                        'span',
                        '',
                        roles[user.role] || user.role
                    ),

                    textElement(
                        'span',
                        '',
                        user.hasPassword
                            ? 'Пароль встановлено'
                            : 'Пароль не встановлено'
                    )
                );

                if (user.id === actor.id) {

                    meta.append(
                        textElement(
                            'span',
                            '',
                            'Ваш акаунт'
                        )
                    );
                }

                const actions =
                    document.createElement('div');

                actions.style.cssText =
                    'display:flex;' +
                    'justify-content:flex-end;' +
                    'margin-top:12px';

                const edit = textElement(
                    'button',
                    'secondary-button',
                    'Редагувати'
                );

                edit.type = 'button';

                edit.addEventListener('click', () => {
                    openAccount(user);
                });

                actions.append(edit);

                card.append(

                    header,

                    textElement(
                        'p',
                        'project-description',
                        user.email
                    ),

                    meta,
                    actions
                );

                list.append(card);
            }

        } catch (error) {

            currentUser = null;

            list.replaceChildren(
                textElement(
                    'p',
                    'error-message',
                    error.message
                )
            );
        }
    }

    // Налаштування форми залежно від операції
    function openAccount(user = null) {

        if (!currentUser || save.disabled || dialog.open) {
            return;
        }

        editingUser = user;

        const isEdit = user !== null;

        const isSelf =
            isEdit && user.id === currentUser.id;

        form.reset();

        el('account-error').textContent = '';

        el('account-title').textContent = isEdit
            ? 'Редагування користувача'
            : 'Новий користувач';

        save.textContent = isEdit
            ? 'Зберегти'
            : 'Створити';

        el('account-name').value =
            user?.fullName ?? '';

        el('account-email').value =
            user?.email ?? '';

        el('account-role').value =
            user?.role ?? 'DEVELOPER';

        el('account-active').value =
            String(user?.active ?? true);

        el('account-state').hidden = !isEdit;

        // Заборона зміни власної ролі та стану

        el('account-role').disabled = isSelf;

        el('account-active').disabled = isSelf;

        // Налаштування поля пароля
        el('account-password').required = !isEdit;

        el('account-password').value = '';

        el('account-password-label').textContent =
            isEdit ? 'Новий пароль' : 'Пароль';

        el('account-password').placeholder =
            'Мінімум 6 символів';

        el('account-password-hint').textContent =
            isEdit
                ? 'Залиште порожнім, щоб не змінювати пароль.'
                : 'Від 6 до 128 символів.';

        el('account-note').textContent = isSelf
            ? 'Власну роль і стан змінювати не можна. ' +
            'Після збереження потрібно увійти повторно.'
            : '';

        dialog.showModal();
    }

    // Відкриття та закриття форми
    el('new-account').addEventListener(
        'click',
        () => openAccount()
    );

    dialog.querySelectorAll('[data-account-close]')
        .forEach(button => {

            button.addEventListener('click', () => {

                if (!save.disabled) {
                    dialog.close();
                }
            });
        });

    dialog.addEventListener('cancel', event => {

        if (save.disabled) {
            event.preventDefault();
        }
    });

    dialog.addEventListener('close', () => {

        form.reset();

        editingUser = null;
    });

    // Збереження нового або існуючого акаунта
    form.addEventListener('submit', async event => {

        event.preventDefault();

        if (save.disabled || !currentUser) {
            return;
        }

        const user = editingUser;

        const isSelf =
            user !== null && user.id === currentUser.id;

        const data = {

            fullName:
                el('account-name').value.trim(),

            email:
                el('account-email').value.trim(),

            password:
            el('account-password').value,

            role:
            el('account-role').value
        };

        if (user) {

            data.active =
                el('account-active').value === 'true';
        }

        save.disabled = true;

        el('account-error').textContent = '';

        try {

            await teamRequest(

                user
                    ? '/api/users/' + user.id
                    : '/api/users',

                user ? 'PUT' : 'POST',

                data
            );

            dialog.close();

            if (isSelf) {

                window.location.reload();

                return;
            }

            showMessage(
                user
                    ? 'Зміни успішно збережено.'
                    : 'Користувача успішно створено.'
            );

            await loadAccounts();

        } catch (error) {

            el('account-error').textContent =
                error.message;

        } finally {

            save.disabled = false;
        }
    });

    // Підключення до наявної навігації
    document.addEventListener('DOMContentLoaded', () => {

        nav.addEventListener('click', loadAccounts);
    });

})();
