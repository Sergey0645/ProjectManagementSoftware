// Обробляє HTTP-запити для перегляду,завантаження,скачування та видалення файлів
package com.projectmanagement.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.projectmanagement.model.StoredFile;
import com.projectmanagement.repository.FileRepository.FileType;
import com.projectmanagement.service.FileService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

public class FileController implements HttpHandler {

    private final FileType type;
    private final String basePath;

    private final FileService service;

    private final Gson gson =
            new GsonBuilder().serializeNulls().create();

    public FileController(FileType type) {
        this(type, (Integer) null);
    }

    public FileController(
            FileType type,
            Integer managerId
    ) {

        this(type, new FileService(managerId));
    }

    public static FileController forDeveloper(int userId) {

        return new FileController(

                FileType.ATTACHMENT,

                FileService.forDeveloper(userId)
        );
    }

    private FileController(
            FileType type,
            FileService service
    ) {

        this.service = service;

        this.type = type;

        this.basePath =
                type == FileType.ATTACHMENT
                        ? "/api/attachments"
                        : "/api/version-files";
    }

    @Override
    public void handle(HttpExchange exchange)
            throws IOException {

        try {

            String path =
                    exchange.getRequestURI().getPath();

            String method =
                    exchange.getRequestMethod();

            if (path.equals(basePath)) {

                switch (method) {

                    case "GET" -> sendJson(
                            exchange,
                            200,
                            service.findAll(type)
                                    .stream()
                                    .map(this::toFileInfo)
                                    .toList()
                    );

                    case "POST" -> upload(exchange);

                    default -> methodNotAllowed(
                            exchange, "GET, POST"
                    );
                }

            } else if (path.matches(
                    basePath + "/[0-9]+/download"
            )) {

                if (!method.equals("GET")) {

                    methodNotAllowed(exchange, "GET");

                    return;
                }

                String value = path.substring(
                        basePath.length() + 1,
                        path.length() - "/download".length()
                );

                download(
                        exchange,
                        Integer.parseInt(value)
                );

            } else if (path.matches(
                    basePath + "/[0-9]+"
            )) {

                int id = Integer.parseInt(
                        path.substring(
                                basePath.length() + 1
                        )
                );

                switch (method) {

                    case "GET" -> sendJson(
                            exchange,
                            200,
                            toFileInfo(
                                    service.getFile(type, id)
                            )
                    );

                    case "DELETE" -> {

                        boolean removed =
                                service.delete(type, id);

                        sendJson(exchange, 200, Map.of(
                                "message",
                                removed
                                        ? "Файл видалено"
                                        : "Запис видалено, але файл потребує очищення"
                        ));
                    }

                    default -> methodNotAllowed(
                            exchange, "GET, DELETE"
                    );
                }

            } else {

                sendJson(exchange, 404, Map.of(
                        "error", "Ресурс не знайдено"
                ));
            }

        } catch (IllegalArgumentException e) {

            sendJson(exchange, 400, Map.of(
                    "error", e.getMessage()
            ));

        } catch (NoSuchElementException e) {

            sendJson(exchange, 404, Map.of(
                    "error", e.getMessage()
            ));

        } catch (SQLIntegrityConstraintViolationException e) {

            sendJson(exchange, 409, Map.of(
                    "error",
                    "Операція порушує зв'язки між даними"
            ));

        } catch (SQLException | IOException e) {

            e.printStackTrace();

            if (exchange.getResponseCode() == -1) {

                sendJson(exchange, 500, Map.of(
                        "error", "Помилка роботи з файлом"
                ));
            }

        } finally {

            exchange.close();
        }
    }

    private void upload(HttpExchange exchange)
            throws IOException, SQLException {

        Map<String, String> query =
                parseQuery(
                        exchange.getRequestURI()
                                .getRawQuery()
                );

        String parent = query.get("parentId");

        if (parent == null) {

            throw new IllegalArgumentException(
                    "Не вказано ID завдання або версії"
            );
        }

        int parentId = Integer.parseInt(parent);

        String fileName = query.get("fileName");

        byte[] content;

        try (var input = exchange.getRequestBody()) {

            content = input.readNBytes(
                    FileService.MAX_FILE_SIZE + 1
            );
        }

        if (content.length > FileService.MAX_FILE_SIZE) {

            sendJson(exchange, 413, Map.of(
                    "error",
                    "Максимальний розмір файлу — 10 МБ"
            ));

            return;
        }

        int id = service.upload(
                type, parentId, fileName, content
        );

        sendJson(exchange, 201, Map.of(
                "id", id,
                "message", "Файл успішно завантажено"
        ));
    }

    private void download(
            HttpExchange exchange,
            int id
    ) throws SQLException, IOException {

        StoredFile file = service.getFile(type, id);

        byte[] content = service.download(file);

        String encodedName = URLEncoder.encode(
                        file.fileName(),
                        StandardCharsets.UTF_8
                ).replace("+", "%20")
                .replace("*", "%2A");

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/octet-stream"
        );

        exchange.getResponseHeaders().set(
                "Content-Disposition",
                "attachment; filename*=UTF-8''"
                        + encodedName
        );

        exchange.getResponseHeaders().set(
                "X-Content-Type-Options", "nosniff"
        );

        exchange.getResponseHeaders().set(
                "Cache-Control", "no-store"
        );

        exchange.sendResponseHeaders(
                200, content.length
        );

        try (var output = exchange.getResponseBody()) {

            output.write(content);
        }
    }

    private Map<String, Object> toFileInfo(
            StoredFile file
    ) {

        Map<String, Object> result = new HashMap<>();

        result.put("id", file.id());
        result.put("parentId", file.parentId());
        result.put("fileName", file.fileName());
        result.put("fileSize", file.fileSize());
        result.put("uploadedAt", file.uploadedAt());

        return result;
    }

    private Map<String, String> parseQuery(
            String query
    ) {

        Map<String, String> result = new HashMap<>();

        if (query == null || query.isBlank()) {

            return result;
        }

        for (String parameter : query.split("&")) {

            String[] parts = parameter.split("=", 2);

            String key = URLDecoder.decode(
                    parts[0], StandardCharsets.UTF_8
            );

            String value = parts.length > 1
                    ? URLDecoder.decode(
                    parts[1], StandardCharsets.UTF_8
            )
                    : "";

            result.put(key, value);
        }

        return result;
    }

    private void methodNotAllowed(
            HttpExchange exchange,
            String allowed
    ) throws IOException {

        exchange.getResponseHeaders()
                .set("Allow", allowed);

        sendJson(exchange, 405, Map.of(
                "error", "Метод не підтримується"
        ));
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