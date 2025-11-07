package assets;

import javax.imageio.ImageIO; // Клас для читання/запису зображень
import java.awt.image.BufferedImage; // Клас, що представляє зображення у пам'яті
import java.io.File; // Для роботи з файлами та папками на диску
import java.io.InputStream; // Для читання потоку даних (напр., з файлу всередині JAR)
import java.util.*;
import java.util.concurrent.ConcurrentHashMap; // Потоко-безпечна версія HashMap, важлива для Swing

/**
 * Клас-завантажувач для всіх ігрових ресурсів (зображень).
 *
 * Логіка цього класу має два рівні:
 * 1. **Базові ресурси**: Завантажуються зсередини програми (classpath, папка /images).
 * 2. **Кастомні ресурси (Оверрайд)**: Карта `custom`, яка може бути заповнена
 * зображеннями з зовнішньої папки.
 *
 * Метод `get()` завжди спочатку перевіряє кастомні ресурси.
 */
public class Assets {

    /**
     * Кеш для кастомних зображень (оверрайди).
     * Якщо користувач завантажив "свій" `tank.png`, він потрапить сюди.
     * Використовуємо `ConcurrentHashMap` на випадок, якщо ресурси будуть
     * завантажуватися/використовуватися у різних потоках GUI (це безпечніше).
     */
    private static final ConcurrentHashMap<String, BufferedImage> custom = new ConcurrentHashMap<>();

    /**
     * Список стандартних ключів, які очікує побачити гра.
     */
    private static final List<String> DEFAULT_KEYS = Arrays.asList(
            "assault","tank","healer","sniper","bullet","explosion",
            "arena_grid","arena_industrial","arena_desert","arena_space"
    );

    /**
     * Очищує кеш кастомних картинок.
     * Після виклику цього методу `get()` знову почне повертати
     * стандартні картинки з resources.
     */
    public static void clearCustom() {
        custom.clear();
    }

    /**
     * Головний метод для отримання зображення за ключем (напр., "tank").
     *
     * @param key Назва зображення без розширення .png
     * @return Знайдене зображення або `null`, якщо нічого не знайдено.
     */
    public static BufferedImage get(String key) {
        // --- 1. Пріоритет: Кастомний кеш ---
        // Спочатку шукаємо в кеші "оверрайду".
        BufferedImage img = custom.get(key);
        if (img != null) {
            // Знайшли кастомну картинку, повертаємо її.
            return img;
        }

        // --- 2. Фолбек: Внутрішні ресурси ---
        // Якщо в кеші немає, шукаємо у вбудованих ресурсах програми.
        // Формуємо шлях: "/images/KEY.png" (напр., "/images/tank.png")
        String path = "/images/" + key + ".png";

        // Використовуємо try-with-resources для автоматичного закриття потоку.
        // Assets.class.getResourceAsStream() - це стандартний спосіб
        // отримати доступ до файлу.
        try (InputStream is = Assets.class.getResourceAsStream(path)) {
            if (is != null) {
                // Якщо потік знайдено (файл існує), читаємо його як зображення.
                return ImageIO.read(is);
            }
        } catch (Exception ignored) {
            // Ігноруємо помилки читання (напр., битий файл).
            // Метод просто поверне null.
        }

        // --- 3. Не знайдено ---
        // Якщо не знайшли ні в кеші, ні в ресурсах, повертаємо null.
        return null;
    }

    /**
     * Завантажує всі .png файли з обраної папки у кастомний кеш (`custom`).
     * Це дозволяє "перезаписати" стандартні ресурси.
     *
     * @param dir Папка, з якої потрібно завантажити оверрайди.
     * @return Текстовий звіт про результати завантаження.
     */
    public static String loadFromFolder(File dir) {
        // Перевірка, що нам дали існуючу папку.
        if (dir == null || !dir.isDirectory()) {
            return "❌ Не папка: " + (dir == null ? "(null)" : dir.getAbsolutePath());
        }

        // Змінні для звіту
        int ok = 0;
        List<String> problems = new ArrayList<>();

        // Шукаємо в папці `dir` *тільки* файли, що закінчуються на .png
        File[] pngs = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".png"));

        if (pngs != null) {
            // Проходимо по кожному знайденому .png файлу
            for (File f : pngs) {
                String name = f.getName();
                // "Вирізаємо" розширення .png, щоб отримати ключ.
                // Наприклад, "tank.png" -> "tank"
                String key = name.substring(0, name.length() - 4);

                try {
                    // Читаємо файл з диска
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) {
                        // Якщо успішно прочитали, кладемо в кастомний кеш.
                        // Наступний виклик get("tank") візьме вже цю картинку.
                        custom.put(key, img);
                        ok++;
                    } else {
                        // Файл є, але ImageIO не зміг його розпізнати як картинку.
                        problems.add(key + " (read=null)");
                    }
                } catch (Exception ex) {
                    // Будь-яка інша помилка (напр., немає доступу до файлу).
                    problems.add(key + " (error: " + ex.getClass().getSimpleName() + ")");
                }
            }
        }

        // Формуємо красивий звіт для користувача.
        return "📦 Папка: " + dir.getAbsolutePath() + "\n" +
                "✅ Завантажено як оверрайд: " + ok + "\n" +
                (problems.isEmpty() ? "" : "⚠ Проблеми: " + String.join(", ", problems));
    }
}