package ui_swing;

import game_swing.Arena;
import game_swing.Engine; // Імпортуємо Рушій (Engine)

import javax.swing.*;
import java.awt.*;

/**
 * Головне вікно (`JFrame`) для "Арени" бою.
 *
 * Це "вигляд" (View) у нашій Swing-програмі.
 * Воно служить як головний контейнер, що розміщує на собі:
 * - `GamePanel` (де відбувається все малювання).
 * - Панель інструментів (Toolbar) з кнопками Start/Pause.
 * - Поле для логування (`JTextArea`).
 */
public class GameFrame extends JFrame {

    /**
     * "Полотно" (Canvas) гри. Це спеціалізований `JPanel`,
     * який містить у собі ігровий Рушій (`Engine`)
     * і відповідає за все малювання дроїдів, куль та ефектів.
     */
    private final GamePanel panel;

    /**
     * Текстове поле внизу вікна для виведення логу бою.
     */
    private final JTextArea log = new JTextArea(6, 20);

    /**
     * Рядок стану (Label) під логом, показує "Ready", "Running", "Paused".
     */
    private final JLabel status = new JLabel("Ready");

    /**
     * Випадаючий список (ComboBox) у тулбарі для вибору Арени.
     * Він автоматично заповнюється всіма значеннями з `Arena.values()`.
     */
    private final JComboBox<Arena> cbArena = new JComboBox<>(Arena.values());

    /**
     * (Не використовується у `MainSwing`)
     * Допоміжний метод для швидкого запуску *лише* цього вікна (для тестування).
     */
    public static void launch() {
        // `invokeLater` - це стандартний, потоко-безпечний
        // спосіб запуску будь-якого Swing UI.
        SwingUtilities.invokeLater(() -> new GameFrame().setVisible(true));
    }

    /**
     * Конструктор головного вікна Арени.
     */
    public GameFrame() {
        super("Battle of Droids — Arena"); // Заголовок вікна
        // --- Налаштування JFrame ---
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1220, 820);
        setLocationRelativeTo(null); // Центрувати вікно

        // --- 🔗 Найважливіший момент: Створення GamePanel ---
        // Ми створюємо "полотно" і передаємо йому два "зворотні виклики" (callbacks):
        // 1. `this::appendLog`: Кажемо панелі: "Якщо твій рушій
        //    захоче щось записати в лог, викликай *мій* метод `appendLog`".
        // 2. `s -> status.setText(s)`: "Якщо твій рушій змінить статус
        //    (напр. 'Paused'), онови *мій* лейбл `status`".
        panel = new GamePanel(this::appendLog, s -> status.setText(s));

        // --- Збирання UI ---
        JPanel top = buildToolbar(); // Створюємо верхню панель

        // Налаштовуємо лог (додаємо прокрутку, робимо нередагованим, ставимо шрифт)
        JScrollPane logScroll = new JScrollPane(log);
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        // Створюємо нижню панель (лог + рядок стану)
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(new JLabel("Battle log:"), BorderLayout.NORTH);
        bottom.add(logScroll, BorderLayout.CENTER);
        bottom.add(status, BorderLayout.SOUTH);

        // Встановлюємо головний Layout вікна (BorderLayout)
        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);    // Тулбар - згори
        add(panel, BorderLayout.CENTER); // Ігрова панель - В ЦЕНТРІ
        add(bottom, BorderLayout.SOUTH); // Лог - знизу
    }

    /**
     * Допоміжний метод, що створює та повертає верхню панель інструментів.
     */
    private JPanel buildToolbar() {
        JButton btnStart = new JButton("Start");
        JButton btnPause = new JButton("Pause");
        JButton btnReset = new JButton("Reset");

        // --- Прив'язка кнопок до Рушія (Engine) ---
        // Кнопки цього вікна (GameFrame) керують Рушієм,
        // який "живе" всередині `panel`.
        // Ми "дістаємо" рушій через `panel.engine()` і викликаємо його методи.
        btnStart.addActionListener(e -> panel.engine().start());
        btnPause.addActionListener(e -> panel.engine().pause());
        btnReset.addActionListener(e -> panel.engine().reset());

        // Встановлюємо арену за замовчуванням у випадаючому списку
        cbArena.setSelectedItem(Arena.GRID);

        // Прив'язуємо вибір Арени
        // Коли користувач *змінює* значення у `cbArena`...
        cbArena.addActionListener(e ->
                // ...ми негайно викликаємо `setArena` у Рушія.
                panel.engine().setArena((Arena) cbArena.getSelectedItem())
        );

        // Розміщуємо всі компоненти на панелі зліва направо
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.add(new JLabel("Arena:")); p.add(cbArena);
        p.add(new JSeparator(SwingConstants.VERTICAL)); // Вертикальний розділювач
        p.add(btnStart); p.add(btnPause); p.add(btnReset);
        return p;
    }

    // ====================================================================
    // ===== API, яке використовує `ControlWindow` (Пульт Керування) =====
    // ====================================================================

    /**
     *  Надає `ControlWindow` прямий доступ до Ігрового Рушія (`Engine`).
     * `ControlWindow` використовує це, щоб викликати `engine.loadTeams()`
     * і запустити бій.
     * @return Екземпляр `Engine`, що належить `GamePanel`.
     */
    public Engine getEngine() {
        // Ми делегуємо запит "вниз" до GamePanel,
        // оскільки саме `panel` володіє `Engine`.
        return panel.engine();
    }

    /**
     * Надає `ControlWindow` (для кнопки "View Log")
     * весь поточний текст із логу.
     * @return Весь текст з `JTextArea`.
     */
    public String getLogText() {
        return log.getText();
    }

    /**
     *  Метод "зворотного виклику" (callback).
     * Рушій (`Engine`) викликає цей метод, коли хоче щось додати в лог.
     * @param s Рядок, який потрібно додати.
     */
    public void appendLog(String s) {
        log.append(s + "\n"); // Додаємо текст
        // Автоматично прокручуємо лог до останнього рядка
        log.setCaretPosition(log.getDocument().getLength());
    }
}