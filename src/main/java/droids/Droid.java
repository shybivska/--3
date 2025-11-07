package droids;

import java.util.Objects;
import java.util.Random;

/**
 * Базовий клас дроїда.
 * Поля, які читає UI/Engine:
 *  - name, type, maxHealthPoints, healthPoints, damage
 *  - getName(), getType(), getMaxHealthPoints(), getHealthPoints(), getDamage()
 *  - isAlive(), attack(Droid), receiveDamage(int), receiveHeal(int)
 *  - copyFresh() — має повертати "свіжий" екземпляр того ж типу з повним HP (реалізують підкласи)
 */
public abstract class Droid {
    protected final String name;
    protected final String type;              // наприклад: "Assault", "Tank", "Healer", "Sniper"
    protected final int maxHealthPoints;      // максимальне HP
    protected int healthPoints;               // поточне HP
    protected final int damage;               // базовий урон однієї атаки

    protected final Random rng = new Random();

    /**
     * @param name  відображуване ім’я
     * @param type  назва типу (для UI)
     * @param maxHP максимальне HP (>=1)
     * @param dmg   базовий урон (>=0)
     */
    protected Droid(String name, String type, int maxHP, int dmg) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        if (maxHP < 1) throw new IllegalArgumentException("maxHP must be >= 1");
        if (dmg   < 0) throw new IllegalArgumentException("damage must be >= 0");
        this.maxHealthPoints = maxHP;
        this.healthPoints = maxHP;  // новий дроїд починає повним
        this.damage = dmg;
    }

    // -------------------- ГЕТЕРИ (використовуються рушієм/рендером) --------------------

    public String getName() { return name; }
    public String getType() { return type; }

    public int getMaxHealthPoints() { return maxHealthPoints; }
    public int getHealthPoints()    { return healthPoints; }
    public int getDamage()          { return damage; }

    public boolean isAlive() { return healthPoints > 0; }

    // -------------------- БОЙОВА ЛОГІКА З БЕЗПЕЧНИМИ API --------------------

    /**
     * Базова атака: завдає цілі базовий урон цього дроїда.
     * Повертає ФАКТИЧНО завдану шкоду (з урахуванням поточного HP цілі).
     * Підкласи можуть перевизначити (крит, промах, броня тощо),
     * але мінімальна коректна реалізація — викликати receiveDamage(target, damage).
     */
    public int attack(Droid target) {
        if (target == null || !this.isAlive() || !target.isAlive()) return 0;
        return target.receiveDamage(this.damage);
    }

    /**
     * Безпечне застосування шкоди. Клiпає значення в межах [0..maxHP].
     * Повертає фактично зняте HP.
     */
    public int receiveDamage(int dmg) {
        if (dmg <= 0 || !this.isAlive()) return 0;
        int before = this.healthPoints;
        this.healthPoints = Math.max(0, this.healthPoints - dmg);
        return before - this.healthPoints;
    }

    /**
     * Безпечне лікування. Клiпає значення в межах [0..maxHP].
     * Повертає фактично відновлене HP.
     */
    public int receiveHeal(int amt) {
        if (amt <= 0 || !this.isAlive()) return 0;
        int before = this.healthPoints;
        this.healthPoints = Math.min(this.maxHealthPoints, this.healthPoints + amt);
        return this.healthPoints - before;
    }

    // -------------------- ФАБРИКА "СВІЖОЇ" КОПІЇ --------------------

    /**
     * ПОВИНЕН повернути новий екземпляр того ж класу з повним HP і тими самими
     * базовими характеристиками (name/type/maxHP/damage за задумом конкретного підкласу).
     * Реалізується у кожному підкласі, наприклад:
     *   return new AssaultDroid(this.name);
     */
    public abstract Droid copyFresh();

    // -------------------- ХЕЛПЕРИ ДЛЯ ПІДКЛАСІВ --------------------

    /**
     * Допоміжний метод для підкласів, якщо треба "скинути" HP до максимуму.
     */
    protected void resetHealthToMax() {
        this.healthPoints = this.maxHealthPoints;
    }

    @Override
    public String toString() {
        return name + " [" + type + "] HP " + healthPoints + "/" + maxHealthPoints + " DMG " + damage;
    }
}
