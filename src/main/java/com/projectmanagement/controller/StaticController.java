// Передає браузеру статичні файли клієнтської частини: HTML, CSS та JavaScript.
package com.projectmanagement.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class StaticController implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            if (!exchange.getRequestMethod().equals("GET")) {

                exchange.getResponseHeaders()
                        .set("Allow", "GET");

                sendResponse(exchange, 405,
                        "Метод не підтримується");

                return;
            }

            String path = exchange.getRequestURI().getPath();

            String file;
            String contentType;

            switch (path) {

                case "/", "/index.html" -> {

                    file = "/static/index.html";

                    contentType =
                            "text/html; charset=UTF-8";
                }

                case "/style.css" -> {

                    file = "/static/style.css";

                    contentType =
                            "text/css; charset=UTF-8";
                }

                case "/app.js",
                     "/auth.js",
                     "/management.js",
                     "/tasks.js",
                     "/planning.js",
                     "/releases.js",
                     "/files.js",
                     "/users.js" -> {

                    file = "/static" + path;

                    contentType =
                            "text/javascript; charset=UTF-8";
                }

                default -> {

                    sendResponse(exchange, 404,
                            "Сторінку не знайдено");

                    return;
                }
            }

            try (InputStream input =
                         getClass().getResourceAsStream(file)) {

                if (input == null) {

                    sendResponse(exchange, 404,
                            "Файл не знайдено");

                    return;
                }

                byte[] bytes = input.readAllBytes();

                exchange.getResponseHeaders()
                        .set("Content-Type", contentType);

                exchange.getResponseHeaders()
                        .set("Cache-Control", "no-cache");

                exchange.sendResponseHeaders(
                        200, bytes.length
                );

                try (var output =
                             exchange.getResponseBody()) {

                    output.write(bytes);
                }
            }

        } finally {

            exchange.close();
        }
    }

    private void sendResponse(
            HttpExchange exchange,
            int status,
            String message
    ) throws IOException {

        byte[] bytes =
                message.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "text/plain; charset=UTF-8"
        );

        exchange.sendResponseHeaders(
                status, bytes.length
        );

        try (var output =
                     exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}
