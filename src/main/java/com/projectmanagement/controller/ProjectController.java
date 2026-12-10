// Обробляє запити створення, перегляду, редагування та видалення проєктів.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import com.projectmanagement.model.Project;
import com.projectmanagement.service.ProjectService;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;

public class ProjectController implements HttpHandler {

    private final ProjectService service =
            new ProjectService();

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    private static final String BASE_PATH =
            "/api/projects";

    // Отримання проєктів авторизованого керівника
    public void handleForManager(
            HttpExchange exchange,
            int managerId
    ) throws IOException {

        try {

            if (!BASE_PATH.equals(
                    exchange.getRequestURI().getPath())
                    || !"GET".equals(
                    exchange.getRequestMethod())) {

                sendJson(exchange, 403,
                        Map.of("error",
                                "Недостатньо прав доступу"));

                return;
            }

            sendJson(
                    exchange,
                    200,
                    service.findByManagerId(managerId)
            );

        } catch (SQLException e) {

            sendJson(exchange, 500,
                    Map.of("error", "Помилка бази даних"));

        } finally {

            exchange.close();
        }
    }

    // Управління проєктами адміністратора
    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            if (path.equals(BASE_PATH)) {

                switch (method) {

                    case "GET" -> sendJson(
                            exchange, 200, service.findAll()
                    );

                    case "POST" -> {

                        Project project = readProject(exchange);

                        if (project == null) {
                            return;
                        }

                        sendJson(
                                exchange,
                                201,
                                service.create(project)
                        );
                    }

                    default -> methodNotAllowed(
                            exchange, "GET, POST"
                    );
                }

            } else if (path.matches(
                    BASE_PATH + "/[0-9]+")) {

                int id = Integer.parseInt(
                        path.substring(BASE_PATH.length() + 1)
                );

                switch (method) {

                    case "PUT" -> {

                        Project project =
                                readProject(exchange);

                        if (project == null) {
                            return;
                        }

                        Project updated =
                                service.update(id, project);

                        if (updated == null) {

                            sendJson(exchange, 404,
                                    Map.of("error",
                                            "Проєкт не знайдено"));

                        } else {

                            sendJson(exchange, 200, updated);
                        }
                    }

                    case "DELETE" -> {

                        if (service.delete(id)) {

                            sendJson(exchange, 200,
                                    Map.of("message",
                                            "Проєкт видалено"));

                        } else {

                            sendJson(exchange, 404,
                                    Map.of("error",
                                            "Проєкт не знайдено"));
                        }
                    }

                    default -> methodNotAllowed(
                            exchange, "PUT, DELETE"
                    );
                }

            } else {

                sendJson(exchange, 404,
                        Map.of("error",
                                "Сторінку не знайдено"));
            }

        } catch (JsonParseException e) {

            sendJson(exchange, 400,
                    Map.of("error", "Некоректний JSON"));

        } catch (IllegalArgumentException e) {

            sendJson(exchange, 400,
                    Map.of("error",
                            e.getMessage() == null
                                    ? "Некоректні дані"
                                    : e.getMessage()));

        } catch (SQLIntegrityConstraintViolationException e) {

            if (exchange.getRequestMethod().equals("DELETE")) {

                sendJson(exchange, 409,
                        Map.of("error",
                                "Неможливо видалити проєкт, "
                                        + "оскільки він містить пов'язані дані"));

            } else {

                sendJson(exchange, 400,
                        Map.of("error",
                                "Некоректні пов'язані дані проєкту"));
            }

        } catch (SQLException e) {

            sendJson(exchange, 500,
                    Map.of("error", "Помилка бази даних"));

        } finally {

            exchange.close();
        }
    }

    private Project readProject(HttpExchange exchange)
            throws IOException {

        String contentType = exchange
                .getRequestHeaders()
                .getFirst("Content-Type");

        if (contentType == null
                || !contentType.split(";", 2)[0]
                .trim().equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error",
                            "Необхідний формат JSON"));

            return null;
        }

        byte[] body = exchange.getRequestBody()
                .readNBytes(16385);

        if (body.length > 16384) {

            sendJson(exchange, 413,
                    Map.of("error",
                            "Запит занадто великий"));

            return null;
        }

        Project project = gson.fromJson(
                new String(body, StandardCharsets.UTF_8),
                Project.class
        );

        if (project == null) {

            throw new IllegalArgumentException(
                    "Необхідно вказати дані проєкту"
            );
        }

        return project;
    }

    private void methodNotAllowed(
            HttpExchange exchange,
            String allowed
    ) throws IOException {

        exchange.getResponseHeaders()
                .set("Allow", allowed);

        sendJson(exchange, 405,
                Map.of("error",
                        "Метод не підтримується"));
    }

    private void sendJson(
            HttpExchange exchange,
            int status,
            Object data
    ) throws IOException {

        byte[] bytes = gson.toJson(data)
                .getBytes(StandardCharsets.UTF_8);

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

        try (var output = exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}
