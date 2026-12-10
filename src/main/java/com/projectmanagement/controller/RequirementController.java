// Обробляє запити управління вимогами проєктів та їхніми зв'язками із завданнями.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.projectmanagement.model.Requirement;
import com.projectmanagement.service.RequirementService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;

public class RequirementController implements HttpHandler {

    private static final String BASE_PATH =
            "/api/requirements";

    private final RequirementService service;

    public RequirementController() {
        this(null);
    }

    public RequirementController(Integer managerId) {
        service = new RequirementService(managerId);
    }

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if (path.equals(BASE_PATH)) {

                switch (method) {

                    case "GET" ->
                            sendJson(
                                    exchange, 200,
                                    service.findAll()
                            );

                    case "POST" -> {

                        Requirement r = readRequirement(exchange);

                        if (r != null) {

                            sendJson(
                                    exchange, 201,
                                    service.create(r)
                            );
                        }
                    }

                    default ->
                            methodNotAllowed(
                                    exchange, "GET, POST"
                            );
                }

            } else if (path.matches(
                    BASE_PATH + "/[0-9]+"
            )) {

                int id = Integer.parseInt(
                        path.substring(BASE_PATH.length() + 1)
                );

                switch (method) {

                    case "PUT" -> {

                        Requirement r = readRequirement(exchange);

                        if (r == null) {
                            return;
                        }

                        Requirement updated =
                                service.update(id, r);

                        if (updated == null) {

                            sendJson(exchange, 404,
                                    Map.of("error",
                                            "Вимогу не знайдено"));

                        } else {

                            sendJson(exchange, 200, updated);
                        }
                    }

                    case "DELETE" -> {

                        if (service.delete(id)) {

                            sendJson(exchange, 200,
                                    Map.of("message",
                                            "Вимогу видалено"));

                        } else {

                            sendJson(exchange, 404,
                                    Map.of("error",
                                            "Вимогу не знайдено"));
                        }
                    }

                    default ->
                            methodNotAllowed(
                                    exchange, "PUT, DELETE"
                            );
                }

            } else if (path.matches(
                    BASE_PATH + "/[0-9]+/tasks/[0-9]+"
            )) {

                String[] parts = path.substring(
                        BASE_PATH.length() + 1
                ).split("/");

                int requirementId =
                        Integer.parseInt(parts[0]);

                int taskId =
                        Integer.parseInt(parts[2]);

                switch (method) {

                    case "PUT" -> {

                        service.changeLink(
                                requirementId,
                                taskId,
                                true
                        );

                        sendJson(exchange, 200,
                                Map.of("message",
                                        "Завдання прив'язано"));
                    }

                    case "DELETE" -> {

                        service.changeLink(
                                requirementId,
                                taskId,
                                false
                        );

                        sendJson(exchange, 200,
                                Map.of("message",
                                        "Зв'язок вилучено"));
                    }

                    default ->
                            methodNotAllowed(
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
                    Map.of("error", e.getMessage()));

        } catch (IllegalStateException e) {

            sendJson(exchange, 409,
                    Map.of("error", e.getMessage()));

        } catch (SQLIntegrityConstraintViolationException e) {

            sendJson(exchange, 409,
                    Map.of("error",
                            "Операція порушує зв'язки між даними"));

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(exchange, 500,
                    Map.of("error", "Помилка бази даних"));

        } finally {

            exchange.close();
        }
    }

    private Requirement readRequirement(
            HttpExchange exchange
    ) throws IOException {

        String contentType =
                exchange.getRequestHeaders()
                        .getFirst("Content-Type");

        if (contentType == null ||
                !contentType.split(";", 2)[0]
                        .trim()
                        .equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error", "Необхідний формат JSON"));

            return null;
        }

        byte[] body =
                exchange.getRequestBody().readNBytes(16385);

        if (body.length > 16384) {

            sendJson(exchange, 413,
                    Map.of("error", "Запит занадто великий"));

            return null;
        }

        Requirement requirement = gson.fromJson(
                new String(body, StandardCharsets.UTF_8),
                Requirement.class
        );

        if (requirement == null) {

            throw new IllegalArgumentException(
                    "Необхідно вказати дані вимоги"
            );
        }

        return requirement;
    }

    private void methodNotAllowed(
            HttpExchange exchange,
            String allowed
    ) throws IOException {

        exchange.getResponseHeaders()
                .set("Allow", allowed);

        sendJson(exchange, 405,
                Map.of("error", "Метод не підтримується"));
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