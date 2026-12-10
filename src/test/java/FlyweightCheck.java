// Перевіряє патерн Flyweight та повторне використання спільних об'єктів статусів завдань.
import com.projectmanagement.flyweight.TaskStatusFactory;
import com.projectmanagement.model.Task;

public class FlyweightCheck {

    public static void main(String[] args) {

        Task first = new Task(
                1,
                2,
                "Перше завдання",
                null,
                "HIGH",
                "TODO",
                null,
                null,
                null,
                null
        );

        Task second = new Task(
                2,
                2,
                "Друге завдання",
                null,
                "LOW",
                "TODO",
                null,
                null,
                null,
                null
        );

        Task third = new Task(
                3,
                2,
                "Третє завдання",
                null,
                "HIGH",
                "DONE",
                null,
                null,
                null,
                null
        );

        boolean sameStatus =
                first.statusInfo() ==
                        second.statusInfo();

        boolean differentStatus =
                first.statusInfo() !=
                        third.statusInfo();

        int count =
                TaskStatusFactory.all().size();

        System.out.println(
                "Перше та друге завдання використовують "
                        + "спільний об'єкт: " + sameStatus
        );

        System.out.println(
                "Різні статуси мають різні об'єкти: "
                        + differentStatus
        );

        System.out.println(
                "Кількість спільних об'єктів: " + count
        );

        if (!sameStatus ||
                !differentStatus ||
                count != 3) {

            throw new AssertionError(
                    "Помилка Flyweight"
            );
        }

        System.out.println(
                "Flyweight працює правильно!"
        );
    }
}