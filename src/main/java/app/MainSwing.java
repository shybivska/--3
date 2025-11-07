package app;

import ui_swing.ControlWindow; // Імпортуємо наше вікно керування
import ui_swing.GameFrame;      // Імпортуємо наше головне вікно гри ("Арену")

import javax.swing.*; // Базові класи Swing (UIManager, SwingUtilities)
import java.awt.*;    // Клас Color для налаштування теми

/**
 * Головний клас запуску програми з графічним інтерфейсом (GUI) на Swing.
 *
 * Цей клас відповідає за дві речі:
 * 1. Налаштування кастомної темної теми (Look and Feel) на базі "Nimbus".
 * 2. Створення та запуск головних вікон програми:
 * - `GameFrame` (Арена, де відображається бій).
 * - `ControlWindow` (Пульт, де створюються дроїди і запускається бій).
 */
public class MainSwing {

    /**
     * Точка входу для Swing-додатку.
     * @param args Аргументи командного рядка (не використовуються).
     */
    public static void main(String[] args) {
        // --- Налаштування теми (Look and Feel) ---
        // Ми хочемо встановити "Nimbus" і кастомізувати його кольори на темні.
        try {
            // 1. Шукаємо Nimbus серед усіх доступних тем в системі.
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }

            // 2. Перевизначаємо стандартні кольори Nimbus на свої, темніші.
            // UIManager.put(...) дозволяє змінити конкретні параметри теми.
            // Ми використовуємо hex-кольори (0x...) для точного задання відтінків.
            UIManager.put("control", new Color(0x1f2430)); // Загальний фон контрольних елементів
            UIManager.put("info",    new Color(0x1f2430)); // Фон для інфо-панелей
            UIManager.put("nimbusBase", new Color(0x2b3245)); // Базовий колір (напр., активні кнопки)
            UIManager.put("nimbusBlueGrey", new Color(0x3a4158)); // Додатковий колір (панелі, меню)
            UIManager.put("text", Color.WHITE); // ! Головний колір тексту (робимо білим)
            UIManager.put("nimbusLightBackground", new Color(0x2a2f3d)); // "Світлий" фон (для нас це фон полів вводу)
            UIManager.put("nimbusSelectedText", Color.WHITE); // Текст, коли він виділений
            UIManager.put("nimbusSelectionBackground", new Color(0x4b7bec)); // Фон виділеного тексту

        } catch (Exception ignored) {
            // Якщо щось піде не так (напр., Nimbus не встановлений),
            // програма просто запуститься зі стандартною темою Java.
            // Ми свідомо ігноруємо цю помилку.
        }

        // --- Запуск GUI ---
        // ВАЖЛИВО: Весь код, що створює або змінює компоненти Swing,
        // має виконуватися у спеціальному потоці – Event Dispatch Thread (EDT).
        // SwingUtilities.invokeLater() – це стандартний і безпечний спосіб
        // запланувати виконання нашого коду в цьому потоці.
        SwingUtilities.invokeLater(() -> {
            // 1. Створюємо "Арену" – головне вікно, де буде візуалізація.
            GameFrame arena = new GameFrame();
            arena.setVisible(true); // Робимо її видимою.

            // 2. Створюємо "Пульт керування".
            // 3. ВАЖЛИВО: Ми передаємо `arena` (Арену) в конструктор Пульта.
            // Це ключовий момент: тепер Пульт (control) знає про існування
            // Арени (arena) і зможе віддавати їй команди
            // (наприклад, "почати бій" або "оновити список дроїдів").
            ControlWindow control = new ControlWindow(arena);
            control.setVisible(true); // Робимо Пульт видимим.
        });
    }
}