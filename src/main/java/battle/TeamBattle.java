package battle;

import droids.Droid;
import droids.HealerDroid;
import util.Rnd;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Командний бій: кожен раунд обидві сторони роблять один хід.
 * Стратегія: атакує випадковий живий дроїд по найслабшому (мін HP) ворогу.
 * Healer може замість удару лікувати випадкового пораненого союзника.
 */
public class TeamBattle implements Battle {
    private final List<Droid> teamA;
    private final List<Droid> teamB;

    public TeamBattle(List<Droid> teamA, List<Droid> teamB) {
        this.teamA = freshCopies(teamA);
        this.teamB = freshCopies(teamB);
    }

    private List<Droid> freshCopies(List<Droid> src) {
        List<Droid> res = new ArrayList<>();
        for (Droid d : src) res.add(d.copyFresh());
        return res;
    }

    @Override
    public String fight() {
        StringBuilder log = new StringBuilder();
        log.append("=== Командний бій ===\n");
        log.append("Команда A: ").append(describe(teamA)).append("\n");
        log.append("Команда B: ").append(describe(teamB)).append("\n");

        int round = 1;
        while (alive(teamA) && alive(teamB)) {
            log.append("-- Раунд ").append(round++).append(" --\n");
// Ходить A
            teamTurn(teamA, teamB, "A", log);
            if (!alive(teamB)) break;
// Ходить B
            teamTurn(teamB, teamA, "B", log);
        }

        String winner = alive(teamA) ? "Команда A" : "Команда B";
        log.append("Переможець: ").append(winner).append("\n");
        return log.toString();
    }

    private boolean alive(List<Droid> team) {
        return team.stream().anyMatch(Droid::isAlive);
    }

    private String describe(List<Droid> team) {
        return team.stream()
                .map(d -> d.getName() + "[" + d.getType() + "]")
                .collect(Collectors.joining(", "));
    }

    private void teamTurn(List<Droid> atkTeam, List<Droid> defTeam, String tag, StringBuilder log) {
        Droid attacker = pickRandomAlive(atkTeam);
        if (attacker == null) return;

// Якщо це healer і вирішив лікувати — лікуємо
        if (attacker instanceof HealerDroid healer && healer.willHealThisTurn()) {
            Droid ally = pickRandomWounded(atkTeam);
            int healed = healer.heal(ally);
            if (healed > 0 && ally != null) {
                log.append("[Команда ").append(tag).append("] ")
                        .append(attacker.getName()).append(" лікує ")
                        .append(ally.getName()).append(" на ").append(healed)
                        .append(" (").append(ally.getHealthPoints()).append(" HP)\n");
                return;
            }
// якщо нікого лікувати або 0 — атакуємо як звичайний дроїд
        }

        Droid target = pickLowestHp(defTeam);
        if (target == null) return;
        int dealt = attacker.attack(target);
        log.append("[Команда ").append(tag).append("] ")
                .append(attacker.getName()).append(" (").append(attacker.getType()).append(")")
                .append(" б'є ").append(target.getName())
                .append(" на ").append(dealt)
                .append(" (").append(target.getHealthPoints()).append(" HP)\n");
    }

    private Droid pickRandomAlive(List<Droid> team) {
        List<Droid> alive = team.stream().filter(Droid::isAlive).collect(Collectors.toList());
        if (alive.isEmpty()) return null;
        return alive.get(Rnd.intInclusive(0, alive.size() - 1));
    }

    private Droid pickRandomWounded(List<Droid> team) {
        List<Droid> wounded = team.stream()
                .filter(Droid::isAlive)
                .filter(d -> d.getHealthPoints() < d.getMaxHealthPoints())
                .collect(Collectors.toList());
        if (wounded.isEmpty()) return null;
        return wounded.get(Rnd.intInclusive(0, wounded.size() - 1));
    }

    private Droid pickLowestHp(List<Droid> team) {
        return team.stream()
                .filter(Droid::isAlive)
                .min((x, y) -> Integer.compare(x.getHealthPoints(), y.getHealthPoints()))
                .orElse(null);
    }
}