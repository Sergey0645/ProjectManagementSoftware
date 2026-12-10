// Обробляє запити управління версіями програмного забезпечення та прив'язування до них завдань.
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import com.projectmanagement.model.SoftwareVersion;
import com.projectmanagement.service.VersionService;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;
import java.util.NoSuchElementException;

public class VersionController implements HttpHandler {

    private final VersionService service;

    public VersionController() {
        this(null);
    }

    public VersionController(Integer managerId) {
        service = new VersionService(managerId);
    }

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    private static final String BASE_PATH =
            "/api/versions";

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
                                    exchange,
                                    200,
                                    service.findAll()
                            );

                    case "POST" -> {

                        SoftwareVersion version =
                                readVersion(exchange);

                        if (version != null) {

                            sendJson(
                                    exchange,
                                    201,
                                    service.create(version)
                            );
                        }
                    }

                    default ->
                            methodNotAllowed(
                                    exchange,
                                    "GET, POST"
                            );
                }

            } else if (path.equals(BASE_PATH + "/tasks")) {

                if (method.equals("GET")) {

                    sendJson(
                            exchange,
                            200,
                            service.findTasks()
                    );

                } else {

                    methodNotAllowed(exchange, "GET");
                }

            } else if (
                    path.matches(
                            BASE_PATH + "/[0-9]+"
                    )
            ) {

                int id = Integer.parseInt(
                        path.substring(BASE_PATH.length() + 1)
                );

                switch (method) {

                    case "PUT" -> {

                        SoftwareVersion version =
                                readVersion(exchange);

                        if (version != null) {

                            sendJson(
                                    exchange,
                                    200,
                                    service.update(id, version)
                            );
                        }
                    }

                    case "DELETE" -> {

                        service.delete(id);

                        sendJson(
                                exchange,
                                200,
                                Map.of(
                                        "message",
                                        "Версію видалено"
                                )
                        );
                    }

                    default ->
                            methodNotAllowed(
                                    exchange,
                                    "PUT, DELETE"
                            );
                }

            } else if (
                    path.matches(
                            BASE_PATH +
                                    "/[0-9]+/tasks/[0-9]+"
                    )
            ) {

                String[] parts = path.split("/");

                int versionId =
                        Integer.parseInt(parts[3]);

                int taskId =
                        Integer.parseInt(parts[5]);

                switch (method) {

                    case "PUT" -> {

                        service.attachTask(versionId, taskId);

                        sendJson(
                                exchange,
                                200,
                                Map.of(
                                        "message",
                                        "Завдання прив'язано"
                                )
                        );
                    }

                    case "DELETE" -> {

                        service.detachTask(versionId, taskId);

                        sendJson(
                                exchange,
                                200,
                                Map.of(
                                        "message",
                                        "Зв'язок вилучено"
                                )
                        );
                    }

                    default ->
                            methodNotAllowed(
                                    exchange,
                                    "PUT, DELETE"
                            );
                }

            } else {

                sendJson(
                        exchange,
                        404,
                        Map.of(
                                "error",
                                "Сторінку не знайдено"
                        )
                );
            }

        } catch (JsonParseException e) {

            sendJson(
                    exchange,
                    400,
                    Map.of("error", "Некоректний JSON")
            );

        } catch (IllegalArgumentException e) {

            sendJson(
                    exchange,
                    400,
                    Map.of("error", e.getMessage())
            );

        } catch (NoSuchElementException e) {

            sendJson(
                    exchange,
                    404,
                    Map.of("error", e.getMessage())
            );

        } catch (IllegalStateException e) {

            sendJson(
                    exchange,
                    409,
                    Map.of("error", e.getMessage())
            );

        } catch (SQLIntegrityConstraintViolationException e) {

            sendJson(
                    exchange,
                    409,
                    Map.of(
                            "error",
                            "Операція порушує зв'язки між даними"
                    )
            );

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(
                    exchange,
                    500,
                    Map.of("error", "Помилка бази даних")
            );

        } finally {

            exchange.close();
        }
    }

    private SoftwareVersion readVersion(
            HttpExchange exchange
    ) throws IOException {

        String contentType = exchange.getRequestHeaders()
                .getFirst("Content-Type");

        if (contentType == null ||
                !contentType.split(";", 2)[0]
                        .trim()
                        .equalsIgnoreCase("application/json")) {

            sendJson(
                    exchange,
                    415,
                    Map.of(
                            "error",
                            "Необхідний формат JSON"
                    )
            );

            return null;
        }

        byte[] body = exchange.getRequestBody()
                .readNBytes(16385);

        if (body.length > 16384) {

            sendJson(
                    exchange,
                    413,
                    Map.of("error", "Запит занадто великий")
            );

            return null;
        }

        SoftwareVersion version = gson.fromJson(
                new String(body, StandardCharsets.UTF_8),
                SoftwareVersion.class
        );

        if (version == null) {

            throw new IllegalArgumentException(
                    "Не передано дані версії"
            );
        }

        return version;
    }

    private void methodNotAllowed(
            HttpExchange exchange,
            String allowed
    ) throws IOException {

        exchange.getResponseHeaders()
                .set("Allow", allowed);

        sendJson(
                exchange,
                405,
                Map.of(
                        "error",
                        "Метод не підтримується"
                )
        );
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
                "Cache-Control",
                "no-store"
        );

        exchange.sendResponseHeaders(
                status,
                bytes.length
        );

        try (var output = exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}