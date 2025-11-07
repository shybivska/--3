package battle;

import droids.Droid; // Імпортуємо базовий клас Дроїда
import util.Rnd;     // Імпортуємо наш утилітний клас для рандому

/**
 * Реалізація бою типу "Один на один".
 *
 * Бій є покроковим (по черзі):
 * 1. Випадково визначається, хто ходить першим.
 * 2. Дроїди атакують один одного, доки один з них не загине.
 * 3. Метод {@code fight()} повертає повний текстовий лог бою.
 */
public class OneVsOneBattle implements Battle {

    // Приватні поля для зберігання двох учасників бою
    private final Droid a; // Перший боєць
    private final Droid b; // Другий боєць

    /**
     * Конструктор для створення бою 1 на 1.
     * @param a Перший дроїд-учасник.
     * @param b Другий дроїд-учасник.
     */
    public OneVsOneBattle(Droid a, Droid b) {
        this.a = a;
        this.b = b;
    }

    /**
     * Запускає симуляцію бою та повертає її результат.
     * @return Рядок (String), що містить повний лог бою по раундах.
     */
    @Override
    public String fight() {
        // Використовуємо StringBuilder для ефективного
        // "збирання" текстового логу бою.
        StringBuilder log = new StringBuilder();

        // Початкове повідомлення про початок бою
        log.append("=== 1v1: ").append(a).append(" VS ").append(b).append("\n");

        // Визначаємо, хто ходить першим.
        // Rnd.chance(0.5) - це наш допоміжний метод,
        // який з 50% шансом поверне true (ходить A) або false (ходить B).
        boolean aTurn = Rnd.chance(0.5);

        int round = 1; // Лічильник раундів

        // Головний цикл бою.
        // Триває, доки ОБИДВА дроїди живі (a.isAlive() ТА b.isAlive()).
        while (a.isAlive() && b.isAlive()) {
            log.append("-- Раунд ").append(round++).append(" --\n");

            if (aTurn) {
                // Хід дроїда A.
                // a.attack(b) - це ключовий виклик.
                // Метод атаки сам розраховує урон (з урахуванням броні,
                // ухилень тощо) і повертає, скільки *фактично* було завдано урону.
                int dealt = a.attack(b);

                // Записуємо результат ходу в лог
                log.append(a.getName()).append(" б'є ").append(b.getName())
                        .append(" на ").append(dealt).append(" (").append(b.getHealthPoints()).append(" HP)\n");
            } else {
                // Хід дроїда B (аналогічно).
                int dealt = b.attack(a);
                log.append(b.getName()).append(" б'є ").append(a.getName())
                        .append(" на ").append(dealt).append(" (").append(a.getHealthPoints()).append(" HP)\n");
            }

            // Зміна ходу.
            // Якщо `aTurn` було true, стане false.
            // Якщо було false, стане true.
            aTurn = !aTurn;
        }

        // Цикл бою завершився. Це означає, що один з дроїдів (або обидва) загинув.
        // Визначаємо переможця за допомогою тернарного оператора:
        // "Якщо дроїд 'a' живий, то переможець 'a', інакше переможець 'b'".
        Droid winner = a.isAlive() ? a : b;

        // Записуємо фінальне повідомлення про перемогу.
        log.append("Переміг: ").append(winner.getName()).append(" [").append(winner.getType()).append("]\n");

        // Повертаємо весь зібраний лог як єдиний рядок.
        return log.toString();
    }
}