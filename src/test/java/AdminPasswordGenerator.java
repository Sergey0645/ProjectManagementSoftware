// Допоміжна програма для генерації хешу пароля адміністратора.
import com.projectmanagement.security.PasswordHasher;

import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import java.util.Arrays;

public class AdminPasswordGenerator {

    public static void main(String[] args) {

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

            String hash = PasswordHasher.hash(
                    new String(password)
            );

            System.out.println("Хеш пароля:");
            System.out.println(hash);

        } catch (IllegalArgumentException e) {

            System.out.println(e.getMessage());

        } finally {

            Arrays.fill(password, '\0');
        }
    }
}