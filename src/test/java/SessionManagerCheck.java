// Перевіряє створення, пошук та завершення сеансів користувачів.
import com.projectmanagement.security.SessionManager;

public class SessionManagerCheck {

    public static void main(String[] args) {

        SessionManager manager = new SessionManager();

        String adminToken = manager.create(8);
        String secondAdminToken = manager.create(8);
        String developerToken = manager.create(6);

        System.out.println(
                "=== Перевірка серверних сесій ==="
        );

        System.out.println(
                "Сесію адміністратора створено: "
                        + manager.findUserId(adminToken).isPresent()
        );

        System.out.println(
                "Правильний ID адміністратора: "
                        + (manager.findUserId(adminToken)
                        .orElse(-1) == 8)
        );

        System.out.println(
                "Унікальні токени: "
                        + !adminToken.equals(secondAdminToken)
        );

        System.out.println(
                "Некоректний токен: "
                        + manager.findUserId("invalid").isPresent()
        );

        manager.invalidate(adminToken);

        System.out.println(
                "Сесія після виходу: "
                        + manager.findUserId(adminToken).isPresent()
        );

        System.out.println(
                "Друга сесія адміністратора активна: "
                        + manager.findUserId(secondAdminToken)
                        .isPresent()
        );

        manager.invalidateUser(8);

        System.out.println(
                "Сесії адміністратора після відкликання: "
                        + manager.findUserId(secondAdminToken)
                        .isPresent()
        );

        System.out.println(
                "Сесія розробника не постраждала: "
                        + manager.findUserId(developerToken)
                        .isPresent()
        );

        System.out.println(
                "=== Перевірку завершено ==="
        );
    }
}