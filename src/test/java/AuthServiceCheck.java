// Перевіряє роботу автентифікації з правильними та неправильними обліковими даними.
import com.projectmanagement.security.AuthenticatedUser;
import com.projectmanagement.security.UserRole;
import com.projectmanagement.service.AuthService;

import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import java.util.Arrays;
import java.util.Optional;

public class AuthServiceCheck {

    public static void main(String[] args) throws Exception {

        String email = "admin@projecthub.local";

        JPasswordField passwordField =
                new JPasswordField(25);

        int result = JOptionPane.showConfirmDialog(
                null,
                passwordField,
                "Введіть пароль адміністратора",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        char[] password = passwordField.getPassword();
        passwordField.setText("");

        try {

            AuthService authService = new AuthService();

            String enteredPassword = new String(password);

            Optional<AuthenticatedUser> user =
                    authService.login(email, enteredPassword);

            System.out.println("=== Перевірка автентифікації ===");

            System.out.println(
                    "Правильний пароль: " + user.isPresent()
            );

            if (user.isPresent()) {

                AuthenticatedUser admin = user.get();

                System.out.println("ID: " + admin.id());
                System.out.println("Ім'я: " + admin.fullName());
                System.out.println("Email: " + admin.email());
                System.out.println("Роль: " + admin.role());

                System.out.println(
                        "Роль адміністратора: "
                                + (admin.role() == UserRole.ADMIN)
                );

                System.out.println(
                        "Активний користувач: "
                                + authService.findActiveUser(
                                admin.id()
                        ).isPresent()
                );
            }

            String wrongPassword =
                    enteredPassword.equals("WrongPassword-2026!")
                            ? "AnotherWrongPassword!"
                            : "WrongPassword-2026!";

            System.out.println(
                    "Неправильний пароль: "
                            + authService.login(
                            email, wrongPassword
                    ).isPresent()
            );

            System.out.println(
                    "Порожній пароль: "
                            + authService.login(
                            email, ""
                    ).isPresent()
            );

            System.out.println(
                    "=== Перевірку завершено ==="
            );

        } finally {

            Arrays.fill(password, '\0');
        }
    }
}
