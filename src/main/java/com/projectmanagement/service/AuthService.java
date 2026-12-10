// Перевіряє облікові дані користувача, правильність пароля та активність облікового запису.
package com.projectmanagement.service;

import com.projectmanagement.repository.AuthRepository;
import com.projectmanagement.security.AuthenticatedUser;
import com.projectmanagement.security.PasswordHasher;

import java.sql.SQLException;
import java.util.Optional;

public class AuthService {

    private final AuthRepository repository =
            new AuthRepository();

    public Optional<AuthenticatedUser> login(
            String email,
            String password
    ) throws SQLException {

        if (email == null || email.isBlank()
                || email.length() > 150
                || password == null
                || password.length() < 6
                || password.length() > 128) {

            return Optional.empty();
        }

        Optional<AuthRepository.LoginData> result =
                repository.findByEmail(email.trim());

        if (result.isEmpty()) {
            return Optional.empty();
        }

        AuthRepository.LoginData data = result.get();

        if (!PasswordHasher.verify(
                password,
                data.passwordHash()
        )) {

            return Optional.empty();
        }

        return Optional.of(data.user());
    }

    public Optional<AuthenticatedUser> findActiveUser(int id)
            throws SQLException {

        return repository.findActiveById(id);
    }
}