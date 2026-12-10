// Забезпечує підключення серверної частини до бази даних MySQL через JDBC
package com.projectmanagement.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/project_management_course";

    private static final String USER = "pm_course_app";

    private static final String PASSWORD =
            System.getenv("DB_PASSWORD");

    public static Connection getConnection() throws SQLException {

        if (PASSWORD == null || PASSWORD.isBlank()) {
            throw new SQLException("Не встановлено DB_PASSWORD");
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}