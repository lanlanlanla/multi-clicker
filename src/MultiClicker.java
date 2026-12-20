import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;

/**
 * 多点轮流连点器：按设定顺序在多个屏幕坐标之间循环点击。
 * 开始前按设置的秒数倒计时；勾选随机间隔时每次间隔在 1~随机延时 之间随机；运行中点【停止】或按 F6 即停。
 */
public class MultiClicker extends JFrame {

    private static final Color STATUS_IDLE = new Color(0x555555);
    private static final Color STATUS_RUNNING = new Color(0x1A7F37);
    private static final Color STATUS_WARN = new Color(0xC05A00);
    private static final Color STATUS_ERROR = new Color(0xB42318);

    private final JTextArea pointsArea = new JTextArea(7, 30);
    private final JTextArea logArea = new JTextArea(7, 30);
    private final JSpinner intervalSpinner = new JSpinner(new SpinnerNumberModel(600, 50, 60000, 50));
    private final JCheckBox randomCheckBox = new JCheckBox("随机间隔", true);
    private final JSpinner randomDelaySpinner = new JSpinner(new SpinnerNumberModel(200, 10, 60000, 50));
    private final JSpinner startDelaySpinner = new JSpinner(new SpinnerNumberModel(3, 0, 60, 1));
    private final JSpinner roundsSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 999999, 1));
    private final Random random = new Random();
    private final JButton pickButton = new JButton("① 拾取当前位置");
    private final JButton startButton = new JButton("② 开始连点");
    private final JButton stopButton = new JButton("停止");
    private final JLabel statusLabel = new JLabel("就绪：先拾取坐标，再点开始");

    private final Path configFile = resolveConfigFile();

    private volatile boolean running = false;
    private volatile boolean stopRequested = false;
    private volatile int clickCount = 0;
    private volatile boolean f6Down = false;
    private volatile boolean f8Down = false;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    public MultiClicker() {
        super("多点轮流连点器");
        buildUi();
        loadConfig();
        updateRandomState();
        registerHotkeys();
        // 启动时短暂置顶 5 秒，方便找到窗口；之后自动解除，避免一直挡在最前面
        setAlwaysOnTop(true);
        Timer unTop = new Timer(5000, e -> setAlwaysOnTop(false));
        unTop.setRepeats(false);
        unTop.start();

        pickButton.setToolTipText("也可以按 F8：窗口会隐藏 3 秒，方便选取位置");
        startButton.setToolTipText("也可以按 F6 开始/停止；开始后先倒计时，用于切换窗口");
        stopButton.setToolTipText("随时可停；按 F6 也能停止");
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(14, 14, 12, 14));

        // 顶部：标题 + 使用步骤
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("多点轮流连点器");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);

        JLabel steps = new JLabel("<html><div style='margin-top:6px;'>"
                + "① 点【拾取当前位置】后窗口会自动隐藏，3 秒内把鼠标移到要点击的地方，之后窗口恢复并记录坐标<br>"
                + "② 重复第 ① 步，把要轮流点的几个位置都加进来（每行一个 x,y，按从上到下顺序点击）<br>"
                + "③ 勾选【随机间隔】时，每次间隔在 1~【随机延时】之间随机；不勾选则用固定的【坐标间间隔】。再设【倒计时】【轮数】，点【开始连点】<br>"
                + "④ 点【开始连点】后按设置的秒数倒计时，然后窗口自动最小化并按顺序点击（先把目标窗口切到前台）<br>"
                + "⑤ 想停就按 F6 或点【停止】，停止后窗口会自动恢复<br>"
                + "快捷键：F6 开始/停止，F8 拾取当前位置（窗口最小化时也能用）"
                + "</div></html>");
        steps.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(steps);
        root.add(header, BorderLayout.NORTH);

        // 中部：坐标列表 + 参数 + 按钮 + 状态 + 日志
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel pointsLabel = new JLabel("坐标列表（每行一个，格式 x,y）");
        pointsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(pointsLabel);

        pointsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        pointsArea.setText("400,300");
        JScrollPane pointsScroll = new JScrollPane(pointsArea);
        pointsScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(pointsScroll);
        center.add(Box.createVerticalStrut(8));

        JPanel options = new JPanel();
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
        options.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel optionRow1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        optionRow1.setAlignmentX(Component.LEFT_ALIGNMENT);
        optionRow1.add(new JLabel("坐标间间隔(毫秒)"));
        optionRow1.add(intervalSpinner);
        optionRow1.add(randomCheckBox);
        optionRow1.add(new JLabel("随机延时(毫秒)"));
        optionRow1.add(randomDelaySpinner);
        randomCheckBox.addItemListener(e -> updateRandomState());
        options.add(optionRow1);

        JPanel optionRow2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        optionRow2.setAlignmentX(Component.LEFT_ALIGNMENT);
        optionRow2.add(new JLabel("开始前倒计时(秒)"));
        optionRow2.add(startDelaySpinner);
        optionRow2.add(new JLabel("　　轮数(0=无限)"));
        optionRow2.add(roundsSpinner);
        options.add(optionRow2);

        center.add(options);
        center.add(Box.createVerticalStrut(8));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        pickButton.setFont(pickButton.getFont().deriveFont(Font.BOLD));
        startButton.setFont(startButton.getFont().deriveFont(Font.BOLD));
        stopButton.setEnabled(false);
        buttons.add(pickButton);
        buttons.add(startButton);
        buttons.add(stopButton);
        center.add(buttons);
        center.add(Box.createVerticalStrut(10));

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 14f));
        statusLabel.setForeground(STATUS_IDLE);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(statusLabel);
        center.add(Box.createVerticalStrut(6));

        JLabel logLabel = new JLabel("操作记录");
        logLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(logLabel);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBackground(new Color(0xF5F5F5));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(logScroll);

        root.add(center, BorderLayout.CENTER);
        setContentPane(root);

        pickButton.addActionListener(e -> pickCurrentPosition());
        startButton.addActionListener(e -> startClicking());
        stopButton.addActionListener(e -> {
            stopRequested = true;
            setStatus("正在停止…", STATUS_WARN);
            appendLog("你点了停止");
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopRequested = true;
                saveConfig();
            }
        });

        pack();
        setMinimumSize(new Dimension(520, 600));
        setLocationRelativeTo(null);
        setResizable(true);
        appendLog("程序已启动。按上面 ①～⑤ 的顺序操作即可。");
        appendLog("坐标会保存到：" + configFile);
    }

    /** 注册全局快捷键：F6 开始/停止，F8 拾取当前位置（游戏窗口在前台时也有效） */
    private void registerHotkeys() {
        try {
            if (!GlobalScreen.isNativeHookRegistered()) {
                GlobalScreen.registerNativeHook();
            }
            GlobalScreen.addNativeKeyListener(new NativeKeyListener() {
                @Override
                public void nativeKeyPressed(NativeKeyEvent e) {
                    if (e.getKeyCode() == NativeKeyEvent.VC_F6) {
                        if (f6Down) {
                            return; // 长按 F6 时不重复触发，避免连续开关
                        }
                        f6Down = true;
                        SwingUtilities.invokeLater(MultiClicker.this::toggleClicking);
                    } else if (e.getKeyCode() == NativeKeyEvent.VC_F8) {
                        if (f8Down) {
                            return;
                        }
                        f8Down = true;
                        SwingUtilities.invokeLater(MultiClicker.this::pickCurrentPosition);
                    }
                }

                @Override
                public void nativeKeyReleased(NativeKeyEvent e) {
                    if (e.getKeyCode() == NativeKeyEvent.VC_F6) {
                        f6Down = false;
                    } else if (e.getKeyCode() == NativeKeyEvent.VC_F8) {
                        f8Down = false;
                    }
                }

                @Override
                public void nativeKeyTyped(NativeKeyEvent e) {
                }
            });
            appendLog("全局快捷键已启用：F6 开始/停止，F8 拾取当前位置");
        } catch (Throwable ex) {
            appendLog("全局快捷键不可用：" + ex.getMessage() + "（仍可用窗口按钮）");
        }
    }

    private void toggleClicking() {
        if (running) {
            stopRequested = true;
            setStatus("正在停止…", STATUS_WARN);
            appendLog("按 F6 停止");
        } else {
            startClicking();
        }
    }

    /** 配置放在程序所在目录：打包成 exe 后也能在 exe 旁边保存坐标 */
    private static Path resolveConfigFile() {
        String appPath = System.getProperty("jpackage.app-path");
        if (appPath != null && !appPath.isEmpty()) {
            Path dir = Paths.get(appPath).toAbsolutePath().getParent();
            if (dir != null) {
                return dir.resolve("multi-clicker-points.txt");
            }
        }
        return Paths.get(System.getProperty("user.dir"), "multi-clicker-points.txt");
    }

    /** 勾选随机间隔时，用"随机延时"作为 1~N 的随机范围；否则用固定的坐标间间隔 */
    private void updateRandomState() {
        boolean on = randomCheckBox.isSelected();
        intervalSpinner.setEnabled(!on);
        randomDelaySpinner.setEnabled(on);
    }

    /** 从最小化恢复窗口，并短暂置顶 2 秒，确保不会被游戏窗口挡住 */
    private void restoreWindow() {
        setExtendedState(JFrame.NORMAL);
        setAlwaysOnTop(true);
        toFront();
        Timer topTimer = new Timer(2000, e -> setAlwaysOnTop(false));
        topTimer.setRepeats(false);
        topTimer.start();
    }

    private void pickCurrentPosition() {
        if (running || !pickButton.isEnabled()) {
            return;
        }
        pickButton.setEnabled(false);
        startButton.setEnabled(false);
        stopButton.setEnabled(false);
        // 拾取时先把窗口隐藏，避免挡住要选取的位置；3 秒后自动恢复
        setAlwaysOnTop(false);
        setExtendedState(JFrame.ICONIFIED);
        appendLog("窗口已隐藏，3 秒内把鼠标移到目标位置，之后窗口会自动恢复");
        final int[] left = {3};
        Timer timer = new Timer(1000, null);
        timer.addActionListener(e -> {
            left[0]--;
            if (left[0] > 0) {
                return;
            }
            timer.stop();
            Point p = null;
            try {
                PointerInfo info = MouseInfo.getPointerInfo();
                if (info != null) {
                    p = info.getLocation();
                }
            } catch (Exception ignored) {
                // 取不到位置就按失败处理，窗口仍会恢复
            }
            restoreWindow();
            if (p != null) {
                String text = pointsArea.getText();
                if (text.isEmpty() || text.endsWith("\n")) {
                    pointsArea.append(p.x + "," + p.y + "\n");
                } else {
                    pointsArea.append("\n" + p.x + "," + p.y + "\n");
                }
                setStatus("已记录 (" + p.x + ", " + p.y + ")，可以继续拾取或点开始", STATUS_IDLE);
                appendLog("记录坐标 (" + p.x + ", " + p.y + ")，窗口已恢复");
            } else {
                setStatus("拾取失败：没有取到鼠标位置，请重试", STATUS_WARN);
                appendLog("拾取失败：没有取到鼠标位置，请重试");
            }
            pickButton.setEnabled(true);
            startButton.setEnabled(true);
        });
        timer.start();
    }

    private void startClicking() {
        if (running) {
            return;
        }
        final List<Point> points;
        try {
            points = parsePoints();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "坐标有问题", JOptionPane.WARNING_MESSAGE);
            setStatus(ex.getMessage(), STATUS_ERROR);
            return;
        }

        final int interval = (Integer) intervalSpinner.getValue();
        final boolean randomOn = randomCheckBox.isSelected();
        final int randomDelay = (Integer) randomDelaySpinner.getValue();
        final int startDelay = (Integer) startDelaySpinner.getValue();
        final int rounds = (Integer) roundsSpinner.getValue();
        saveConfig();

        running = true;
        stopRequested = false;
        clickCount = 0;
        setAlwaysOnTop(false);
        startButton.setEnabled(false);
        pickButton.setEnabled(false);
        stopButton.setEnabled(true);
        setStatus("准备开始…", STATUS_RUNNING);
        appendLog("开始连点：共 " + points.size() + " 个点，间隔 "
                + (randomOn ? "随机 1~" + randomDelay : String.valueOf(interval)) + " 毫秒，倒计时 " + startDelay + " 秒，"
                + (rounds == 0 ? "无限循环" : rounds + " 轮"));

        Thread worker = new Thread(() -> runClicks(points, interval, randomOn, randomDelay, startDelay, rounds), "multi-clicker");
        worker.setDaemon(true);
        worker.start();
    }

    private void runClicks(List<Point> points, int interval, boolean randomOn, int randomDelay, int startDelay, int rounds) {
        String result = null;
        try {
            Robot robot = new Robot();

            // 可调的启动倒计时，给用户时间切换到目标窗口
            for (int i = startDelay; i > 0; i--) {
                setStatus(i + " 秒后开始，请把目标窗口切到前台…", STATUS_WARN);
                if (!waitWhileRunning(1000)) {
                    return;
                }
            }

            // 开始点击后先把窗口最小化，避免挡住游戏或点到自己
            SwingUtilities.invokeLater(() -> {
                setAlwaysOnTop(false);
                setExtendedState(JFrame.ICONIFIED);
            });
            appendLog("窗口已最小化，开始点击；想停按 F6（或点停止），停止后窗口会自动恢复");

            int round = 0;
            while (!stopRequested && (rounds == 0 || round < rounds)) {
                round++;
                for (int i = 0; i < points.size(); i++) {
                    if (stopRequested) {
                        return;
                    }
                    Point p = points.get(i);
                    robot.mouseMove(p.x, p.y);
                    if (!waitWhileRunning(40)) {
                        return;
                    }
                    robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                    robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                    clickCount++;
                    final int count = clickCount;
                    setStatus("运行中：第 " + count + " 次点击（本轮第 " + (i + 1) + "/" + points.size() + " 个点）",
                            STATUS_RUNNING);

                    // 勾选随机间隔时，每次等待时间在 1~随机延时 之间随机
                    long wait = randomOn ? 1L + random.nextInt(randomDelay) : interval;
                    if (!waitWhileRunning(wait)) {
                        return;
                    }
                }
            }
        } catch (AWTException ex) {
            result = "无法控制鼠标：" + ex.getMessage();
        } finally {
            final String finalResult = result;
            SwingUtilities.invokeLater(() -> {
                running = false;
                stopRequested = false;
                startButton.setEnabled(true);
                pickButton.setEnabled(true);
                stopButton.setEnabled(false);
                restoreWindow();
                if (finalResult != null) {
                    setStatus(finalResult, STATUS_ERROR);
                    appendLog(finalResult);
                } else {
                    setStatus("已停止，共点击 " + clickCount + " 次", STATUS_IDLE);
                    appendLog("已停止，共点击 " + clickCount + " 次");
                }
            });
        }
    }

    /**
     * 等待指定毫秒，期间可被“停止”（按钮或 F6）打断。
     * 不再根据鼠标位置判断，避免游戏锁定/回中光标导致误停。
     */
    private boolean waitWhileRunning(long millis) {
        long deadline = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < deadline) {
            if (stopRequested) {
                return false;
            }
            try {
                long remain = deadline - System.currentTimeMillis();
                Thread.sleep(Math.min(20, Math.max(1, remain)));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }

    private List<Point> parsePoints() {
        List<Point> points = new ArrayList<>();
        for (String raw : pointsArea.getText().split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("[,\\s]+");
            if (parts.length < 2) {
                throw new IllegalArgumentException("这一行格式不对：" + line);
            }
            try {
                int x = Integer.parseInt(parts[0]);
                int y = Integer.parseInt(parts[1]);
                if (x < 0 || y < 0) {
                    throw new IllegalArgumentException("坐标不能是负数：" + line);
                }
                points.add(new Point(x, y));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("这一行不是数字：" + line);
            }
        }
        if (points.isEmpty()) {
            throw new IllegalArgumentException("至少要写一个坐标点。");
        }
        return points;
    }

    private void loadConfig() {
        if (!Files.exists(configFile)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(configFile, StandardCharsets.UTF_8);
            List<String> points = new ArrayList<>();
            int interval = 600;
            boolean randomOn = true;
            int randomDelay = 200;
            int startDelay = 3;
            int rounds = 0;
            for (String line : lines) {
                String t = line.trim();
                if (t.startsWith("interval=")) {
                    interval = Integer.parseInt(t.substring("interval=".length()).trim());
                } else if (t.startsWith("randomEnabled=")) {
                    randomOn = "1".equals(t.substring("randomEnabled=".length()).trim());
                } else if (t.startsWith("randomDelay=")) {
                    randomDelay = Integer.parseInt(t.substring("randomDelay=".length()).trim());
                } else if (t.startsWith("startDelay=")) {
                    startDelay = Integer.parseInt(t.substring("startDelay=".length()).trim());
                } else if (t.startsWith("rounds=")) {
                    rounds = Integer.parseInt(t.substring("rounds=".length()).trim());
                } else if (!t.isEmpty()) {
                    points.add(t);
                }
            }
            if (!points.isEmpty()) {
                pointsArea.setText(String.join("\n", points));
            }
            intervalSpinner.setValue(Math.max(50, Math.min(60000, interval)));
            randomDelaySpinner.setValue(Math.max(10, Math.min(60000, randomDelay)));
            randomCheckBox.setSelected(randomOn);
            startDelaySpinner.setValue(Math.max(0, Math.min(60, startDelay)));
            roundsSpinner.setValue(Math.max(0, Math.min(999999, rounds)));
            appendLog("已载入上次保存的坐标和参数");
        } catch (Exception ignored) {
            // 配置损坏就忽略，用默认值
        }
    }

    private void saveConfig() {
        try {
            List<Point> points = parsePoints();
            StringBuilder sb = new StringBuilder();
            sb.append("interval=").append(intervalSpinner.getValue()).append('\n');
            sb.append("randomEnabled=").append(randomCheckBox.isSelected() ? "1" : "0").append('\n');
            sb.append("randomDelay=").append(randomDelaySpinner.getValue()).append('\n');
            sb.append("startDelay=").append(startDelaySpinner.getValue()).append('\n');
            sb.append("rounds=").append(roundsSpinner.getValue()).append('\n');
            for (Point p : points) {
                sb.append(p.x).append(',').append(p.y).append('\n');
            }
            Files.writeString(configFile, sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // 保存失败不影响使用
        }
    }

    private void setStatus(String text, Color color) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText(text);
            statusLabel.setForeground(color);
        });
    }

    private void appendLog(String text) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(timeFormat.format(new Date()) + "  " + text + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            Font uiFont = new Font("Microsoft YaHei UI", Font.PLAIN, 14);
            UIManager.put("Label.font", uiFont);
            UIManager.put("Button.font", uiFont);
            UIManager.put("TextArea.font", uiFont);
            UIManager.put("TextField.font", uiFont);
            UIManager.put("Spinner.font", uiFont);
            UIManager.put("OptionPane.messageFont", uiFont);
        } catch (Exception ignored) {
            // 用默认外观
        }
        SwingUtilities.invokeLater(() -> {
            MultiClicker frame = new MultiClicker();
            frame.setVisible(true);
            frame.toFront();
        });
    }
}
