package model_swing;

import droids.Droid;

/**
 * Модель для "Кулі" або "Снаряда".
 *
 * Цей об'єкт рухається від стрільця до цілі. Він несе інформацію про те,
 * хто стріляв (щоб завдати правильний урон) і хто його ціль
 */
public class Projectile {
    // --- Поточний стан ---
    /** Поточна X координата. */
    public double x;
    /** Поточна Y координата. */
    public double y;
    /** Вектор швидкості по X (пікселів/секунду). */
    public double vx;
    /** Вектор швидкості по Y (пікселів/секунду). */
    public double vy;
    /** Час життя (в секундах). Зменшується в `tick()`. */
    public double life;
    /** Радіус (для колізій та малювання). */
    public double radius = 5;

    // --- Інформація про належність ---
    /** `true` якщо це куля "червоної" команди (команда B), `false` - якщо "синьої" (A). */
    public boolean red;
    /** "Залочена" ціль (VisualDroid). Використовується для самонаведення. */
    public VisualDroid target;

    /**
     * Ядро (Droid) того, хто здійснив постріл.
     * Це поле *критично* важливе: коли куля влучить, Рушій (Engine)
     * візьме цей об'єкт і викличе його метод `attack()` для розрахунку урону.
     */
    public Droid attacker;

    /**
     * Конструктор Снаряда.
     * @param x Початкова X.
     * @param y Початкова Y.
     * @param vx Початкова швидкість по X.
     * @param vy Початкова швидкість по Y.
     * @param life Час життя (сек).
     * @param red Чи належить "червоній" команді.
     * @param target Візуальна ціль (для наведення).
     * @param attacker Дроїд-стрілець (для урону).
     */
    public Projectile(double x, double y, double vx, double vy, double life,
                      boolean red, VisualDroid target, Droid attacker) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = life;
        this.red = red;
        this.target = target;
        this.attacker = attacker;
    }

    /**
     * Оновлює стан кулі. Викликається 60 разів на секунду Рушієм.
     * @param dt Час, що минув з минулого кадру (delta time).
     */
    public void tick(double dt) {
        // 1. Зменшуємо час життя. (Рушій видалить кулю, коли life <= 0).
        life -= dt;

        // 2. [ЛОГІКА САМОНАВЕДЕННЯ (Homing)]
        // Якщо у нас є ціль і вона ще жива...
        if (target != null && target.alive()) {
            // ...розраховуємо вектор *від нас* (x, y) *до цілі* (target.x, target.y)
            double dx = target.x - x;
            double dy = target.y - y;
            double len = Math.hypot(dx, dy); // Довжина цього вектора (дистанція)

            if (len > 1e-3) { // (Захист від ділення на нуль)
                // Ми НЕ змінюємо загальну швидкість кулі,
                // а лише її *напрямок* (вектор).

                // а) Дізнаємося, яка в нас зараз *загальна* швидкість (скаляр).
                double s = Math.hypot(vx, vy);

                // б) Розраховуємо новий вектор швидкості:
                // (dx/len, dy/len) - це "одиничний вектор" (довжиною 1) у напрямку цілі.
                // Множимо його на нашу збережену швидкість `s`.
                vx = dx / len * s;
                vy = dy / len * s;
            }
        }

        // 3. [РУХ]
        // Застосовуємо розрахований вектор швидкості до позиції.
        // (x = x + швидкість * час)
        x += vx * dt;
        y += vy * dt;
    }
}