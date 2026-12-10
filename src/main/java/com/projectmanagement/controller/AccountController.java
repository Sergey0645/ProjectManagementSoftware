// Обробляє запити адміністратора для перегляду, створення та редагування облікових записів користувачів
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import com.projectmanagement.security.AuthenticatedUser;
import com.projectmanagement.security.SessionManager;
import com.projectmanagement.security.UserRole;
import com.projectmanagement.service.AccountService;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

public class AccountController implements HttpHandler {

    private final AccountService service =
            new AccountService();

    private final Gson gson = new Gson();

    private final AuthController authController;
    private final SessionManager sessionManager;

    public AccountController(
            AuthController authController,
            SessionManager sessionManager
    ) {

        this.authController = authController;
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            Optional<AuthenticatedUser> result =
                    authController.getCurrentUser(exchange);

            if (result.isEmpty()) {

                sendJson(exchange, 401,
                        Map.of("error", "Необхідно увійти в систему"));

                return;
            }

            AuthenticatedUser actor = result.get();

            if (actor.role() != UserRole.ADMIN) {

                sendJson(exchange, 403,
                        Map.of("error", "Недостатньо прав доступу"));

                return;
            }

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            if ("/api/users".equals(path)
                    || "/api/users/".equals(path)) {

                switch (method) {

                    case "GET" -> sendJson(
                            exchange, 200, service.findAll()
                    );

                    case "POST" -> create(exchange);

                    default -> methodNotAllowed(
                            exchange, "GET, POST"
                    );
                }

            } else if (path.matches(
                    "/api/users/[1-9][0-9]*")) {

                int id = Integer.parseInt(
                        path.substring("/api/users/".length())
                );

                if (!"PUT".equals(method)) {

                    methodNotAllowed(exchange, "PUT");

                    return;
                }

                update(exchange, actor.id(), id);

            } else {

                sendJson(exchange, 404,
                        Map.of("error", "Сторінку не знайдено"));
            }

        } catch (JsonParseException e) {

            sendJson(exchange, 400,
                    Map.of("error", "Некоректний формат JSON"));

        } catch (NoSuchElementException e) {

            sendJson(exchange, 404,
                    Map.of("error", "Користувача не знайдено"));

        } catch (SecurityException e) {

            sendJson(exchange, 403,
                    Map.of("error", "Недостатньо прав доступу"));

        } catch (IllegalArgumentException e) {

            sendJson(exchange, 400,
                    Map.of("error", e.getMessage() == null
                            ? "Некоректні дані"
                            : e.getMessage()));

        } catch (SQLException e) {

            if (e.getErrorCode() == 1062) {

                sendJson(exchange, 409,
                        Map.of("error",
                                "Користувач із такою поштою вже існує"));

            } else {

                sendJson(exchange, 500,
                        Map.of("error", "Помилка бази даних"));
            }

        } finally {

            exchange.close();
        }
    }

    private void create(HttpExchange exchange)
            throws IOException, SQLException {

        JsonObject data = readBody(exchange);

        if (data == null) return;

        var user = service.create(
                readString(data, "fullName"),
                readString(data, "email"),
                readString(data, "password"),
                readString(data, "role")
        );

        sendJson(exchange, 201, user);
    }

    private void update(
            HttpExchange exchange,
            int actorId,
            int id
    ) throws IOException, SQLException {

        JsonObject data = readBody(exchange);

        if (data == null) return;

        if (!data.has("active")
                || !data.get("active").isJsonPrimitive()
                || !data.getAsJsonPrimitive("active").isBoolean()) {

            throw new IllegalArgumentException(
                    "Вкажіть стан облікового запису"
            );
        }

        String password = readString(data, "password");

        if (data.has("password")
                && !data.get("password").isJsonNull()
                && password == null) {

            throw new IllegalArgumentException(
                    "Некоректний формат пароля"
            );
        }

        var user = service.update(
                actorId,
                id,
                readString(data, "fullName"),
                readString(data, "email"),
                password,
                readString(data, "role"),
                data.get("active").getAsBoolean()
        );

        // Відкликання попередніх сесій користувача
        sessionManager.invalidateUser(id);

        sendJson(exchange, 200, user);
    }

    private JsonObject readBody(HttpExchange exchange)
            throws IOException {

        String contentType =
                exchange.getRequestHeaders()
                        .getFirst("Content-Type");

        if (contentType == null
                || !contentType.split(";", 2)[0]
                .trim().equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error", "Необхідний формат JSON"));

            return null;
        }

        byte[] body = exchange.getRequestBody()
                .readNBytes(8193);

        if (body.length > 8192) {

            sendJson(exchange, 413,
                    Map.of("error", "Запит занадто великий"));

            return null;
        }

        var json = JsonParser.parseString(
                new String(body, StandardCharsets.UTF_8)
        );

        if (!json.isJsonObject()) {

            throw new IllegalArgumentException(
                    "Некоректні дані користувача"
            );
        }

        return json.getAsJsonObject();
    }

    private String readString(
            JsonObject data,
            String key
    ) {

        if (!data.has(key)
                || !data.get(key).isJsonPrimitive()
                || !data.get(key)
                .getAsJsonPrimitive().isString()) {

            return null;
        }

        return data.get(key).getAsString();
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

        exchange.getResponseHeaders()
                .set("Cache-Control", "no-store");

        exchange.sendResponseHeaders(status, bytes.length);

        try (var output = exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}
