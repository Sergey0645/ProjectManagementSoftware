// Обробляє вхід, вихід із системи та визначення поточного авторизованого користувача
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import com.projectmanagement.security.AuthenticatedUser;
import com.projectmanagement.security.SessionManager;
import com.projectmanagement.service.AuthService;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public class AuthController implements HttpHandler {

    private static final String COOKIE_NAME =
            "PROJECTHUB_SESSION";

    private static final String BASE_PATH =
            "/api/auth";

    private static final String ALLOWED_ORIGIN =
            "http://127.0.0.1:8080";

    private static final int SESSION_MAX_AGE =
            8 * 60 * 60;

    private final AuthService authService =
            new AuthService();

    private final SessionManager sessionManager;

    private final Gson gson = new Gson();

    public AuthController(SessionManager sessionManager) {

        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            if ("POST".equals(method)
                    && !ALLOWED_ORIGIN.equals(
                    exchange.getRequestHeaders()
                            .getFirst("Origin"))) {

                sendJson(exchange, 403,
                        Map.of("error",
                                "Недозволене джерело запиту"));

                return;
            }

            switch (path) {

                case BASE_PATH + "/login" -> {

                    if (!"POST".equals(method)) {
                        methodNotAllowed(exchange, "POST");
                        return;
                    }

                    login(exchange);
                }

                case BASE_PATH + "/me" -> {

                    if (!"GET".equals(method)) {
                        methodNotAllowed(exchange, "GET");
                        return;
                    }

                    me(exchange);
                }

                case BASE_PATH + "/logout" -> {

                    if (!"POST".equals(method)) {
                        methodNotAllowed(exchange, "POST");
                        return;
                    }

                    logout(exchange);
                }

                default -> sendJson(exchange, 404,
                        Map.of("error",
                                "Сторінку не знайдено"));
            }

        } catch (JsonParseException |
                 IllegalArgumentException e) {

            sendJson(exchange, 400,
                    Map.of("error",
                            "Некоректні дані запиту"));

        } catch (SQLException e) {

            sendJson(exchange, 500,
                    Map.of("error",
                            "Помилка бази даних"));

        } finally {

            exchange.close();
        }
    }

    private void login(HttpExchange exchange)
            throws IOException, SQLException {

        String contentType = exchange.getRequestHeaders()
                .getFirst("Content-Type");

        if (contentType == null
                || !contentType.split(";", 2)[0]
                .trim().equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error",
                            "Необхідний формат JSON"));

            return;
        }

        byte[] body = exchange.getRequestBody()
                .readNBytes(8193);

        if (body.length > 8192) {

            sendJson(exchange, 413,
                    Map.of("error",
                            "Запит занадто великий"));

            return;
        }

        var json = JsonParser.parseString(
                new String(body, StandardCharsets.UTF_8)
        );

        if (!json.isJsonObject()) {

            sendJson(exchange, 400,
                    Map.of("error",
                            "Некоректні дані входу"));

            return;
        }

        JsonObject data = json.getAsJsonObject();

        String email = readString(data, "email");
        String password = readString(data, "password");

        Optional<AuthenticatedUser> result =
                authService.login(email, password);

        if (result.isEmpty()) {

            sendJson(exchange, 401,
                    Map.of("error",
                            "Неправильний email або пароль"));

            return;
        }

        AuthenticatedUser user = result.get();

        sessionManager.invalidate(readToken(exchange));

        String token = sessionManager.create(user.id());

        exchange.getResponseHeaders().add(
                "Set-Cookie",
                COOKIE_NAME + "=" + token
                        + "; Path=/"
                        + "; HttpOnly"
                        + "; SameSite=Strict"
                        + "; Max-Age=" + SESSION_MAX_AGE
        );

        sendJson(exchange, 200, user);
    }

    private void me(HttpExchange exchange)
            throws IOException, SQLException {

        Optional<AuthenticatedUser> user =
                getCurrentUser(exchange);

        if (user.isEmpty()) {

            sendJson(exchange, 401,
                    Map.of("error",
                            "Необхідно увійти в систему"));

            return;
        }

        sendJson(exchange, 200, user.get());
    }

    private void logout(HttpExchange exchange)
            throws IOException {

        String token = readToken(exchange);

        sessionManager.invalidate(token);

        exchange.getResponseHeaders().add(
                "Set-Cookie",
                COOKIE_NAME + "="
                        + "; Path=/"
                        + "; HttpOnly"
                        + "; SameSite=Strict"
                        + "; Max-Age=0"
        );

        sendJson(exchange, 200,
                Map.of("message",
                        "Ви вийшли із системи"));
    }

    public Optional<AuthenticatedUser> getCurrentUser(
            HttpExchange exchange
    ) throws SQLException {

        String token = readToken(exchange);

        OptionalInt userId =
                sessionManager.findUserId(token);

        if (userId.isEmpty()) {
            return Optional.empty();
        }

        Optional<AuthenticatedUser> user =
                authService.findActiveUser(
                        userId.getAsInt()
                );

        if (user.isEmpty()) {
            sessionManager.invalidate(token);
        }

        return user;
    }

    private String readToken(HttpExchange exchange) {

        var cookies = exchange.getRequestHeaders()
                .get("Cookie");

        if (cookies == null) {
            return null;
        }

        for (String header : cookies) {

            for (String cookie : header.split(";")) {

                String[] parts =
                        cookie.trim().split("=", 2);

                if (parts.length == 2
                        && COOKIE_NAME.equals(parts[0])) {

                    return parts[1];
                }
            }
        }

        return null;
    }

    private String readString(
            JsonObject data,
            String key
    ) {

        if (!data.has(key)
                || !data.get(key).isJsonPrimitive()
                || !data.get(key).getAsJsonPrimitive()
                .isString()) {

            return null;
        }

        return data.get(key).getAsString();
    }

    private void methodNotAllowed(
            HttpExchange exchange,
            String allowed
    ) throws IOException {

        exchange.getResponseHeaders().set(
                "Allow", allowed
        );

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
