// Перевіряє хешування паролів, правильність їх перевірки та створення різних хешів для однакових паролів.
import com.projectmanagement.security.PasswordHasher;

public class PasswordHasherCheck {

    public static void main(String[] args) {

        String password = "ProjectHub-Test-2026!";

        String first = PasswordHasher.hash(password);
        String second = PasswordHasher.hash(password);

        System.out.println(
                "Правильний пароль: "
                        + PasswordHasher.verify(password, first)
        );

        System.out.println(
                "Неправильний пароль: "
                        + PasswordHasher.verify(
                        "WrongPassword-2026!", first
                )
        );

        System.out.println(
                "Різні хеші: " + !first.equals(second)
        );

        System.out.println(
                "Порожній хеш: "
                        + PasswordHasher.verify(password, null)
        );

        System.out.println(
                "Пошкоджений хеш: "
                        + PasswordHasher.verify(password, "invalid")
        );
    }
}