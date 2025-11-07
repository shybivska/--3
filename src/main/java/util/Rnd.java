package util;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Утилітний (допоміжний) клас для "Випадковості" (Random).
 * Надає прості статичні методи для поширених завдань,
 * використовуючи `ThreadLocalRandom` для кращої продуктивності.
 */
public class Rnd {

    /**
     * Перевіряє шанс, чи сталася подія.
     *
     * @param p Ймовірність від 0.0 (0%) до 1.0 (100%).
     * @return `true`, якщо подія сталася, `false` - якщо ні.
     * Приклад: `Rnd.chance(0.5)` поверне `true` приблизно у 50% випадків.
     */
    public static boolean chance(double p) { // p у [0..1]
        // .nextDouble() повертає випадкове число [0.0 ... 1.0)
        // Якщо `p = 0.5`, то `nextDouble() < 0.5` буде `true` у 50% випадків.
        return ThreadLocalRandom.current().nextDouble() < p;
    }

    /**
     * Повертає випадкове ціле число у діапазоні [from... to] (включно).
     *
     * @param from Нижня межа (включно).
     * @param to   Верхня межа (ВКЛЮЧНО).
     * @return Випадкове число між `from` і `to`.
     */
    public static int intInclusive(int from, int to) {
        // Стандартний метод `nextInt(min, max)` має *ексклюзивну* (виключну)
        // верхню межу (тобто, `max` ніколи не повернеться).
        // Щоб зробити її *інклюзивною* (включною), ми просто додаємо +1 до `to`.
        return ThreadLocalRandom.current().nextInt(from, to + 1);
    }
}