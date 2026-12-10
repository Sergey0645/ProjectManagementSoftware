// Реалізує бізнес-логіку управління обліковими записами, перевіряє дані користувачів та їхні ролі.
package com.projectmanagement.service;

import com.projectmanagement.model.UserAccount;
import com.projectmanagement.repository.AccountRepository;
import com.projectmanagement.security.PasswordHasher;
import com.projectmanagement.security.UserRole;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class AccountService {

    private final AccountRepository repository =
            new AccountRepository();

    public List<UserAccount> findAll() throws SQLException {

        return repository.findAll();
    }

    public UserAccount create(
            String name,
            String email,
            String password,
            String role
    ) throws SQLException {

        return repository.create(
                validateName(name),
                validateEmail(email),
                PasswordHasher.hash(password),
                validateRole(role)
        );
    }

    public UserAccount update(
            int actorId,
            int id,
            String name,
            String email,
            String password,
            String role,
            boolean active
    ) throws SQLException {

        if (actorId <= 0 || id <= 0) {

            throw new IllegalArgumentException(
                    "Некоректний ID"
            );
        }

        String validName = validateName(name);
        String validEmail = validateEmail(email);
        UserRole validRole = validateRole(role);

        // Якщо новий пароль не введено,
        // залишаємо попередній пароль
        String hash = password == null || password.isEmpty()
                ? null
                : PasswordHasher.hash(password);

        return repository.update(
                actorId,
                id,
                validName,
                validEmail,
                hash,
                validRole,
                active
        );
    }

    private String validateName(String name) {

        if (name == null
                || name.isBlank()
                || name.trim().length() > 150) {

            throw new IllegalArgumentException(
                    "Вкажіть ім'я (до 150 символів)"
            );
        }

        return name.trim();
    }

    private String validateEmail(String email) {

        if (email == null
                || email.trim().length() > 150
                || !email.trim().matches(
                "[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {

            throw new IllegalArgumentException(
                    "Некоректна електронна пошта"
            );
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserRole validateRole(String role) {

        try {

            return UserRole.valueOf(role);

        } catch (IllegalArgumentException |
                 NullPointerException e) {

            throw new IllegalArgumentException(
                    "Некоректна роль користувача"
            );
        }
    }
}
