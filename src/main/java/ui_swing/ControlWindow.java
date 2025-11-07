package ui_swing;

import assets.Assets;
import droids.*;
import game_swing.Arena;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Головне вікно "Пульт Керування".
 * Це вікно, яке служить головним меню та центром налаштування боїв.
 *
 * Це вікно є "Контролером" у моделі MVC.
 * Воно "знає" про `GameFrame` (Арену), щоб віддавати їй команди.
 */
public class ControlWindow extends JFrame {

    // --- Зв'язок з іншими частинами системи ---

    /** Посилання на головне вікно Арени (GameFrame), щоб мати змогу віддавати йому команди. */
    private final GameFrame arena;

    // --- Моделі даних для списків ---
    //  Модель (`DefaultListModel`) - це дані.
    // Списки (`JList`) - це лише "вид" (View), що їх відображає.
    // Коли ми змінюємо МОДЕЛЬ, JList автоматично оновлюється.

    /** Модель для списку "Всі дроїди" (наш реєстр, "бібліотека"). */
    private final DefaultListModel<Droid> allModel  = new DefaultListModel<>();
    /** Модель для списку "Команда A". */
    private final DefaultListModel<Droid> teamAModel = new DefaultListModel<>();
    /** Модель для списку "Команда B". */
    private final DefaultListModel<Droid> teamBModel = new DefaultListModel<>();


    // Списки (JList) отримують дані з відповідних Моделей.
    private final JList<Droid> allList  = new JList<>(allModel);
    private final JList<Droid> teamAList = new JList<>(teamAModel);
    private final JList<Droid> teamBList = new JList<>(teamBModel);

    // Панель створення дроїдів
    private final JComboBox<String> cbType = new JComboBox<>(new String[]{"Assault","Tank","Healer","Sniper"});
    private final JTextField tfName = new JTextField(14);
    private final JButton btnAdd = new JButton("Створити");
    private final JButton btnLoadDemo = new JButton("Load Demo Roster");

    // Панель керування командами
    private final JButton toA = new JButton("→ A");
    private final JButton toB = new JButton("→ B");
    private final JButton backFromA = new JButton("←");
    private final JButton backFromB = new JButton("←");
    private final JButton clearA = new JButton("Clear A");
    private final JButton clearB = new JButton("Clear B");
    private final JButton startFight = new JButton("Запустити бій");

    // Нижня панель (утиліти)
    private final JButton loadImages = new JButton("Load Images…");
    private final JButton clearImages = new JButton("Clear Images");
    private final JButton saveLog = new JButton("Save Log…");
    private final JButton viewLog = new JButton("View Log");

    // Панель Арени
    private final JComboBox<Arena> cbArena = new JComboBox<>(Arena.values()); // Заповнюємо з Enum!
    private final JButton btnApplyArena = new JButton("Apply Arena");

    /**
     * Конструктор вікна "Пульт Керування".
     * @param arena Посилання на `GameFrame`, яким це вікно буде керувати.
     */
    public ControlWindow(GameFrame arena) {
        super("Droid Control — менеджер боїв");
        this.arena = arena; // Зберігаємо посилання на Арену

        // --- Налаштування вікна (JFrame) ---
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Закриття програми при закритті цього вікна
        setSize(1000, 720);
        setLocationRelativeTo(null); // Центрувати вікно
        setLayout(new BorderLayout(10,10)); // Головний менеджер компонування
        // Встановлюємо відступи (padding) всередині вікна
        ((JComponent)getContentPane()).setBorder(new EmptyBorder(10,10,10,10));

        // --- Налаштування Списків (JList) ---
        Font listFont = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        allList.setFont(listFont);
        teamAList.setFont(listFont);
        teamBList.setFont(listFont);

        // ВАЖЛИВО: Встановлюємо кастомний "малювальник" (Renderer).
        // Це те, що робить списки красивими (з HTML, кольорами, іконками).
        allList.setCellRenderer(new PrettyDroidRenderer(false));
        teamAList.setCellRenderer(new PrettyDroidRenderer(true));
        teamBList.setCellRenderer(new PrettyDroidRenderer(true));

        // Дозволяємо вибирати одразу кілька елементів у списках
        allList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        teamAList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        teamBList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);

        // Завантажуємо стартовий набір дроїдів у список "Всі"
        loadDemoRoster();

        // --- Компонування панелей ---
        // Використовуємо "будівельні" методи, щоб код конструктора був чистим
        JPanel top = new JPanel(new BorderLayout(12,0));
        top.add(buildCreatePanel(), BorderLayout.WEST); // Панель створення (зліва)
        top.add(buildArenaPanel(), BorderLayout.EAST);  // Панель арени (справа)
        add(top, BorderLayout.NORTH); // Додаємо всю верхню частину у вікно

        add(buildListsPanel(), BorderLayout.CENTER); // Головна панель зі списками
        add(buildBottomPanel(), BorderLayout.SOUTH); // Нижня панель з утилітами

        // --- Прив'язка "Слухачів" (Event Handlers) ---
        // Це "клей" (Controller), що з'єднує кнопки (View) з логікою (Model).
        // Використовуємо лямбда-вирази (e -> ...) для короткого запису.

        // Створення/демо
        btnAdd.addActionListener(e -> onCreateDroid());
        btnLoadDemo.addActionListener(e -> loadDemoRoster());

        // Керування командами
        toA.addActionListener(e -> moveSelected(allList, allModel, teamAModel));
        toB.addActionListener(e -> moveSelected(allList, allModel, teamBModel));
        backFromA.addActionListener(e -> moveSelected(teamAList, teamAModel, allModel));
        backFromB.addActionListener(e -> moveSelected(teamBList, teamBModel, allModel));
        clearA.addActionListener(e -> teamAModel.clear()); // Очистка команди А
        clearB.addActionListener(e -> teamBModel.clear()); // Очистка команди B

        // Головна кнопка!
        startFight.addActionListener(e -> onStartFight());

        // Утиліти
        loadImages.addActionListener(e -> onLoadImages());
        clearImages.addActionListener(e -> {
            Assets.clearCustom(); // Викликаємо логіку з `Assets`
            arena.appendLog("Images cleared"); // Пишемо в лог на Арені
        });
        saveLog.addActionListener(e -> onSaveLog());
        viewLog.addActionListener(e -> onViewLog());

        // Арена
        cbArena.setSelectedItem(Arena.GRID); // Встановлюємо арену за замовчуванням
        btnApplyArena.addActionListener(e ->
                // Прямий виклик методу Рушія (Engine)
                arena.getEngine().setArena((Arena) cbArena.getSelectedItem())
        );
    }

    // --- "Будівельники" Панелей (Helper Methods) ---
    // Ці методи просто створюють і повертають JPanel з компонентами.
    // Це робить код конструктора набагато чистішим.

    /** Допоміжний метод для створення панелі з рамкою та заголовком. */
    private JPanel titledPanel(String title, LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(0x404a63)), title));
        return p;
    }

    /** Створює верхню ліву панель (Створення дроїдів + Демо). */
    private JPanel buildCreatePanel() {
        JPanel p = titledPanel("Створення / Демо", new FlowLayout(FlowLayout.LEFT, 8, 8));
        p.add(new JLabel("Тип:")); p.add(cbType);
        p.add(new JLabel("Ім'я:")); tfName.setColumns(12); p.add(tfName);
        p.add(btnAdd);
        p.add(new JSeparator(SwingConstants.VERTICAL)); // Вертикальний розділювач
        p.add(btnLoadDemo);
        return p;
    }

    /** Створює верхню праву панель (Вибір Арени). */
    private JPanel buildArenaPanel() {
        JPanel p = titledPanel("Арена", new FlowLayout(FlowLayout.RIGHT, 8, 8));
        p.add(new JLabel("Type:"));
        p.add(cbArena);
        p.add(btnApplyArena);
        return p;
    }

    /** Створює *центральну* (найбільшу) панель зі списками та кнопками керування. */
    private JPanel buildListsPanel() {
        // 1. Ліва частина: Список "Всі дроїди"
        JPanel left = titledPanel("Всі дроїди (включно з демо)", new BorderLayout());
        left.add(new JScrollPane(allList), BorderLayout.CENTER);

        // 2. Центральна частина: Кнопки-стрілки
        JPanel centerBtns = new JPanel();
        // BoxLayout дозволяє легко розмістити кнопки вертикально
        centerBtns.setLayout(new BoxLayout(centerBtns, BoxLayout.Y_AXIS));
        centerBtns.add(Box.createVerticalStrut(20)); // Відступ
        centerBtns.add(toA);
        centerBtns.add(Box.createVerticalStrut(8));
        centerBtns.add(toB);
        centerBtns.add(Box.createVerticalStrut(20));
        centerBtns.add(new JSeparator(SwingConstants.HORIZONTAL)); // Розділювач
        centerBtns.add(Box.createVerticalStrut(20));
        centerBtns.add(backFromA);
        centerBtns.add(Box.createVerticalStrut(8));
        centerBtns.add(backFromB);
        centerBtns.add(Box.createVerticalGlue()); // "Розтягує" простір, притискаючи кнопки вгору

        // 3. Права частина: Команди A і B (у сітці 1x2)
        JPanel right = new JPanel(new GridLayout(1,2,10,0));

        // 3a. Панель Команди А
        JPanel pa = titledPanel("Команда A", new BorderLayout());
        pa.add(new JScrollPane(teamAList), BorderLayout.CENTER);
        JPanel paBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT)); // Кнопка "Clear A" справа
        paBtns.add(clearA);
        pa.add(paBtns, BorderLayout.SOUTH);

        // 3b. Панель Команди B
        JPanel pb = titledPanel("Команда B", new BorderLayout());
        pb.add(new JScrollPane(teamBList), BorderLayout.CENTER);
        JPanel pbBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT)); // Кнопка "Clear B" справа
        pbBtns.add(clearB);
        pb.add(pbBtns, BorderLayout.SOUTH);

        right.add(pa); // Додаємо А
        right.add(pb); // Додаємо B

        // 4. Збираємо Left, Center, Right разом
        JPanel container = new JPanel(new BorderLayout(10,0));
        container.add(left, BorderLayout.WEST);
        container.add(centerBtns, BorderLayout.CENTER);
        container.add(right, BorderLayout.EAST);

        // 5. Додаємо кнопку "Запустити бій" під усім цим
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(container, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT)); // Кнопка "Start" справа
        bottom.add(startFight);
        wrapper.add(bottom, BorderLayout.SOUTH);

        return wrapper; // Повертаємо готову центральну панель
    }

    /** Створює нижню панель (Картинки та Лог). */
    private JPanel buildBottomPanel() {
        JPanel p = titledPanel("Картинки та лог", new FlowLayout(FlowLayout.LEFT, 8, 8));
        p.add(loadImages); p.add(clearImages);
        p.add(new JSeparator(SwingConstants.VERTICAL));
        p.add(saveLog); p.add(viewLog);
        return p;
    }

    // --- Логіка (Методи-обробники) ---

    /** Викликається при натисканні кнопки "Створити". */
    private void onCreateDroid() {
        String name = tfName.getText().trim();
        // 1. Валідація (перевірка) введених даних
        if (name.isEmpty()) { msg("Ім'я порожнє"); return; }
        if (existsByName(name)) { msg("Дроїд із таким ім'ям уже є"); return; }

        // 2. Створення екземпляра
        String type = (String) cbType.getSelectedItem();
        Droid d;
        if ("Assault".equals(type)) d = new AssaultDroid(name);
        else if ("Tank".equals(type)) d = new TankDroid(name);
        else if ("Healer".equals(type)) d = new HealerDroid(name);
        else d = new SniperDroid(name); // 'else' замість 'else if' для останнього

        // 3. Оновлення Моделі (JList оновиться автоматично!)
        allModel.addElement(d);
        tfName.setText(""); // Очищуємо поле вводу
    }

    /** Завантажує демо-набір з `DemoRoster` у список "Всі дроїди". */
    private void loadDemoRoster() {
        for (Droid d : DemoRoster.get()) {
            if (!existsByName(d.getName())) { // Додаємо, лише якщо немає дублікатів
                allModel.addElement(d);
            }
        }
    }

    /** Допоміжний метод: перевіряє, чи є дроїд з таким ім'ям у списку "Всі". */
    private boolean existsByName(String name) {
        for (int i=0;i<allModel.size();i++) {
            if (allModel.get(i).getName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    /**
     * Ключовий метод: переміщує обраних дроїдів між списками.
     * @param fromList Список (JList), *звідки* беремо (для отримання виділених).
     * @param from     Модель (Model), *звідки* беремо (для видалення).
     * @param to       Модель (Model), *куди* додаємо.
     */
    private void moveSelected(JList<Droid> fromList, DefaultListModel<Droid> from, DefaultListModel<Droid> to) {
        // Отримуємо список *об'єктів* Droid, які виділив користувач
        List<Droid> picked = fromList.getSelectedValuesList();
        if (picked.isEmpty()) return;

        // ВАЖЛИВА ЛОГІКА:
        // Якщо ми переміщуємо *з* команди (A або B), то ми ВИДАЛЯЄМО дроїда звідти.
        // Якщо ми переміщуємо *з* "Всі дроїди", ми НЕ видаляємо (ми його "копіюємо" у команду).
        boolean sourceIsTeam = (from == teamAModel || from == teamBModel);

        for (Droid d : picked) {
            // Перевірка: не можна додати дроїда в команду А, якщо він вже є в В (і навпаки).
            if ((to == teamAModel && contains(teamBModel, d)) || (to == teamBModel && contains(teamAModel, d))) {
                msg("Цей самий дроїд уже у протилежній команді.");
                continue; // Пропускаємо цього дроїда
            }
            // Додаємо в цільову модель (якщо його там ще немає)
            if (!contains(to, d)) to.addElement(d);

            // Якщо джерело - це команда, то ВИДАЛЯЄМО з неї дроїда.
            if (sourceIsTeam) from.removeElement(d);
        }
    }

    /** Допоміжний метод: перевіряє, чи є *цей самий екземпляр* дроїда в моделі. */
    private boolean contains(DefaultListModel<Droid> m, Droid d) {
        // Ми порівнюємо посилання (`==`), а не `.equals()`,
        // бо нас цікавить саме цей конкретний екземпляр.
        for (int i=0;i<m.size();i++) if (m.get(i) == d) return true;
        return false;
    }

    /** Викликається при натисканні "Запустити бій". */
    private void onStartFight() {
        // 1. Валідація
        if (teamAModel.isEmpty() || teamBModel.isEmpty()) { msg("Команди не можуть бути порожні."); return; }

        // 2. Валідація "перехресного" додавання
        for (int i=0;i<teamAModel.size();i++)
            for (int j=0;j<teamBModel.size();j++)
                if (teamAModel.get(i) == teamBModel.get(j)) { // Порівняння за посиланням
                    msg("Один і той самий дроїд у A і B!"); return;
                }

        // 3. Підготовка даних для Рушія (Engine)
        // Рушій очікує прості `List<Droid>`, а не `DefaultListModel`.
        // Створюємо ці списки.
        List<Droid> A = new ArrayList<>();
        for (int i=0;i<teamAModel.size();i++) A.add(teamAModel.get(i));

        List<Droid> B = new ArrayList<>();
        for (int i=0;i<teamBModel.size();i++) B.add(teamBModel.get(i));

        // 4. ВІДДАЄМО КОМАНДУ РУШІЮ!
        // Встановлюємо арену (на випадок, якщо її змінили, але не натиснули "Apply")
        arena.getEngine().setArena((Arena) cbArena.getSelectedItem());
        // Завантажуємо команди (Рушій сам зробить `copyFresh()` для бою)
        arena.getEngine().loadTeams(A, B);
        // Виводимо вікно Арени наперед, щоб користувач побачив бій.
        arena.toFront();
    }

    /** Викликається при натисканні "Load Images...". */
    private void onLoadImages() {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY); // Дозволяємо обрати лише папку
        fc.setDialogTitle("Select folder with *.png to override resources");

        // Якщо користувач обрав папку і натиснув "Open"...
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File dir = fc.getSelectedFile();
            // ...передаємо папку в `Assets` для завантаження "оверрайдів"
            String report = Assets.loadFromFolder(dir);
            // Виводимо звіт у лог Арени та у спливаюче вікно
            arena.appendLog(report);
            JOptionPane.showMessageDialog(this, report, "Images load report", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Викликається при натисканні "Save Log...". */
    private void onSaveLog() {
        JFileChooser fc = new JFileChooser();
        // Якщо користувач обрав місце і натиснув "Save"...
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                // ...отримуємо текст логу з Арени і записуємо у файл.
                Files.writeString(fc.getSelectedFile().toPath(), arena.getLogText());
                msg("Збережено: " + fc.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) { msg("Помилка: " + ex.getMessage()); }
        }
    }

    /** Викликається при натисканні "View Log". */
    private void onViewLog() {
        // Створюємо JTextArea з текстом логу з Арени
        JTextArea ta = new JTextArea(arena.getLogText(), 25, 70);
        ta.setEditable(false); // Тільки для читання
        // Поміщаємо її у JScrollPane (щоб була прокрутка) і показуємо у вікні.
        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Battle log", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Допоміжний метод для швидкого показу спливаючих повідомлень. */
    private void msg(String s) { JOptionPane.showMessageDialog(this, s); }

    /**
     * Внутрішній клас-малювальник (Renderer) для JList.
     *
     * Це те, що перетворює простий об'єкт `Droid` на красивий
     * HTML-рядок з кольорами та форматуванням.
     */
    private static class PrettyDroidRenderer extends DefaultListCellRenderer {
        private final boolean team; // Чи це список команди (для іншого фону)
        PrettyDroidRenderer(boolean teamList) { this.team = teamList; }

        /**
         * Головний метод. Swing викликає його для *кожного* елемента у списку.
         */
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            // 1. Отримуємо стандартний JLabel, який Swing хотів би намалювати
            JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

            // 2. Якщо це наш Дроїд...
            if (value instanceof Droid d) {
                // 3. ...генеруємо для нього HTML-рядок
                String type = d.getType();
                String color; // Колір тегу типу
                if ("Assault".equals(type)) color = "#ff8a65";
                else if ("Tank".equals(type)) color = "#4db6ac";
                else if ("Healer".equals(type)) color = "#81c784";
                else color = "#64b5f6"; // Sniper

                String html = "<html><b>"+esc(d.getName())+"</b>  " + // Ім'я (жирне)
                        // Тег типу (span з кольоровою рамкою)
                        "<span style='color:"+color+";padding:2px 6px;border:1px solid "+color+";border-radius:8px;'>"+
                        esc(type)+"</span>  " +
                        // Характеристики (сірі)
                        "<span style='color:#b0bec5'>&nbsp;HP:"+d.getMaxHealthPoints()+" DMG:"+d.getDamage()+"</span></html>";

                // 4. Встановлюємо цей HTML як текст для JLabel
                lbl.setText(html);

                // 5. Кастомізуємо фон (якщо не виділено)
                if (!isSelected) lbl.setBackground(new Color(team ? 0x2c3346 : 0x272d3d));

                // 6. Додаємо відступи (padding)
                lbl.setBorder(new EmptyBorder(6,10,6,10));
            }
            return lbl; // Повертаємо кастомізований JLabel
        }

        /** Допоміжний метод "екранування" HTML, щоб імена типу "A<B" не ламали розмітку. */
        private String esc(String s) {
            return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
        }
    }
}