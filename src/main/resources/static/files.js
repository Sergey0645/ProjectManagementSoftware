// Забезпечує перегляд, фільтрацію, завантаження, скачування та видалення файлів через вебінтерфейс.
// Вкладення завдань та файли версій програмного забезпечення
(() => {
    const el = id => document.getElementById(id);

    const kinds = {
        attachments: {
            url: '/api/attachments',
            parents: '/api/tasks',
            label: 'Завдання'
        },
        versions: {
            url: '/api/version-files',
            parents: '/api/versions',
            label: 'Версія'
        }
    };

    const kindKey = 'projecthub.fileKind';
    const projectKey = 'projecthub.fileProject';

    let rows = [];
    let parents = [];
    let fileProjects = [];
    let requestId = 0;
    let loading = false;
    let busy = false;

    // Збереження та відновлення фільтрів
    function readFilter(key, fallback = '') {
        try {
            return sessionStorage.getItem(key) ?? fallback;
        } catch (error) {
            return fallback;
        }
    }

    function saveFilter(key, value) {
        try {
            sessionStorage.setItem(key, value);
        } catch (error) {
            // Робота без збереження фільтрів.
        }
    }

    const selected = () => kinds[el('file-kind').value];

    const make = (tag, cls, text) => {
        const node = document.createElement(tag);

        node.className = cls || '';

        if (text !== undefined) {
            node.textContent = text;
        }

        return node;
    };

    const button = (text, cls, action) => {
        const b = make('button', cls, text);

        b.type = 'button';
        b.addEventListener('click', action);

        return b;
    };

    // HTTP-запити до сервера
    async function request(url, options = {}) {
        const response = await fetch(url, {
            cache: 'no-store',
            ...options
        });

        const data = await response.json().catch(() => null);

        if (!response.ok) {
            throw new Error(
                data?.error || `Помилка HTTP ${response.status}`
            );
        }

        if (data === null) {
            throw new Error('Некоректна відповідь сервера');
        }

        return data;
    }

    // Назви пов'язаних об'єктів і розмір файлу
    function parentName(parent) {
        if (!parent) return 'Невідомий об’єкт';

        if (parent.title) return parent.title;

        return `Версія ${
            parent.versionNumber ??
            parent.version_number ??
            parent.id
        }`;
    }

    function projectName(id) {
        return fileProjects.find(
            p => Number(p.id) === Number(id)
        )?.name || 'Невідомий проєкт';
    }

    function sizeText(bytes) {
        if (bytes < 1024) return `${bytes} Б`;

        if (bytes < 1048576) {
            return `${(bytes / 1024).toFixed(1)} КБ`;
        }

        return `${(bytes / 1048576).toFixed(2)} МБ`;
    }

    // Фільтрація за проєктом
    function visibleParents() {
        const id = el('file-project').value;

        return parents.filter(
            p => !id || Number(p.projectId) === Number(id)
        );
    }

    function setBusy(value) {
        busy = value;

        el('file-kind').disabled = value;

        el('file-project').disabled =
            value || loading;

        el('file-upload').disabled =
            value || loading || !visibleParents().length;

        el('file-save').disabled = value;
        el('file-parent').disabled = value;
        el('file-input').disabled = value;

        el('file-list')
            .querySelectorAll('button')
            .forEach(b => b.disabled = value);
    }

    // Відображення списку файлів
    function render() {
        const list = el('file-list');

        list.replaceChildren();

        const ids = new Set(
            visibleParents().map(p => Number(p.id))
        );

        const filtered = rows.filter(
            f => !el('file-project').value ||
                ids.has(Number(f.parentId))
        );

        el('file-count').textContent =
            `Файлів: ${filtered.length}`;

        if (!filtered.length) {
            list.append(
                make(
                    'p',
                    'empty-state',
                    'Файлів поки немає'
                )
            );
        }

        for (const file of filtered) {

            const parent = parents.find(
                p => Number(p.id) === Number(file.parentId)
            );

            const card = make('article', 'project-card');

            const heading = make('div', 'project-title');

            heading.append(
                make('h3', '', file.fileName),

                make(
                    'span',
                    'status active',
                    sizeText(file.fileSize)
                )
            );

            const meta = make('div', 'project-meta');

            meta.append(
                make(
                    'span',
                    '',
                    `${selected().label}: ${parentName(parent)}`
                ),

                make(
                    'span',
                    '',
                    `Проєкт: ${projectName(parent?.projectId)}`
                ),

                make(
                    'span',
                    '',
                    `Завантажено: ${file.uploadedAt || '—'}`
                )
            );

            const actions = make('div', 'project-actions');

            const base = selected().url;

            actions.append(
                button(
                    'Скачати',
                    'edit-button',
                    () => download(base, file)
                ),

                button(
                    'Видалити',
                    'delete-button',
                    () => remove(base, file)
                )
            );

            card.append(heading, meta, actions);

            list.append(card);
        }

        setBusy(busy);
    }

    // Завантаження даних із сервера
    async function load() {
        const id = ++requestId;
        const type = selected();

        loading = true;

        rows = [];
        parents = [];

        el('file-list').replaceChildren(
            make('p', 'empty-state', 'Завантаження…')
        );

        el('file-count').textContent = '';

        setBusy(busy);

        try {
            const data = await Promise.all([
                request(type.url),
                request(type.parents),
                request('/api/projects')
            ]);

            if (id !== requestId) return;

            if (!data.every(Array.isArray)) {
                throw new Error(
                    'Некоректний формат списку'
                );
            }

            [rows, parents, fileProjects] = data;

            const previous = readFilter(
                projectKey,
                el('file-project').value
            );

            el('file-project').replaceChildren(
                new Option('Усі проєкти', '')
            );

            for (const p of fileProjects) {
                el('file-project').add(
                    new Option(p.name, p.id)
                );
            }

            el('file-project').value = fileProjects.some(
                p => String(p.id) === previous
            ) ? previous : '';

            saveFilter(
                projectKey,
                el('file-project').value
            );

            loading = false;

            render();

        } catch (error) {

            if (id !== requestId) return;

            loading = false;

            el('file-list').replaceChildren(
                make('p', 'error-message', error.message)
            );

            setBusy(busy);
        }
    }

    // Відкриття форми завантаження
    function openUpload() {
        if (busy || loading || !visibleParents().length) {
            return;
        }

        el('file-form').reset();

        el('file-parent-label').textContent =
            selected().label;

        el('file-parent').replaceChildren();

        for (const p of visibleParents()) {

            el('file-parent').add(
                new Option(
                    `${parentName(p)} — ${projectName(p.projectId)}`,
                    p.id
                )
            );
        }

        el('file-error').textContent = '';

        el('file-dialog').showModal();
    }

    // Завантаження нового файлу
    async function upload(event) {
        event.preventDefault();

        if (busy) return;

        const file = el('file-input').files[0];

        const parentId = el('file-parent').value;

        if (
            !file ||
            !parentId ||
            file.size === 0 ||
            file.size > 10 * 1024 * 1024
        ) {

            el('file-error').textContent =
                'Оберіть об’єкт і непорожній файл до 10 МБ.';

            return;
        }

        const url = selected().url + '?' +
            new URLSearchParams({
                parentId,
                fileName: file.name
            });

        setBusy(true);

        el('file-error').textContent = '';

        try {

            const result = await request(url, {
                method: 'POST',

                headers: {
                    'Content-Type': 'application/octet-stream'
                },

                body: file
            });

            el('file-dialog').close();

            if (currentPage === 'attachments') {
                showMessage(
                    result.message ||
                    'Файл успішно завантажено.'
                );
            }

            await load();

        } catch (error) {

            el('file-error').textContent =
                error.message;

        } finally {

            setBusy(false);
        }
    }

    // Скачування файлу
    async function download(base, file) {

        if (busy) return;

        setBusy(true);

        try {

            const response = await fetch(
                `${base}/${file.id}/download`,
                {
                    cache: 'no-store'
                }
            );

            if (!response.ok) {

                const data = await response.json()
                    .catch(() => null);

                throw new Error(
                    data?.error ||
                    `Помилка HTTP ${response.status}`
                );
            }

            const blob = await response.blob();

            const url = URL.createObjectURL(blob);

            const link = document.createElement('a');

            link.href = url;

            link.download = file.fileName;

            document.body.append(link);

            link.click();

            link.remove();

            setTimeout(
                () => URL.revokeObjectURL(url),
                1000
            );

        } catch (error) {

            if (currentPage === 'attachments') {
                showMessage(
                    error.message,
                    'error'
                );
            }

        } finally {

            setBusy(false);
        }
    }

    // Видалення файлу
    async function remove(base, file) {

        if (
            busy ||
            !confirm(`Видалити файл «${file.fileName}»?`)
        ) {
            return;
        }

        setBusy(true);

        try {

            const result = await request(
                `${base}/${file.id}`,
                {
                    method: 'DELETE'
                }
            );

            if (currentPage === 'attachments') {

                showMessage(
                    result.message || 'Файл видалено.',

                    result.message?.includes(
                        'потребує очищення'
                    )
                        ? 'error'
                        : 'success'
                );
            }

            await load();

        } catch (error) {

            if (currentPage === 'attachments') {
                showMessage(
                    error.message,
                    'error'
                );
            }

        } finally {

            setBusy(false);
        }
    }

    // Підключення розділу до навігації
    const nav = [
        ...document.querySelectorAll(
            '.navigation .nav-item'
        )
    ].find(
        b => b.textContent.trim() === 'Вкладення'
    );

    if (!nav) {
        throw new Error(
            'Не знайдено пункт меню Вкладення'
        );
    }

    nav.disabled = false;

    nav.dataset.page = 'attachments';

    pages.attachments = {

        title: 'Вкладення',

        subtitle:
            'Управління вкладеннями завдань та файлами версій',

        button: null
    };

    // Створення сторінки вкладень

    el('teams-page').insertAdjacentHTML(
        'afterend',
        `
        <section id="attachments-page" hidden>

            <div class="panel">

                <div class="project-title">

                    <h2>Усі файли</h2>

                    <button type="button"
                            class="primary-button"
                            id="file-upload"
                            disabled>

                        + Завантажити файл

                    </button>

                </div>

                <div class="form-row">

                    <div>

                        <label for="file-kind">
                            Тип файлу
                        </label>

                        <select id="file-kind">

                            <option value="attachments">
                                Вкладення завдань
                            </option>

                            <option value="versions">
                                Файли версій
                            </option>

                        </select>

                    </div>

                    <div>

                        <label for="file-project">
                            Проєкт
                        </label>

                        <select id="file-project">

                            <option value="">
                                Усі проєкти
                            </option>

                        </select>

                    </div>

                </div>

                <p id="file-count"
                   class="project-description">
                </p>

                <div id="file-list"
                     class="project-list">
                </div>

            </div>

        </section>
        `
    );

    // Створення модального вікна
    document.body.insertAdjacentHTML(
        'beforeend',
        `
        <dialog id="file-dialog"
                aria-labelledby="file-dialog-title">

            <form id="file-form">

                <div class="dialog-header">

                    <h2 id="file-dialog-title">
                        Завантаження файлу
                    </h2>

                    <button type="button"
                            class="close-button"
                            data-file-close
                            aria-label="Закрити">
                        ×
                    </button>

                </div>

                <label id="file-parent-label"
                       for="file-parent">
                    Завдання
                </label>

                <select id="file-parent"
                        required>
                </select>

                <label for="file-input">
                    Файл
                </label>

                <input type="file"
                       id="file-input"
                       required>

                <p class="project-description">

                    Максимальний розмір файлу — 10 МБ.

                </p>

                <p id="file-error"
                   class="error-message"
                   role="alert">
                </p>

                <div class="dialog-actions">

                    <button type="button"
                            class="secondary-button"
                            data-file-close>

                        Скасувати

                    </button>

                    <button type="submit"
                            class="primary-button"
                            id="file-save">

                        Завантажити

                    </button>

                </div>

            </form>

        </dialog>
        `
    );

    // Відновлення типу файлів до першого завантаження
    const savedKind = readFilter(
        kindKey,
        'attachments'
    );

    el('file-kind').value =
        Object.hasOwn(kinds, savedKind)
            ? savedKind
            : 'attachments';

    // Обробники подій
    document.addEventListener(
        'DOMContentLoaded',
        () => {

            nav.addEventListener(
                'click',
                load
            );
        }
    );

    el('file-kind').addEventListener(
        'change',
        () => {

            saveFilter(
                kindKey,
                el('file-kind').value
            );

            showMessage('');

            load();
        }
    );

    el('file-project').addEventListener(
        'change',
        () => {

            saveFilter(
                projectKey,
                el('file-project').value
            );

            render();
        }
    );

    el('file-upload').addEventListener(
        'click',
        openUpload
    );

    el('file-form').addEventListener(
        'submit',
        upload
    );

    el('file-dialog')
        .querySelectorAll('[data-file-close]')
        .forEach(b => {

            b.addEventListener(
                'click',
                () => {

                    if (!busy) {
                        el('file-dialog').close();
                    }
                }
            );
        });

    el('file-dialog').addEventListener(
        'cancel',
        event => {

            if (busy) {
                event.preventDefault();
            }
        }
    );

})();