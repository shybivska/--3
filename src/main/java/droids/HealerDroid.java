package droids;

/** Хіллер: слабкий урон, відновлює HP союзникам. */
public class HealerDroid extends Droid {

    public HealerDroid(String name) {
        super(name, "Healer", 100, 6);
    }

    /** Лікує союзника, повертає фактично відновлене HP. */
    public int heal(Droid ally) {
        if (ally == null || !this.isAlive() || !ally.isAlive()) return 0;
        int amount = 16; // базовий хіл
        return ally.receiveHeal(amount);
    }

    /** Ймовірність/кулдаун на хіл (викликається рушієм кожну атаку). */
    public boolean willHealThisTurn() {
        return rng.nextDouble() < 0.35; // 35% шанс
    }

    @Override
    public Droid copyFresh() {
        return new HealerDroid(this.name);
    }
}
