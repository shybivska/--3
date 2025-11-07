package droids;


public class SniperDroid extends Droid {

    /**
     * Конструктор для Снайпера.
     * @param name Ім'я дроїда (напр., "Viper").
     */
    public SniperDroid(String name) {
        // Викликаємо конструктор батьківського класу `Droid`.
        // Снайпери мають мало HP (90), але вищий базовий урон (22).
        super(name, "Sniper", 90, 22);
    }

    /**
     * Перевизначений (Override) метод атаки, що містить логіку криту.
     *
     * Замість того, щоб просто викликати `target.receiveDamage(this.damage)`,
     * Снайпер спочатку розраховує свій урон з урахуванням шансу криту,
     * і лише потім передає *модифікований* урон цілі.
     *
     * @param target Дроїд, якого ми атакуємо.
     * @return Фактично завдану шкоду (з урахуванням можливого криту).
     */
    @Override
    public int attack(Droid target) {
        // не можна атакувати мертвим або мертву ціль.
        if (target == null || !isAlive() || !target.isAlive()) return 0;

        // 1. Починаємо з базового урону.
        int dmg = this.damage; // (у нашому випадку 22)

        // 2. Перевірка шансу криту.
        // rng.nextDouble() < 0.20 означає "з ймовірністю 20%".
        if (rng.nextDouble() < 0.20) {
            // Якщо стався крит, збільшуємо урон (тут у 1.8 рази)
            // Math.round() потрібен, щоб отримати ціле число (int)
            // після множення на дріб (double).
            dmg = (int)Math.round(dmg * 1.8);
        }

        // 3. Завдаємо цілі розрахований урон (звичайний або критичний).
        return target.receiveDamage(dmg);
    }

    /**
     * Реалізація абстрактного методу `copyFresh()`.
     * Створює і повертає НОВИЙ екземпляр Снайпера з тим самим ім'ям
     * та повним запасом здоров'я.
     *
     * @return Новий об'єкт `SniperDroid`.
     */
    @Override
    public Droid copyFresh() {
        return new SniperDroid(this.name);
    }
}