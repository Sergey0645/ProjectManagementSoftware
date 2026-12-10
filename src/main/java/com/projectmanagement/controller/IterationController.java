// Обробляє запити управління спринтами, ітераціями та плануванням завдань проєкту.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.projectmanagement.model.Iteration;
import com.projectmanagement.service.IterationService;
import com.projectmanagement.service.PlanningService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.NoSuchElementException;

public class IterationController implements HttpHandler {

    private final Gson gson = new GsonBuilder()
            .serializeNulls()
            .create();

    private final IterationService iterationService;
    private final PlanningService planningService;

    public IterationController() {
        this(null);
    }

    public IterationController(Integer managerId) {

        iterationService =
                new IterationService(managerId);

        planningService =
                new PlanningService(managerId);
    }

    private record StatusRequest(String status) {
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String method = exchange.getRequestMethod();

            String path =
                    exchange.getRequestURI().getPath();

            String[] parts = path.split("/");

            if (path.equals("/api/iterations")) {

                if ("POST".equals(method)) {

                    Iteration iteration =
                            readBody(exchange, Iteration.class);

                    send(
                            exchange,
                            201,
                            iterationService.create(iteration)
                    );

                } else if ("GET".equals(method)) {

                    String query =
                            exchange.getRequestURI().getQuery();

                    if (query == null
                            || !query.startsWith("projectId=")) {

                        throw new IllegalArgumentException(
                                "Передайте projectId"
                        );
                    }

                    int projectId = parseId(
                            query.substring("projectId=".length())
                    );

                    send(
                            exchange,
                            200,
                            iterationService.findByProject(projectId)
                    );

                } else {

                    methodNotAllowed(exchange);
                }

                return;
            }

            // Редагування та видалення ітерацій
            if (parts.length == 4
                    && path.startsWith("/api/iterations/")) {

                int id = parseId(parts[3]);

                switch (method) {

                    case "PUT" -> {

                        Iteration iteration =
                                readBody(exchange, Iteration.class);

                        send(
                                exchange,
                                200,
                                iterationService.update(id, iteration)
                        );
                    }

                    case "DELETE" -> {

                        iterationService.delete(id);

                        send(
                                exchange,
                                200,
                                Map.of(
                                        "message",
                                        "Ітерацію видалено"
                                )
                        );
                    }

                    default -> methodNotAllowed(exchange);
                }

                return;
            }

            // Прив'язування та відв'язування завдань
            if (parts.length == 6
                    && path.startsWith("/api/iterations/")
                    && "tasks".equals(parts[4])) {

                int iterationId = parseId(parts[3]);
                int taskId = parseId(parts[5]);

                switch (method) {

                    case "PUT" -> {

                        iterationService.attachTask(
                                iterationId,
                                taskId
                        );

                        send(
                                exchange,
                                200,
                                Map.of(
                                        "message",
                                        "Завдання додано до ітерації"
                                )
                        );
                    }

                    case "DELETE" -> {

                        iterationService.detachTask(
                                iterationId,
                                taskId
                        );

                        send(
                                exchange,
                                200,
                                Map.of(
                                        "message",
                                        "Завдання відв'язано"
                                )
                        );
                    }

                    default -> methodNotAllowed(exchange);
                }

                return;
            }

            // Отримання плану проєкту
            if (parts.length == 4
                    && path.startsWith("/api/planning/")) {

                if (!"GET".equals(method)) {

                    methodNotAllowed(exchange);
                    return;
                }

                int projectId = parseId(parts[3]);

                send(
                        exchange,
                        200,
                        planningService.getPlan(projectId)
                );

                return;
            }

            // Зміна статусу на Kanban-дошці
            if (parts.length == 6
                    && path.startsWith("/api/planning/")
                    && "tasks".equals(parts[4])) {

                if (!"PUT".equals(method)) {

                    methodNotAllowed(exchange);
                    return;
                }

                int projectId = parseId(parts[3]);
                int taskId = parseId(parts[5]);

                StatusRequest request =
                        readBody(exchange, StatusRequest.class);

                if (request == null) {

                    throw new IllegalArgumentException(
                            "Передайте статус завдання"
                    );
                }

                planningService.updateTaskStatus(
                        projectId,
                        taskId,
                        request.status()
                );

                send(
                        exchange,
                        200,
                        Map.of(
                                "message",
                                "Статус завдання змінено"
                        )
                );

                return;
            }

            send(
                    exchange,
                    404,
                    Map.of("error", "Маршрут не знайдено")
            );

        } catch (JsonSyntaxException exception) {

            send(
                    exchange,
                    400,
                    Map.of("error", "Некоректний JSON")
            );

        } catch (IllegalArgumentException exception) {

            send(
                    exchange,
                    400,
                    Map.of("error", exception.getMessage())
            );

        } catch (NoSuchElementException exception) {

            send(
                    exchange,
                    404,
                    Map.of("error", exception.getMessage())
            );

        } catch (IllegalStateException exception) {

            send(
                    exchange,
                    409,
                    Map.of("error", exception.getMessage())
            );

        } catch (SQLException exception) {

            exception.printStackTrace();

            send(
                    exchange,
                    500,
                    Map.of("error", "Помилка бази даних")
            );

        } finally {

            exchange.close();
        }
    }

    private int parseId(String value) {

        try {

            int id = Integer.parseInt(value);

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException exception) {

            throw new IllegalArgumentException(
                    "Некоректний ідентифікатор"
            );
        }
    }

    private <T> T readBody(
            HttpExchange exchange,
            Class<T> type
    ) throws IOException {

        String json = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        return gson.fromJson(json, type);
    }

    private void methodNotAllowed(HttpExchange exchange)
            throws IOException {

        send(
                exchange,
                405,
                Map.of("error", "Метод не підтримується")
        );
    }

    private void send(
            HttpExchange exchange,
            int status,
            Object data
    ) throws IOException {

        byte[] response = gson.toJson(data)
                .getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(
                status,
                response.length
        );

        exchange.getResponseBody().write(response);
    }
}