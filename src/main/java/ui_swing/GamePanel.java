package ui_swing;

import game_swing.Engine; // Імпортуємо наш ігровий рушій

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer; // Для "зворотних викликів" (callbacks)

/**
 * Головна ігрова панель (JPanel), що служить "полотном" для малювання гри.
 *
 * Це `JPanel`, на якому `Engine` буде малювати всіх дроїдів,
 * кулі та ефекти.
 */
public class GamePanel extends JPanel {

    /**
     * Посилання на сам ігровий рушій.
     * `GamePanel` *володіє* рушієм, створює його і керує ним.
     */
    private final Engine engine;

    /**
     * Конструктор "полотна" гри.
     *
     * @param logger "Зворотний виклик" (callback) для відправки логів
     * (він приходить "згори" від `GameFrame`).
     * @param status "Зворотний виклик" для оновлення рядка стану
     * (також приходить від `GameFrame`).
     */
    public GamePanel(Consumer<String> logger, Consumer<String> status) {
        // Встановлюємо темний колір фону (на випадок, якщо фон-картинка не завантажиться)
        setBackground(new Color(0x151222));

        //  ВАЖЛИВА ОПТИМІЗАЦІЯ для анімацій/ігор у Swing.
        // `setDoubleBuffered(true)` каже Swing: "Спочатку малюй весь кадр
        // у прихованому буфері, і лише потім покажи готовий кадр на екрані".
        // Це повністю усуває мерехтіння (flickering).
        setDoubleBuffered(true);

        // --- Найважливіший рядок ---
        // Створюємо екземпляр Рушія (`Engine`) і передаємо йому:
        // 1. `this::repaint`: Це "зворотний виклик". Ми кажемо рушію:
        //    "Коли тобі треба буде оновити кадр (60 разів/сек),
        //    викликай *мій* метод `repaint()`".
        // 2. `logger`: "Прокидаємо" логер з `GameFrame` в `Engine`.
        // 3. `status`: "Прокидаємо" оновлювач статусу з `GameFrame` в `Engine`.
        this.engine = new Engine(this::repaint, logger, status);
    }

    /**
     * Надає "зовнішньому світу" (напр., `GameFrame` або `ControlWindow`)
     * доступ до екземпляра Рушія.
     * @return Поточний ігровий рушій.
     */
    public Engine engine() {
        return engine;
    }

    /**
     *  Головний метод малювання Swing.
     * Swing автоматично викликає цей метод, коли ми просимо
     * (напр., через `repaint()` 60 разів на секунду).
     *
     * @param g "Пензель" (об'єкт Graphics), наданий системою Swing.
     */
    @Override
    protected void paintComponent(Graphics g) {
        // 1. Спочатку викликаємо `super.paintComponent(g)`.
        // Це очищує панель (заливаючи її фоновим кольором, setBackground).
        // Це обов'язково для коректного малювання.
        super.paintComponent(g);

        // 2. ДЕЛЕГУЄМО все малювання Рушію.
        // Ми кажемо рушію: "Ось тобі 'полотно' (Graphics2D) і його
        // поточні розміри. Малюй на ньому все, що тобі потрібно".
        // (Ми перетворюємо `g` на `Graphics2D` для більш просунутих функцій малювання).
        engine.render((Graphics2D) g, getWidth(), getHeight());
    }
}