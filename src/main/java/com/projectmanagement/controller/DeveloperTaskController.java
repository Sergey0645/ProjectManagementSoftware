// Дозволяє розробнику переглядати власні завдання та змінювати лише їхні статуси
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;

import com.projectmanagement.repository.DeveloperTaskRepository;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;

public class DeveloperTaskController {

    private final DeveloperTaskRepository repository =
            new DeveloperTaskRepository();

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    public void handleForDeveloper(
            HttpExchange exchange,
            int userId
    ) throws IOException {

        try {

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            // Перегляд власних завдань

            if (path.equals("/api/tasks")
                    && method.equals("GET")) {

                sendJson(
                        exchange,
                        200,
                        repository.findAll(userId)
                );

                return;
            }

            // Зміна статусу власного завдання
            if (path.matches(
                    "/api/tasks/[1-9][0-9]*/status")
                    && method.equals("PUT")) {

                String[] parts = path.split("/");

                int taskId = Integer.parseInt(parts[3]);

                String contentType =
                        exchange.getRequestHeaders()
                                .getFirst("Content-Type");

                if (contentType == null ||
                        !contentType.split(";", 2)[0]
                                .trim()
                                .equalsIgnoreCase("application/json")) {

                    sendJson(exchange, 415, Map.of(
                            "error", "Необхідний формат JSON"
                    ));

                    return;
                }

                byte[] body =
                        exchange.getRequestBody()
                                .readNBytes(1025);

                if (body.length > 1024) {

                    sendJson(exchange, 413, Map.of(
                            "error", "Запит занадто великий"
                    ));

                    return;
                }

                var json = JsonParser.parseString(
                        new String(body, StandardCharsets.UTF_8)
                );

                if (!json.isJsonObject()) {

                    throw new IllegalArgumentException(
                            "Некоректні дані"
                    );
                }

                var object = json.getAsJsonObject();
                var status = object.get("status");

                if (object.size() != 1 ||
                        status == null ||
                        !status.isJsonPrimitive() ||
                        !status.getAsJsonPrimitive().isString()) {

                    throw new IllegalArgumentException(
                            "Дозволено змінювати лише статус"
                    );
                }

                boolean updated =
                        repository.updateStatus(
                                userId,
                                taskId,
                                status.getAsString()
                        );

                if (updated) {

                    sendJson(exchange, 200, Map.of(
                            "message",
                            "Статус завдання успішно змінено"
                    ));

                } else {

                    sendJson(exchange, 404, Map.of(
                            "error", "Завдання недоступне"
                    ));
                }

                return;
            }

            // Інші операції розробнику заборонено
            sendJson(exchange, 403, Map.of(
                    "error", "Недостатньо прав доступу"
            ));

        } catch (JsonParseException |
                 IllegalArgumentException e) {

            sendJson(exchange, 400, Map.of(
                    "error", "Некоректні дані або статус"
            ));

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(exchange, 500, Map.of(
                    "error", "Помилка бази даних"
            ));

        } finally {

            exchange.close();
        }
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
