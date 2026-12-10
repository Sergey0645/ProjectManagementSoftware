// Обробляє запити додавання, перегляду, зміни ролей та вилучення учасників команд.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.projectmanagement.model.TeamMember;
import com.projectmanagement.service.TeamMemberService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;
import java.util.NoSuchElementException;

public class TeamMemberController implements HttpHandler {

    private final TeamMemberService service =
            new TeamMemberService();

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    private static final String BASE_PATH =
            "/api/team-members";

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if (path.matches(BASE_PATH + "/[0-9]+")) {

                int teamId = Integer.parseInt(
                        path.substring(BASE_PATH.length() + 1)
                );

                switch (method) {

                    case "GET" ->
                            sendJson(exchange, 200,
                                    service.findByTeamId(teamId));

                    case "POST" -> {

                        TeamMember member = readMember(exchange);

                        if (member == null) {
                            return;
                        }

                        sendJson(exchange, 201,
                                service.create(teamId, member));
                    }

                    default ->
                            methodNotAllowed(exchange, "GET, POST");
                }

            } else if (path.matches(
                    BASE_PATH + "/[0-9]+/[0-9]+")) {

                String[] parts = path.substring(
                        BASE_PATH.length() + 1
                ).split("/");

                int teamId = Integer.parseInt(parts[0]);
                int userId = Integer.parseInt(parts[1]);

                switch (method) {

                    case "PUT" -> {

                        TeamMember member = readMember(exchange);

                        if (member == null) {
                            return;
                        }

                        if (service.updateRole(
                                teamId,
                                userId,
                                member.memberRole()
                        )) {

                            sendJson(exchange, 200,
                                    Map.of("message",
                                            "Роль учасника змінено"));

                        } else {

                            sendJson(exchange, 404,
                                    Map.of("error",
                                            "Учасника не знайдено"));
                        }
                    }

                    case "DELETE" -> {

                        if (service.delete(teamId, userId)) {

                            sendJson(exchange, 200,
                                    Map.of("message",
                                            "Учасника вилучено"));

                        } else {

                            sendJson(exchange, 404,
                                    Map.of("error",
                                            "Учасника не знайдено"));
                        }
                    }

                    default ->
                            methodNotAllowed(exchange, "PUT, DELETE");
                }

            } else {

                sendJson(exchange, 404,
                        Map.of("error", "Сторінку не знайдено"));
            }

        } catch (JsonParseException e) {

            sendJson(exchange, 400,
                    Map.of("error", "Некоректний JSON"));

        } catch (IllegalArgumentException e) {

            sendJson(exchange, 400,
                    Map.of("error", e.getMessage()));

        } catch (NoSuchElementException e) {

            sendJson(exchange, 404,
                    Map.of("error", e.getMessage()));

        } catch (SQLIntegrityConstraintViolationException e) {

            String message = e.getErrorCode() == 1062
                    ? "Цей користувач уже є учасником команди"
                    : "Операція неможлива через пов'язані дані";

            sendJson(exchange, 409,
                    Map.of("error", message));

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(exchange, 500,
                    Map.of("error", "Помилка бази даних"));

        } finally {

            exchange.close();
        }
    }

    private TeamMember readMember(HttpExchange exchange)
            throws IOException {

        String contentType = exchange
                .getRequestHeaders()
                .getFirst("Content-Type");

        if (contentType == null ||
                !contentType.split(";", 2)[0]
                        .trim()
                        .equalsIgnoreCase("application/json")) {

            sendJson(exchange, 415,
                    Map.of("error", "Необхідний формат JSON"));

            return null;
        }

        byte[] body = exchange.getRequestBody()
                .readNBytes(16385);

        if (body.length > 16384) {

            sendJson(exchange, 413,
                    Map.of("error", "Запит занадто великий"));

            return null;
        }

        String json = new String(
                body, StandardCharsets.UTF_8
        );

        TeamMember member = gson.fromJson(
                json, TeamMember.class
        );

        if (member == null) {

            throw new IllegalArgumentException(
                    "Вкажіть дані учасника"
            );
        }

        return member;
    }

    private void methodNotAllowed(
            HttpExchange exchange,
            String allowed
    ) throws IOException {

        exchange.getResponseHeaders().set("Allow", allowed);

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

        exchange.sendResponseHeaders(status, bytes.length);

        try (var output = exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}