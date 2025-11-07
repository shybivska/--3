package game_swing;

import assets.Assets;
import droids.*;
import model_swing.Explosion;
import model_swing.Projectile;
import model_swing.VisualDroid;

import javax.swing.Timer;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method; // Імпорт для рефлексії (дуже важливо!)
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**

 * Код містить ряд оптимізацій для реального часу:
 * - Використання `Iterator` для безпечного видалення зі списків.
 * - Уникнення створення нових об'єктів/колекцій у головному циклі (`tick`).
 * - Використання буферів (напр., `tmpWounded`).
 */
public class Engine {

    // ===== UI "Зворотні виклики" (Callbacks) =====
    // Це методи, які надає UI (GameFrame/ControlWindow),
    // щоб рушій міг з ними "спілкуватися".

    /** Функція, яку треба викликати для перемалювання екрану (JPanel.repaint). */
    private final Runnable repaint;
    /** Функція для надсилання повідомлень у лог (JTextArea). */
    private final Consumer<String> logger;
    /** Функція для оновлення рядка стану. */
    private final Consumer<String> status;

    // ===== Сутності бою (Game Entities) =====
    // Списки, що зберігають *усі* активні об'єкти на арені.
    private final List<VisualDroid> teamA = new ArrayList<>();
    private final List<VisualDroid> teamB = new ArrayList<>();
    private final List<Projectile> bullets = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();

    /**
     * Тимчасовий буфер для логіки Хілера.
     * ОПТИМІЗАЦІЯ: Щоб не створювати `new ArrayList<>()` кожен кадр
     * під час пошуку поранених, ми перевикористовуємо цей список.
     */
    private final ArrayList<VisualDroid> tmpWounded = new ArrayList<>(8);

    // ===== Стан Рушія (Engine State) =====
    private boolean running = false; // Чи запущена симуляція (чи не на паузі)
    private long lastNs = 0L; // Час останнього кадру (в наносекундах) для розрахунку dt

    /** Головний таймер Swing, що "тікає" 60 разів на секунду (1000 / 60). */
    private final Timer timer = new Timer(1000 / 60, e -> tickAndRender());

    /** Єдиний генератор випадкових чисел (оптимізація). */
    private final Random rng = new Random();

    // ===== Арена =====
    private Arena arena = Arena.GRID; // Поточна обрана арена

    /** Встановити арену (змінити модифікатори). */
    public void setArena(Arena a) {
        this.arena = (a == null ? Arena.GRID : a); // Захист від null
        status.accept("Arena: " + arena.title + " — " + arena.note);
    }
    public Arena getArena() { return arena; }
    /** Отримати ключ фону для Assets.get(). */
    public String getArenaBgKey() { return arena.bgKey; }

    // ===== Конструктор =====
    /**
     * Конструктор рушія.
     * @param repaint Функція для перемалювання.
     * @param logger  Функція для логування.
     * @param status  Функція для рядка стану.
     */
    public Engine(Runnable repaint, Consumer<String> logger, Consumer<String> status) {
        this.repaint = repaint;
        this.logger = logger;
        this.status = status;
    }

    // ===== Керування (з UI) =====
    public void start() { running = true; lastNs = System.nanoTime(); timer.start(); status.accept("Running"); }
    public void pause() { running = false; timer.stop(); status.accept("Paused"); }
    public void reset() {
        pause(); // Зупиняємо таймер
        // Очищуємо всі списки сутностей
        teamA.clear(); teamB.clear(); bullets.clear(); explosions.clear();
        status.accept("Ready");
        repaint.run(); // Оновлюємо екран (щоб показати порожню арену)
    }
    public void toggle() { if (running) pause(); else start(); } // Перемкнути паузу/старт
    public Consumer<String> log() { return logger; } // Дати доступ до логера (напр. для Demo)

    // ===== API для UI (Завантаження бою) =====
    /**
     * Завантажує команди на арену.
     * @param a Список дроїдів-шаблонів (з ControlWindow) для команди A.
     * @param b Список дроїдів-шаблонів для команди B.
     */
    public void loadTeams(List<Droid> a, List<Droid> b) {
        reset(); // Скидаємо попередній бій

        // Початкові позиції по Y
        final int[] rows = {220, 320, 420, 520};
        int i = 0;
        // Створюємо ВІЗУАЛЬНИХ дроїдів, беручи за основу КОПІЇ шаблонів
        for (Droid d : a) {
            // d.copyFresh() - гарантує повне HP
            // new VisualDroid(...) - "обгортка" з координатами (x, y)
            teamA.add(new VisualDroid(d.copyFresh(), 140, rows[i++ % rows.length], false));
        }
        i = 0;
        for (Droid d : b) {
            teamB.add(new VisualDroid(d.copyFresh(), 1060, rows[i++ % rows.length], true));
        }
        start(); // Автоматично запускаємо бій
    }

    // ===== Головний Ігровий Цикл (Game Loop) =====

    /**
     * Цей метод викликається Таймером 60 разів на секунду.
     * Він оновлює логіку (tick) і потім просить UI перемалюватися (repaint).
     */
    private void tickAndRender() {
        long now = System.nanoTime();
        if (lastNs == 0) lastNs = now;

        // dt (Delta Time) - час (в секундах), що минув з минулого кадру.
        // Це *критично* важливо для плавного руху,
        // який не залежить від "лагів" чи швидкості комп'ютера.
        // Вся фізика (рух, кулі) множиться на dt.
        double dt = (now - lastNs) / 1e9;
        lastNs = now;

        if (running) tick(dt); // Оновлюємо логіку, *тільки* якщо не на паузі
        repaint.run(); // Просимо UI перемалювати кадр (завжди, навіть на паузі)
    }

    /**
     * "Тік" - один крок оновлення всієї логіки гри.
     * @param dt час, що минув з минулого тіку (в секундах).
     */
    private void tick(double dt) {
        // 1. Оновлюємо стан самих дроїдів (напр., кулдауни)
        for (int i=0, n=teamA.size(); i<n; i++) teamA.get(i).tick(dt);
        for (int i=0, n=teamB.size(); i<n; i++) teamB.get(i).tick(dt);

        // 2. Логіка (ШІ) для кожної сторони
        stepSide(teamA, teamB, dt, false);
        stepSide(teamB, teamA, dt, true);

        // 3. Рух куль та перевірка колізій
        // ОПТИМІЗАЦІЯ: Використовуємо `Iterator` для видалення
        // елементів *під час* проходження по списку.
        // (Звичайний `for` або `foreach` тут дасть `ConcurrentModificationException`).
        for (Iterator<Projectile> it = bullets.iterator(); it.hasNext();) {
            Projectile b = it.next();
            b.tick(dt); // Рухаємо кулю

            // Видаляємо "старі" кулі
            if (b.life <= 0) { it.remove(); continue; }

            // Знаходимо ціль для кулі
            VisualDroid hit = (b.target != null && b.target.alive())
                    ? b.target // Якщо її "залочена" ціль жива - летимо до неї
                    : nearestAlive(b.red ? teamA : teamB, b.x, b.y); // Інакше - до найближчого

            if (hit != null) {
                // ПЕРЕВІРКА КОЛІЗІЇ
                double dist = hit.distTo(b.x, b.y);
                if (dist <= hit.radius + b.radius + 2) {
                    // ВЛУЧАННЯ!

                    // а) Отримуємо базовий урон (0, якщо дроїд не мав attack())
                    int base = (b.attacker != null) ? b.attacker.attack(hit.core) : 0;

                    // б) Застосовуємо множник АРЕНИ до урону
                    int adjusted = (int)Math.max(1, Math.round(Math.max(0, base) * arena.damageMult));

                    // в) ВАЖЛИВО: Застосовуємо урон через рефлексію
                    // (Це гарантує, що броня Танка спрацює, див. метод внизу)
                    applyDamageIfPossible(hit.core, adjusted);

                    // г) Логуємо результат
                    logger.accept((hit.isRedTeam ? "[B]" : "[A]") + " " +
                            (b.attacker != null ? b.attacker.getName() : "???") +
                            " hits " + hit.core.getName() + " for " + adjusted +
                            " (" + hit.core.getHealthPoints() + " HP)");

                    // д) Створюємо вибух і видаляємо кулю
                    explosions.add(new Explosion(b.x, b.y));
                    it.remove();
                }
            }
        }

        // 4. Оновлення анімацій вибухів
        for (Iterator<Explosion> it = explosions.iterator(); it.hasNext();) {
            Explosion ex = it.next();
            ex.tick(dt);
            if (ex.life <= 0) it.remove(); // Видаляємо згаслі вибухи
        }

        // 5. Перевірка на завершення бою
        boolean aliveA = false, aliveB = false;
        // (Оптимізація: `break` як тільки знайшли *першого* живого)
        for (int i=0, n=teamA.size(); i<n; i++) if (teamA.get(i).alive()) { aliveA = true; break; }
        for (int i=0, n=teamB.size(); i<n; i++) if (teamB.get(i).alive()) { aliveB = true; break; }

        // Якщо одна з команд *не* жива - завершуємо бій
        if (!aliveA || !aliveB) {
            pause();
            String who = aliveA ? "Team A" : "Team B";
            logger.accept("WINNER: " + who);
            status.accept("Finished: " + who);
        }
    }

    /**
     * @param me      Список моєї команди.
     * @param enemy   Список ворожої команди.
     * @param dt      Delta time.
     * @param isRedSide Це червона команда? (для логування та куль).
     */
    private void stepSide(List<VisualDroid> me, List<VisualDroid> enemy, double dt, boolean isRedSide) {
        // Проходимо по кожному дроїду *моєї* команди
        for (int i=0, n=me.size(); i<n; i++) {
            VisualDroid d = me.get(i);
            if (!d.alive()) continue; // Мертві не ходять

            // ШІ: Знайти найближчого ЖИВОГО ворога
            VisualDroid target = nearestAlive(enemy, d.x, d.y);
            if (target == null) continue; // Немає цілей - нічого не робимо

            double dx = target.x - d.x, dy = target.y - d.y;
            double dist = Math.hypot(dx, dy); // Відстань до цілі

            // 1. ЛОГІКА РУХУ
            // Якщо ми *далі* ніж 85% від нашої дальності вогню - рухаємось до цілі.
            if (dist > d.fireRange * 0.85) {
                double len = dist <= 1e-3 ? 1e-3 : dist; // Нормалізація вектора
                double move = d.speed * arena.moveMult; // Швидкість + множник арени
                d.x += (dx / len) * move * dt; // Рух по X
                d.y += (dy / len) * move * dt; // Рух по Y
            }

            // 2. ЛОГІКА ПОСТРІЛУ
            // Якщо ціль в зоні атаки (`fireRange`) і ми готові (`ready()`)
            if (dist <= d.fireRange && d.ready()) {
                double len = dist <= 1e-3 ? 1e-3 : dist;
                double baseSpeed = 440.0;
                double bSpeed = baseSpeed * arena.projectileMult; // Швидкість кулі + множник арени

                // Створюємо нову кулю
                bullets.add(new Projectile(
                        d.x, d.y, // з нашої позиції
                        dx / len * bSpeed, // вектор швидкості по X
                        dy / len * bSpeed, // вектор швидкості по Y
                        1.5, // час життя
                        isRedSide, // чия куля
                        target, // "залочена" ціль
                        d.core // хто стрілок (для урону)
                ));
                d.usedShot(); // Запускаємо кулдаун пострілу

                // 3. ОСОБЛИВА ЛОГІКА ХІЛЕРА (якщо це хілер)
                // (Виконується *тільки* в момент пострілу)
                if (d.core instanceof HealerDroid healer) {
                    tmpWounded.clear(); // Очищуємо буфер

                    // а) Знаходимо всіх поранених союзників
                    for (int j=0, m=me.size(); j<m; j++) {
                        VisualDroid v = me.get(j);
                        if (v.alive() && v.core.getHealthPoints() < v.core.getMaxHealthPoints()) {
                            tmpWounded.add(v); // Додаємо в буфер
                        }
                    }

                    // б) Якщо є поранені і Хілер вирішив лікувати...
                    if (!tmpWounded.isEmpty() && healer.willHealThisTurn()) {
                        // ... обираємо випадкового пораненого
                        VisualDroid ally = tmpWounded.get(rng.nextInt(tmpWounded.size()));

                        // ... застосовуємо базовий хіл
                        int baseHealed = healer.heal(ally.core);
                        // ... додаємо множник арени
                        int adjusted = (int)Math.max(1, Math.round(Math.max(0, baseHealed) * arena.healMult));

                        // ... застосовуємо хіл (знову через рефлексію!)
                        applyHealIfPossible(ally.core, adjusted);

                        // ... логуємо і створюємо ефект
                        logger.accept((isRedSide ? "[B]" : "[A]") + " " + d.core.getName()
                                + " heals " + ally.core.getName() + " for " + adjusted
                                + " (" + ally.core.getHealthPoints() + " HP)");
                        explosions.add(new Explosion(ally.x, ally.y));
                    }
                }
            }
        }
    }

    /**
     * Допоміжний метод: знайти найближчого ЖИВОГО дроїда зі списку.
     * (Оптимізований - звичайний цикл, без stream(), бо це "гарячий" код).
     */
    private VisualDroid nearestAlive(List<VisualDroid> list, double x, double y) {
        double best = Double.MAX_VALUE; // Найкраща (найменша) дистанція
        VisualDroid pick = null; // Найкращий дроїд
        for (int i=0, n=list.size(); i<n; i++) {
            VisualDroid d = list.get(i);
            if (!d.alive()) continue; // Пропускаємо мертвих
            double dd = d.distTo(x, y); // Рахуємо дистанцію
            if (dd < best) {
                best = dd;
                pick = d;
            }
        }
        return pick; // Повертаємо найкращу ціль (або null, якщо всі мертві)
    }

    // ====== РЕНДЕР (Малювання) ======

    /**
     * Головний метод малювання. Викликається з `tickAndRender` -> `repaint`.
     * @param g "Полотно" (Graphics2D) від JPanel.
     * @param w Ширина панелі.
     * @param h Висота панелі.
     */
    public void render(Graphics2D g, int w, int h) {
        // 1. Малюємо фон
        BufferedImage bg = Assets.get(getArenaBgKey());
        if (bg != null) {
            // Малюємо картинку фону
            g.drawImage(bg, 0, 0, w, h, null);
        } else {
            // Фоллбек: якщо картинку не знайдено, малюємо сітку
            g.setColor(new Color(0x151222)); g.fillRect(0,0,w,h);
            g.setColor(new Color(0x303552));
            for (int x=0;x<w;x+=40) g.drawLine(x,0,x,h);
            for (int y=0;y<h;y+=40) g.drawLine(0,y,w,y);
        }

        // 2. Малюємо кулі
        for (int i=0, n=bullets.size(); i<n; i++) {
            Projectile b = bullets.get(i);
            var img = Assets.get("bullet"); // Беремо картинку з кешу
            if (img != null) {
                g.drawImage(img, (int)(b.x-6), (int)(b.y-6), 12, 12, null);
            } else {
                // Фоллбек: кольорове коло
                g.setColor(b.red ? Color.RED : Color.CYAN);
                int d = (int)(b.radius*2);
                g.fillOval((int)(b.x-b.radius), (int)(b.y-b.radius), d, d);
            }
        }

        // 3. Малюємо дроїдів
        drawSide(g, teamA, false); // Синя команда
        drawSide(g, teamB, true);  // Червона команда

        // 4. Малюємо вибухи (поверх дроїдів)
        for (int i=0, n=explosions.size(); i<n; i++) {
            Explosion ex = explosions.get(i);
            var exImg = Assets.get("explosion");
            float a = (float) ex.alpha(); // Отримуємо прозорість (0.0 .. 1.0)

            // Встановлюємо прозорість для малювання
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));

            if (exImg != null) {
                g.drawImage(exImg, (int)(ex.x-24), (int)(ex.y-24), 48, 48, null);
            } else {
                // Фоллбек: жовте коло
                g.setColor(Color.YELLOW);
                int d = (int)(ex.r*2);
                g.fillOval((int)(ex.x-ex.r), (int)(ex.y-ex.r), d, d);
            }
            // Повертаємо стандартний (непрозорий) режим малювання
            g.setComposite(old);
        }
    }

    /**
     * Допоміжний метод: малює одну команду дроїдів.
     */
    private void drawSide(Graphics2D g, List<VisualDroid> side, boolean red) {
        for (int i=0, n=side.size(); i<n; i++) {
            VisualDroid d = side.get(i);
            if (!d.alive()) continue; // Не малюємо мертвих (або малюємо інакше)

            // а) Визначаємо, яку картинку малювати
            BufferedImage img = null;
            if (d.core instanceof AssaultDroid) img = Assets.get("assault");
            else if (d.core instanceof TankDroid) img = Assets.get("tank");
            else if (d.core instanceof HealerDroid) img = Assets.get("healer");
            else if (d.core instanceof SniperDroid) img = Assets.get("sniper");

            // б) Малюємо картинку (або фоллбек-коло)
            if (img != null) {
                g.drawImage(img, (int)(d.x-26), (int)(d.y-26), 52, 52, null);
            } else {
                g.setColor(red ? new Color(0xf44336) : new Color(0x03a9f4));
                int rr = (int) d.radius;
                g.fillOval((int)(d.x-rr), (int)(d.y-rr), rr*2, rr*2);
            }

            // в) Малюємо смужку HP (Health Bar)
            double hp = d.core.getHealthPoints();
            double hpMax = d.core.getMaxHealthPoints();
            int barW = 48; // Ширина смужки
            // Розраховуємо % заповнення
            int filled = (int) (barW * Math.max(0, hp / Math.max(1.0, hpMax)));

            g.setColor(new Color(0x333333)); // Фон смужки
            g.fillRect((int)d.x-24, (int)(d.y-d.radius-14), barW, 6);
            g.setColor(Color.GREEN); // Сама смужка
            g.fillRect((int)d.x-24, (int)(d.y-d.radius-14), filled, 6);

            // г) Малюємо ім'я
            g.setColor(Color.WHITE);
            g.drawString(d.core.getName()+" ["+d.core.getType()+"]",
                    (int)d.x-28, (int)(d.y+d.radius+14));
        }
    }

    // ====== Акуратне застосування множників до HP (через РЕФЛЕКСІЮ) ======

    /**
     * Цей метод через **рефлексію** знаходить *найправильніший* метод
     * `receiveDamage(int)` у `target` і викликає *саме його*.
     *
     * @param target Дроїд, що отримує шкоду.
     * @param amount Кількість шкоди (вже з множником арени).
     * @return true, якщо вдалося викликати метод.
     */
    private boolean applyDamageIfPossible(Droid target, int amount) {
        if (amount <= 0) return false;
        try {
            // 1. Знайти метод з назвою "receiveDamage", що приймає 1 (один) `int`
            Method m = target.getClass().getMethod("receiveDamage", int.class);
            // 2. Викликати знайдений метод на об'єкті `target` з аргументом `amount`
            m.invoke(target, amount);
            return true;
        } catch (NoSuchMethodException nsme) {
            // Помилка: у цього дроїда (можливо, старого) немає методу receiveDamage.
            return false;
        } catch (Exception ex) {
            // Інша помилка рефлексії.
            return false;
        }
    }

    /**
     * "Розумне" застосування лікування (аналогічно до `applyDamageIfPossible`).
     * Це гарантує, що ми викликаємо правильний `receiveHeal`,
     * який, наприклад, не дасть підняти HP вище максимуму.
     */
    private boolean applyHealIfPossible(Droid target, int amount) {
        if (amount <= 0) return false;
        try {
            Method m = target.getClass().getMethod("receiveHeal", int.class);
            m.invoke(target, amount);
            return true;
        } catch (NoSuchMethodException nsme) {
            return false;
        } catch (Exception ex) {
            return false;
        }
    }
}