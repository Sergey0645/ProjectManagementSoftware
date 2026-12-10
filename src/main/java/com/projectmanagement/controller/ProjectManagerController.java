// Обробляє запити адміністратора для призначення та зміни керівників проєктів.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import com.projectmanagement.service.ProjectManagerService;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.NoSuchElementException;

public class ProjectManagerController
        implements HttpHandler {

    private static final String BASE_PATH =
            "/api/project-managers";

    private final ProjectManagerService service =
            new ProjectManagerService();

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            // Отримання списку призначень
            if (BASE_PATH.equals(path)) {

                if (!"GET".equals(method)) {

                    methodNotAllowed(exchange, "GET");
                    return;
                }

                sendJson(
                        exchange, 200, service.findAll()
                );

                return;
            }

            // Призначення керівника проєкту
            if (path.matches(
                    BASE_PATH + "/[1-9][0-9]*")) {

                if (!"PUT".equals(method)) {

                    methodNotAllowed(exchange, "PUT");
                    return;
                }

                int projectId = Integer.parseInt(
                        path.substring(BASE_PATH.length() + 1)
                );

                assign(exchange, projectId);

                return;
            }

            sendJson(exchange, 404,
                    Map.of("error", "Сторінку не знайдено"));

        } catch (JsonParseException e) {

            sendJson(exchange, 400,
                    Map.of("error", "Некоректний JSON"));

        } catch (NoSuchElementException e) {

            sendJson(exchange, 404,
                    Map.of("error", "Проєкт не знайдено"));

        } catch (IllegalArgumentException e) {

            sendJson(exchange, 400,
                    Map.of("error", e.getMessage() == null
                            ? "Некоректні дані"
                            : e.getMessage()));

        } catch (SQLException e) {

            sendJson(exchange, 500,
                    Map.of("error", "Помилка бази даних"));

        } finally {

            exchange.close();
        }
    }

    private void assign(
            HttpExchange exchange,
            int projectId
    ) throws IOException, SQLException {

        String contentType =
                exchange.getRequestHeaders()
                        .getFirst("Content-Type");

        if (contentType == null
                || !contentType.split(";", 2)[0]
                .trim().equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error", "Необхідний формат JSON"));

            return;
        }

        byte[] body = exchange.getRequestBody()
                .readNBytes(4097);

        if (body.length > 4096) {

            sendJson(exchange, 413,
                    Map.of("error", "Запит занадто великий"));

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

        JsonObject data = json.getAsJsonObject();

        if (!data.has("managerId")) {

            throw new IllegalArgumentException(
                    "Вкажіть керівника проєкту"
            );
        }

        Integer managerId = null;

        if (!data.get("managerId").isJsonNull()) {

            if (!data.get("managerId").isJsonPrimitive()
                    || !data.getAsJsonPrimitive("managerId")
                    .isNumber()) {

                throw new IllegalArgumentException(
                        "Некоректний ID керівника"
                );
            }

            try {

                managerId = data.get("managerId")
                        .getAsBigDecimal()
                        .intValueExact();

            } catch (ArithmeticException |
                     NumberFormatException e) {

                throw new IllegalArgumentException(
                        "Некоректний ID керівника"
                );
            }
        }

        service.assign(projectId, managerId);

        sendJson(exchange, 200,
                Map.of("message",
                        "Призначення керівника збережено"));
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
