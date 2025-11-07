package app; // 'app' - головний пакет.

// Імпортуємо потрібні класи з інших пакетів.
// Це показує, що наш код розділений на логічні частини:
import battle.Battle;
import battle.OneVsOneBattle;
import battle.TeamBattle;
import droids.*;
import io.FightLog; // 'io' - відповідає за роботу з файлами (Input/Output)

import java.nio.file.Path;
import java.util.*;

/**
 * ЄДИНИЙ вхід у програму: меню, реєстр дроїдів, бій 1v1 та команда-на-команду,
 * збереження/відтворення логу, демо-пак (без імпорту з файлу).
 * * Цей клас Main виконує роль "Контролера" (в термінах MVC) або "View".
 */
public class Main {
    // Сканер для зчитування вводу з консолі.
    // і 'final' (посилання на об'єкт Scanner не можна змінити).
    private static final Scanner in = new Scanner(System.in);

    // "Реєстр" або "База даних" наших дроїдів-шаблонів.
    // Ми використовуємо 'List<Droid>' (інтерфейс) як тип посилання,
    // а 'ArrayList<>' (конкретна реалізація) для створення об'єкта.
    private static final List<Droid> registry = new ArrayList<>();

    // 'Кеш' для зберігання текстового логу ОСТАННЬОГО бою.
    // Потрібен, щоб користувач міг спочатку провести бій (пункт 3 або 4),
    // а ПОТІМ зберегти його (пункт 5).
    // 'null' означає, що ще жодного бою не було проведено.
    private static String lastBattleText = null;

    /**
     * Головний метод, точка входу в програму.
     */
    public static void main(String[] args) {
        // 'while (true)' створює головний цикл програми.
        // Програма буде постійно показувати меню і чекати на вибір,
        // аж доки користувач не обере "0" (вихід).
        while (true) {
            printMenu(); // Виносимо друк меню в окремий метод для читості коду.
            String choice = in.nextLine().trim(); // .trim() прибирає випадкові пробіли

            switch (choice) {
                case "1" -> createDroid();
                case "2" -> showDroids();
                case "3" -> battleOneVsOne();     // з перепитуванням при помилці/однакових індексах
                case "4" -> battleTeamVsTeam();   // з перепитуванням, без дублікатів і перетинів
                case "5" -> saveBattleToFile();
                case "6" -> replayBattleFromFile();
                case "7" -> addDemoDroidsPack();  // додати готовий набір
                case "0" -> {
                    System.out.println("Вихід. Гарного дня!");
                    return; // 'return' - єдиний спосіб вийти з 'while(true)' циклу.
                }
                default -> System.out.println("Невідомий пункт. Спробуй ще раз.");
            }
            System.out.println();
        }
    }

    /**
     * Допоміжний 'private' метод. Викликається лише з 'main'.
     */
    private static void printMenu() {
        // Використовуємо Text Block (потрійні лапки) для зручного форматування
        // багаторядкового тексту.
        System.out.println("""
                ====== МЕНЮ ======
                1) Створити дроїда
                2) Показати список створених дроїдів
                3) Запустити бій 1 на 1
                4) Запустити бій команда на команду
                5) Записати проведений бій у файл
                6) Відтворити проведений бій зі збереженого файлу
                7) Додати Готовий Набір Дроїдів (однією командою)
                0) Вийти
                Обери пункт: """);
    }

    // --------------------- Створення та відображення дроїдів ---------------------

    /**
     * Метод-фабрика для дроїдів.
     * Він опитує користувача і на основі вибору створює екземпляр
     * ОДНОГО з підкласів Droid (AssaultDroid, TankDroid тощо).
     */
    private static void createDroid() {
        System.out.println("""
                Обери тип дроїда:
                1) Assault (балансований атакер)
                2) Tank (броня зменшує вхідний урон)
                3) Healer (може лікувати союзника замість удару)
                4) Sniper (високий урон, але з точністю)
                """);
        System.out.print("Тип: ");
        String t = in.nextLine().trim();
        System.out.print("Ім'я дроїда: ");
        String name = in.nextLine().trim();

        // --- Валідація введених даних ---
        if (name.isBlank()) { // .isBlank() перевіряє на порожній рядок або лише пробіли
            System.out.println("Ім'я не може бути порожнім.");
            return; // Виходимо з методу, не створюючи дроїда
        }
        if (existsByName(name)) { // Використовуємо допоміжний метод для перевірки
            System.out.println("Дроїд із таким ім'ям вже існує.");
            return; // Виходимо
        }
        // --- Кінець валідації ---

        Droid d; // Оголошуємо змінну 'd' типу Droid (базовий клас)

        // Використовуємо 'switch' для ініціалізації 'd' одним з підкласів.
        // Це приклад ПОЛІМОРФІЗМУ: 'd' може містити об'єкт будь-якого типу,
        // що успадковує Droid.
        switch (t) {
            case "1" -> d = new AssaultDroid(name);
            case "2" -> d = new TankDroid(name);
            case "3" -> d = new HealerDroid(name);
            case "4" -> d = new SniperDroid(name);
            default -> {
                System.out.println("Невідомий тип — скасовано.");
                return; // Виходимо, якщо тип обрано невірно
            }
        }
        registry.add(d); // Додаємо створений екземпляр у наш 'реєстр'
        // 'd.toString()' викличеться автоматично.
        // Ми перевизначили .toString() у класах дроїдів, щоб він показував
        // їхні характеристики.
        System.out.println("Створено: " + d);
    }

    /**
     * Показує список всіх дроїдів, які є в 'registry'.
     */
    private static void showDroids() {
        // "Guard clause" - перевірка на початку методу.
        if (registry.isEmpty()) {
            System.out.println("Список порожній.");
            return; // Якщо список порожній, нічого не робимо далі.
        }

        System.out.println("Створені дроїди:");
        // Проходимо по списку і показуємо індекс (i), який потрібен
        // для вибору дроїдів у бою.
        for (int i = 0; i < registry.size(); i++) {
            Droid d = registry.get(i);
            // Використовуємо 'printf' для гарного, форматованого виводу.
            // %d - число, %s - рядок. %n - перенос рядка (незалежний від ОС).
            System.out.printf("%d) %s [%s] HP:%d DMG:%d%n",
                    i, d.getName(), d.getType(), d.getMaxHealthPoints(), d.getDamage());
        }
    }

    /**
     * Допоміжний 'private' метод для валідації.
     * Перевіряє, чи існує дроїд з таким ім'ям у 'registry'.
     * 'equalsIgnoreCase' ігнорує регістр (напр. "Ares" і "ares" вважаються однаковими).
     */
    private static boolean existsByName(String name) {
        for (Droid d : registry) {
            if (d.getName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    // --------------------- Бій 1 на 1 (із повторним введенням) ---------------------

    private static void battleOneVsOne() {
        // Валідація: для бою 1 на 1 потрібно щонайменше 2 дроїди.
        if (registry.size() < 2) {
            System.out.println("Замало дроїдів. Створи хоча б двох.");
            return;
        }

        // Обираємо першого дроїда.
        // Ми використовуємо 'while(true)' цикл з 'break'.
        // Це гарантує, що ми не підемо далі, поки не отримаємо
        // ВАЛІДНИЙ індекс (не 'null').
        Integer idxA;
        while (true) {
            idxA = askDroidIndex("Обери першого дроїда");
            if (idxA != null) break;
            // Якщо idxA == null, askDroidIndex вже показав помилку,
            // і цикл просто повториться.
        }

        // Обираємо другого дроїда.
        Integer idxB;
        while (true) {
            idxB = askDroidIndex("Обери другого дроїда (іншого!)");
            if (idxB == null) continue; // невалідний індекс — питаємо знову

            // Додаткова валідація для 1v1: дроїд не може битися сам з собою.
            if (idxB.equals(idxA)) {
                System.out.println("Цей дроїд уже вибраний як перший. Обери іншого.");
                continue; // 'continue' повертає на початок 'while(true)'
            }
            break;
        }

        // Ми НЕ беремо дроїдів з 'registry' напряму.
        // 'registry' - це "шаблони".
        // Метод '.copyFresh()' (має бути у Droid) повертає 'new AssaultDroid(this.name)' тощо.
        // Це гарантує, що бій не "псує" оригінали, і їх можна
        // перевикористовувати в наступних боях зі 100% здоров'я.
        Droid a = registry.get(idxA).copyFresh();
        Droid b = registry.get(idxB).copyFresh();

        // Клас 'Main' не знає, як проводити бій. Він лише готує дані.
        // Він створює об'єкт 'OneVsOneBattle', передає йому копії дроїдів...
        Battle battle = new OneVsOneBattle(a, b);

        // ...і просить його провести бій.
        // Метод 'fight()' повертає повний текстовий лог бою.
        String log = battle.fight();

        // Зберігаємо лог у наш 'кеш' для майбутнього запису у файл.
        lastBattleText = log;
        System.out.println("\n==== ПІДСУМОК БОЮ ====\n" + log);
    }

    /**
     * Допоміжний метод, що запитує індекс дроїда для КОМАНДНОГО бою.
     * Він перевіряє не лише діапазон, але й:
     * - 'currentSet': що дроїд не був доданий у ЦЮ Ж команду (уникнення дублікатів)
     * - 'forbidden': що дроїд не в команді супротивника (уникнення перетинів)
     * * Повертає 'Integer' (об'єкт), а не 'int' , тому що
     * 'Integer' може бути 'null'.
     * 'null' - це наш сигнал про те, що користувач ввів щось не так.
     */
    private static Integer askUniqueIndex(String prompt, Set<Integer> currentSet, Set<Integer> forbidden) {
        System.out.print(prompt + " (індекс): ");
        String line = in.nextLine().trim();
        try {
            int idx = Integer.parseInt(line);

            // Валідація 1: індекс у межах списку
            if (idx < 0 || idx >= registry.size()) {
                System.out.println("Невірний індекс.");
                return null; // Сигнал про помилку
            }
            // Валідація 2: дублікат у поточній команді
            if (currentSet.contains(idx)) {
                System.out.println("Цей дроїд вже доданий у цю команду. Обери іншого.");
                return null; // Сигнал про помилку
            }
            // Валідація 3: перетин з командою супротивника
            if (forbidden.contains(idx)) {
                System.out.println("Цей дроїд вже у супротивній команді. Обери іншого.");
                return null; // Сигнал про помилку
            }
            // Якщо всі перевірки пройдені:
            return idx;

        } catch (NumberFormatException e) {
            System.out.println("Це не число.");
            return null; // Сигнал про помилку
        }
    }

    /** * Простіший допоміжний метод для 1v1.
     * Питає індекс дроїда, повертає 'null' якщо помилка.
     * Це дозволяє циклу 'while(true)' у 'battleOneVsOne'
     * перепитати користувача, не виходячи з методу.
     */
    private static Integer askDroidIndex(String prompt) {
        showDroids(); // Показуємо список, щоб користувач бачив індекси
        if (registry.isEmpty()) return null; // На випадок, якщо список порожній

        System.out.print(prompt + " (індекс): ");
        String line = in.nextLine().trim();
        try {
            int idx = Integer.parseInt(line);
            if (idx < 0 || idx >= registry.size()) {
                System.out.println("Невірний індекс.");
                return null; // Помилка -> null
            }
            return idx; // Успіх -> індекс
        } catch (NumberFormatException e) {
            System.out.println("Це не число.");
            return null; // Помилка -> null
        }
    }

    // --------------------- Командний бій (із повторним введенням, без перетинів) ---------------------

    /**
     * метод у 'Main' керує набором двох команд
     * з валідацією розміру та унікальності учасників.
     */
    private static void battleTeamVsTeam() {
        // Валідація 1: чи є хоча б 2 дроїди для бою (мінімум 1v1)
        if (registry.size() < 2) {
            System.out.println("Замало дроїдів. Створи хоча б двох.");
            return;
        }

        showDroids(); // Показуємо список один раз на початку.

        // --- Етап 1: Набір Команди A ---

        // --- 1.1: Визначаємо РОЗМІР Команди A ---
        int sizeA;
        while (true) {
            System.out.print("Скільки дроїдів у Команді A? ");
            String s = in.nextLine().trim();
            try {
                sizeA = Integer.parseInt(s);
                if (sizeA <= 0) { System.out.println("Має бути > 0."); continue; }
                if (sizeA > registry.size()) { System.out.println("Забагато для наявного списку."); continue; }
                break;
            } catch (NumberFormatException e) {
                System.out.println("Це не число. Спробуй ще раз.");
            }
        }

        // --- 1.2: Обираємо УЧАСНИКІВ Команди A ---
        // Використовуємо LinkedHashSet:
        // 'Set' - гарантує УНІКАЛЬНІСТЬ (не можна додати той самий індекс двічі).
        // 'Linked' - зберігає ПОРЯДОК додавання (не обов'язково, але охайно).
        LinkedHashSet<Integer> idxA = new LinkedHashSet<>();
        while (idxA.size() < sizeA) {
            // Викликаємо наш "розумний" метод 'askUniqueIndex'
            Integer pick = askUniqueIndex(
                    "Обери дроїда для Команди A (" + (idxA.size()+1) + "/" + sizeA + ")",
                    idxA, // 'idxA' - це 'currentSet' (перевірка на дублікати ВЖЕ В ЦІЙ команді)
                    Collections.emptySet()); // 'forbidden' - порожній (команда B ще не набрана)

            if (pick != null) {
                idxA.add(pick); // 'pick' додаємо його в Set.
            }
            // Якщо pick == null, 'askUniqueIndex' вже вивів помилку,
            // і цикл 'while' просто повториться.
        }

        // --- Етап 2: Набір Команди B ---

        // --- 2.1: Визначаємо РОЗМІР Команди B ---
        int maxForB = registry.size() - idxA.size(); // Макс. розмір - це всі, хто НЕ в команді A
        if (maxForB <= 0) {
            System.out.println("Не лишилось дроїдів для Команди B. Зменш кількість у Команді A.");
            return; // Немає вільних дроїдів, бій неможливий.
        }

        int sizeB;
        while (true) {
            System.out.print("Скільки дроїдів у Команді B? ");
            String s = in.nextLine().trim();
            try {
                sizeB = Integer.parseInt(s);
                if (sizeB <= 0) { System.out.println("Має бути > 0."); continue; }
                if (sizeB > maxForB) {
                    System.out.println("Забагато. Доступно для B: " + maxForB + " (бо частина вже у A).");
                    continue;
                }
                break;
            } catch (NumberFormatException e) {
                System.out.println("Це не число. Спробуй ще раз.");
            }
        }

        // --- 2.2: Обираємо УЧАСНИКІВ Команди B ---
        LinkedHashSet<Integer> idxB = new LinkedHashSet<>();
        while (idxB.size() < sizeB) {
            // Знову викликаємо 'askUniqueIndex', але параметри інші!
            Integer pick = askUniqueIndex(
                    "Обери дроїда для Команди B (" + (idxB.size()+1) + "/" + sizeB + ")",
                    idxB, // 'currentSet' - перевірка на дублікати ВЖЕ В команді B
                    idxA); // 'forbidden' - 'idxA' (перевірка на перетин з командою A)

            if (pick != null) {
                idxB.add(pick);
            }
        }

        // --- Етап 3: Запуск бою ---

        // Використовуємо 'buildTeamFromIndexes', який дбає про 'copyFresh()'
        List<Droid> teamA = buildTeamFromIndexes(idxA);
        List<Droid> teamB = buildTeamFromIndexes(idxB);

        // Знову 'Main' не знає, як битися. Він створює 'TeamBattle',
        // передає йому готові списки СВІЖИХ КОПІЙ дроїдів.
        Battle battle = new TeamBattle(teamA, teamB);
        String log = battle.fight();

        lastBattleText = log; // Зберігаємо лог в кеш
        System.out.println("\n==== ПІДСУМОК КОМАНДНОГО БОЮ ====\n" + log);
    }


    /** Повертає унікальний впорядкований набір індексів із
     *  рядка користувача (із перепитуванням у місці виклику). */
    private static Set<Integer> askTeamIndexesUnique(String teamPrompt) {
        System.out.print(teamPrompt + ": ");
        String line = in.nextLine();
        return parseTeamIndexesUnique(line);
    }
    /** Парсимо індекси, відсікаємо нечислові/поза діапазоном,
     *  гарантуємо унікальність і порядок введення */
    private static Set<Integer> parseTeamIndexesUnique(String line) {
        Set<Integer> result = new LinkedHashSet<>();
        if (line == null || line.isBlank()) return result;
        for (String part : line.split(",")) {
            try {
                int idx = Integer.parseInt(part.trim());
                if (idx >= 0 && idx < registry.size()) {
                    result.add(idx); // Set гарантує унікальність
                }
            } catch (NumberFormatException ignored) { }
        }
        return result;
    }




    /**
     * Допоміжний метод.
     * Бере 'Set' індексів (унікальних) і створює 'List'
     * СВІЖИХ КОПІЙ дроїдів ('copyFresh()') з 'registry'.
     */
    private static List<Droid> buildTeamFromIndexes(Set<Integer> indexes) {
        List<Droid> team = new ArrayList<>();
        for (Integer idx : indexes) {

            team.add(registry.get(idx).copyFresh());
        }
        return team;
    }

    // --------------------- Файлові операції ---------------------

    /**
     * Зберігає ОСТАННІЙ бій (з кешу 'lastBattleText') у файл.
     */
    private static void saveBattleToFile() {
        if (lastBattleText == null) {
            System.out.println("Немає останнього бою для збереження.");
            return;
        }
        System.out.print("Вкажи шлях до файлу (напр. battle_log.txt): ");
        String path = in.nextLine().trim();


        try {

            // 'Main' не знає, ЯК саме зберегти, він просить 'FightLog' це зробити.
            FightLog.save(Path.of(path), lastBattleText);
            System.out.println("Збережено: " + path);
        } catch (Exception e) {
            // Ловимо будь-яку помилку (напр. "немає доступу", "диск переповнено")
            System.out.println("Помилка запису: " + e.getMessage());
        }
    }

    /**
     * Читає лог бою з файлу і просто виводить його на екран.
     */
    private static void replayBattleFromFile() {
        System.out.print("Вкажи шлях до файлу: ");
        String path = in.nextLine().trim();
        try {
            // Знову ДЕЛЕГУВАННЯ. 'FightLog' робить всю "брудну" роботу
            // з читання файлу.
            String text = FightLog.load(Path.of(path));
            System.out.println("\n==== ВІДТВОРЕННЯ ЛОГУ ====\n" + text);
        } catch (Exception e) {
            // Ловимо помилки (напр. "файл не знайдено")
            System.out.println("Помилка читання: " + e.getMessage());
        }
    }

    // --------------------- Готовий набір дроїдів ---------------------

    /** * Допоміжний метод ( "seeder" - "засіювач") для тестування.
     * Додає 8 готових дроїдів, щоб не створювати їх вручну.
     * Він розумний: якщо дроїд з таким ім'ям вже існує, він його пропустить.
     */
    private static void addDemoDroidsPack() {
        // Ми створюємо масив "шаблонів"
        Droid[] pack = new Droid[] {
                new AssaultDroid("Ares"),
                new AssaultDroid("Blaze"),
                new TankDroid("Goliath"),
                new TankDroid("Bulwark"),
                new HealerDroid("Mercy"),
                new HealerDroid("Seraph"),
                new SniperDroid("Viper"),
                new SniperDroid("Raven")
        };

        int added = 0, skipped = 0;
        for (Droid d : pack) {
            // Використовуємо 'existsByName' для уникнення дублікатів
            if (existsByName(d.getName())) {
                skipped++;
            } else {
                registry.add(d); // Додаємо в 'registry'
                added++;
            }
        }
        System.out.printf("Додано дроїдів: %d. Пропущено (дублі імен): %d.%n", added, skipped);
        showDroids(); // Одразу показуємо оновлений список
    }
}