// Головний клас системи. Перевіряє підключення до MySQL, запускає HTTP-сервер на порту 8080, реєструє маршрути та
// організовує перевірку прав доступу.
package com.projectmanagement;

import com.google.gson.Gson;

import com.projectmanagement.config.DatabaseConnection;
import com.projectmanagement.controller.*;
import com.projectmanagement.repository.FileRepository.FileType;
import com.projectmanagement.repository.TaskRepository;
import com.projectmanagement.security.AuthenticatedUser;
import com.projectmanagement.security.SessionManager;
import com.projectmanagement.security.UserRole;
import com.projectmanagement.service.proxy.RealTaskService;
import com.projectmanagement.service.proxy.TaskServiceProxy;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;

public class Main {

    private static final Gson GSON = new Gson();

    private static final String ALLOWED_ORIGIN =
            "http://127.0.0.1:8080";

    private static final ManagerTeamController MANAGER_TEAMS =
            new ManagerTeamController();

    public static void main(String[] args) throws Exception {

        // Перевірка підключення до MySQL
        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            if (!connection.isValid(5)) {

                throw new SQLException(
                        "Помилка підключення до MySQL"
                );
            }

            System.out.println(
                    "Підключення до MySQL успішне."
            );

            System.out.println(
                    "База даних: " + connection.getCatalog()
            );
        }

        // Створення HTTP-сервера
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 8080),
                0
        );

        // Автентифікація та сесії
        SessionManager sessionManager =
                new SessionManager();

        AuthController authController =
                new AuthController(sessionManager);

        server.createContext(
                "/api/auth",
                authController
        );

        // Управління обліковими записами
        registerProtected(
                server,
                "/api/users",
                new AccountController(
                        authController,
                        sessionManager
                ),
                authController
        );

        // Призначення керівників
        registerProtected(
                server,
                "/api/project-managers",
                new ProjectManagerController(),
                authController
        );

        // Управління проєктами
        registerProtected(
                server,
                "/api/projects",
                new ProjectController(),
                authController
        );

        // Управління командами
        registerProtected(
                server,
                "/api/teams",
                new TeamController(),
                authController
        );

        // Управління учасниками команд
        registerProtected(
                server,
                "/api/team-members",
                new TeamMemberController(),
                authController
        );

        // Управління завданнями
        registerProtected(
                server,
                "/api/tasks",
                new TaskController(),
                authController
        );

        // Управління вимогами
        registerProtected(
                server,
                "/api/requirements",
                new RequirementController(),
                authController
        );

        // Управління ітераціями та плануванням
        IterationController iterationController =
                new IterationController();

        registerProtected(
                server,
                "/api/iterations",
                iterationController,
                authController
        );

        registerProtected(
                server,
                "/api/planning",
                iterationController,
                authController
        );

        // Управління версіями
        registerProtected(
                server,
                "/api/versions",
                new VersionController(),
                authController
        );

        // Управління вкладеннями
        registerProtected(
                server,
                "/api/attachments",
                new FileController(FileType.ATTACHMENT),
                authController
        );

        // Управління файлами версій
        registerProtected(
                server,
                "/api/version-files",
                new FileController(FileType.VERSION_FILE),
                authController
        );

        // Завантаження вебінтерфейсу
        server.createContext(
                "/",
                new StaticController()
        );

        // Запуск сервера
        server.start();

        System.out.println(
                "Project Management Software"
        );

        System.out.println(
                "Сервер успішно запущено."
        );

        System.out.println(
                "http://127.0.0.1:8080"
        );
    }

    // Реєстрація захищених маршрутів
    private static void registerProtected(
            HttpServer server,
            String path,
            HttpHandler handler,
            AuthController authController
    ) {

        server.createContext(path, exchange -> {

            exchange.getResponseHeaders()
                    .set("Cache-Control", "no-store");

            String method =
                    exchange.getRequestMethod();

            String requestPath =
                    exchange.getRequestURI().getPath();

            // Перевірка джерела запиту
            if (!"GET".equals(method)
                    && !"HEAD".equals(method)
                    && !ALLOWED_ORIGIN.equals(
                    exchange.getRequestHeaders()
                            .getFirst("Origin"))) {

                sendError(exchange, 403,
                        "Недозволене джерело запиту");

                return;
            }

            Optional<AuthenticatedUser> result;

            try {

                result = authController
                        .getCurrentUser(exchange);

            } catch (SQLException e) {

                sendError(exchange, 500,
                        "Помилка перевірки користувача");

                return;
            }

            // Перевірка автентифікації
            if (result.isEmpty()) {

                sendError(exchange, 401,
                        "Необхідно увійти в систему");

                return;
            }

            AuthenticatedUser user = result.get();

            // Адміністратор має повний доступ
            if (user.role() == UserRole.ADMIN) {

                handler.handle(exchange);

                return;
            }

            // Повноваження керівника проєкту
            if (user.role() == UserRole.PROJECT_MANAGER) {

                // Перегляд власних проєктів
                if (handler instanceof ProjectController controller
                        && "GET".equals(method)
                        && "/api/projects".equals(requestPath)) {

                    controller.handleForManager(
                            exchange, user.id()
                    );

                    return;
                }

                // Версії власних проєктів
                if (handler instanceof VersionController) {

                    new VersionController(
                            user.id()
                    ).handle(exchange);

                    return;
                }

// Вкладення та файли версій власних проєктів
                if (handler instanceof FileController) {

                    FileType type =
                            path.equals("/api/attachments")
                                    ? FileType.ATTACHMENT
                                    : FileType.VERSION_FILE;

                    new FileController(
                            type,
                            user.id()
                    ).handle(exchange);

                    return;
                }

                // Вимоги власних проєктів
                if (handler instanceof RequirementController) {

                    new RequirementController(
                            user.id()
                    ).handle(exchange);

                    return;
                }

// Ітерації та планування власних проєктів
                if (handler instanceof IterationController) {

                    new IterationController(
                            user.id()
                    ).handle(exchange);

                    return;
                }

                // Управління завданнями власних проєктів
                if (handler instanceof TaskController) {

                    TaskController managerTasks =
                            new TaskController(
                                    new TaskServiceProxy(
                                            () -> new RealTaskService(
                                                    new TaskRepository(
                                                            user.id()
                                                    )
                                            )
                                    )
                            );

                    managerTasks.handle(exchange);

                    return;
                }

                // Перегляд доступних команд та розробників
                if (handler instanceof TeamController
                        || handler instanceof TeamMemberController) {

                    MANAGER_TEAMS.handleForManager(
                            exchange, user.id()
                    );

                    return;
                }
            }

            // Повноваження розробника
            if (user.role() == UserRole.DEVELOPER) {

                // Робота з власними завданнями

                if (handler instanceof TaskController) {

                    new DeveloperTaskController()
                            .handleForDeveloper(
                                    exchange, user.id()
                            );

                    return;
                }

                // Робота з вкладеннями власних завдань
                if (handler instanceof FileController
                        && path.equals("/api/attachments")) {

                    if (method.equals("GET")
                            || method.equals("POST")) {

                        FileController.forDeveloper(
                                user.id()
                        ).handle(exchange);

                    } else {

                        sendError(
                                exchange,
                                403,
                                "Недостатньо прав доступу"
                        );
                    }

                    return;
                }
            }
            // Інші повноваження поки обмежені
            sendError(exchange, 403,
                    "Недостатньо прав доступу");
        });
    }

    // Формування повідомлень про помилки
    private static void sendError(
            HttpExchange exchange,
            int status,
            String message
    ) throws IOException {

        try {

            byte[] bytes = GSON.toJson(
                    Map.of("error", message)
            ).getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            exchange.getResponseHeaders().set(
                    "Cache-Control", "no-store"
            );

            exchange.sendResponseHeaders(
                    status, bytes.length
            );

            try (var output =
                         exchange.getResponseBody()) {

                output.write(bytes);
            }

        } finally {

            exchange.close();
        }
    }
}
