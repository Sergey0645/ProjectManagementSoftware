// Забезпечує керівнику перегляд доступних команд, додавання та вилучення розробників.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import com.projectmanagement.repository.ManagerTeamRepository;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;

public class ManagerTeamController {

    private final ManagerTeamRepository repository =
            new ManagerTeamRepository();

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    private static final String BASE =
            "/api/team-members/";

    public void handleForManager(
            HttpExchange exchange,
            int managerId
    ) throws IOException {

        try {

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            // Перегляд команд
            if (path.equals("/api/teams")
                    && method.equals("GET")) {

                sendJson(
                        exchange,
                        200,
                        repository.findTeams(managerId)
                );

                return;
            }

            // Перегляд повного складу команди
            if (path.matches(BASE + "[1-9][0-9]*/roster")
                    && method.equals("GET")) {

                int teamId = Integer.parseInt(
                        path.substring(
                                BASE.length(),
                                path.length() - 7
                        )
                );

                sendJson(
                        exchange,
                        200,
                        repository.findRoster(managerId, teamId)
                );

                return;
            }

            if (path.matches(BASE + "[1-9][0-9]*")) {

                int teamId = Integer.parseInt(
                        path.substring(BASE.length())
                );

                // Отримання виконавців завдань
                if (method.equals("GET")) {

                    sendJson(
                            exchange,
                            200,
                            repository.findDevelopers(
                                    managerId, teamId
                            )
                    );

                    return;
                }

                // Додавання розробника
                if (method.equals("POST")) {

                    String email = readEmail(exchange);

                    if (email == null) return;

                    if (!repository.addDeveloper(
                            managerId, teamId, email)) {

                        sendJson(exchange, 403,
                                Map.of("error",
                                        "Команда або активний розробник недоступні"));

                    } else {

                        sendJson(exchange, 201,
                                Map.of("message",
                                        "Розробника додано"));
                    }

                    return;
                }
            }

            // Вилучення розробника
            if (path.matches(
                    BASE + "[1-9][0-9]*/[1-9][0-9]*")
                    && method.equals("DELETE")) {

                String[] ids =
                        path.substring(BASE.length()).split("/");

                if (!repository.removeDeveloper(
                        managerId,
                        Integer.parseInt(ids[0]),
                        Integer.parseInt(ids[1]))) {

                    sendJson(exchange, 409,
                            Map.of("error",
                                    "Вилучення недоступне. "
                                            + "Перевірте права та призначені завдання"));

                } else {

                    sendJson(exchange, 200,
                            Map.of("message",
                                    "Розробника вилучено з команди"));
                }

                return;
            }

            sendJson(exchange, 403,
                    Map.of("error",
                            "Недостатньо прав доступу"));

        } catch (JsonParseException |
                 IllegalArgumentException e) {

            sendJson(exchange, 400,
                    Map.of("error", "Некоректні дані"));

        } catch (SQLException e) {

            if (e.getErrorCode() == 1062) {

                sendJson(exchange, 409,
                        Map.of("error",
                                "Розробник уже входить до команди"));

            } else {

                sendJson(exchange, 500,
                        Map.of("error", "Помилка бази даних"));
            }

        } finally {

            exchange.close();
        }
    }

    private String readEmail(HttpExchange exchange)
            throws IOException {

        String type = exchange
                .getRequestHeaders()
                .getFirst("Content-Type");

        if (type == null
                || !type.split(";", 2)[0]
                .trim().equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error",
                            "Необхідний формат JSON"));

            return null;
        }

        byte[] body =
                exchange.getRequestBody().readNBytes(4097);

        if (body.length > 4096) {

            sendJson(exchange, 413,
                    Map.of("error",
                            "Запит занадто великий"));

            return null;
        }

        var json = JsonParser.parseString(
                new String(body, StandardCharsets.UTF_8)
        );

        if (!json.isJsonObject()) {

            throw new IllegalArgumentException();
        }

        var email = json.getAsJsonObject().get("email");

        if (email == null
                || !email.isJsonPrimitive()
                || !email.getAsJsonPrimitive().isString()) {

            throw new IllegalArgumentException();
        }

        return email.getAsString();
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
