package droids;

import java.util.ArrayList;
import java.util.List;

/**
 * Утилітний клас, що надає "стартовий набір" дроїдів.
 * Це використовується, щоб користувачу не доводилося щоразу
 * створювати дроїдів вручну через меню для тестування.
 *
 * Клас оголошений як `final`, оскільки ми не плануємо його успадковувати.
 */
public final class DemoRoster {

    /**
     * Приватний конструктор.
     * Він забороняє будь-кому створювати екземпляр цього класу
     * (тобто, не можна написати `new DemoRoster()`).
     */
    private DemoRoster() {}

    /**
     * Статичний метод, який повертає готовий список демо-дроїдів.
     * @return Новий `ArrayList`, заповнений різними типами дроїдів.
     */
    public static List<Droid> get() {
        // Створюємо новий список
        List<Droid> list = new ArrayList<>();

        // Додаємо в нього екземпляри конкретних дроїдів
        // Assault
        list.add(new AssaultDroid("Blaze"));
        list.add(new AssaultDroid("Ares"));
        list.add(new AssaultDroid("Fury"));
        // Tank
        list.add(new TankDroid("Goliath"));
        list.add(new TankDroid("Bulwark"));
        list.add(new TankDroid("Titan"));
        // Healer
        list.add(new HealerDroid("Mercy"));
        list.add(new HealerDroid("Seraph"));
        // Sniper
        list.add(new SniperDroid("Viper"));
        list.add(new SniperDroid("Raven"));
        list.add(new SniperDroid("Ghost"));

        // Повертаємо заповнений список
        return list;
    }
}