import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

// Runs the fixed-step game loop and shows the current screen
@SuppressWarnings("serial")      // a Swing panel that is never serialized
final class GamePanel extends JPanel {
    private static final int SNAPSHOT_SCALE = 2;
    private static final double STEP = 1.0 / 60.0;
    private static final long FRAME_NANOS = Math.round(1e9 * STEP);
    private static final int MAX_CATCH_UP_STEPS = 5;

    private final Controls controls = new Controls();
    private final BufferedImage buffer;
    private final AtomicBoolean framePending = new AtomicBoolean();
    private Screen screen;
    private long clockStart;
    private long lastStep;
    private double frameSeconds = STEP;
    private long lastFrame;
    private double renderMillis;

    GamePanel() {
        setPreferredSize(new Dimension(Screen.WIDTH, Screen.HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false); // Tab swaps weapons
        // Compose the pixel-art layers in system memory and present the completed frame in one blit.
        buffer = new BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_RGB);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                controls.keyPressed(event.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent event) {
                controls.keyReleased(event.getKeyCode());
            }
        });
    }

    void setScreen(Screen next) {
        screen = next;
    }

    Controls controls() {
        return controls;
    }

    Screen screen() {
        return screen;
    }

    void start() {
        if (clockStart != 0) return;
        clockStart = System.nanoTime();
        lastFrame = clockStart;
        requestFocusInWindow();
        var clock = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "game-frame-clock");
            thread.setDaemon(true);
            return thread;
        });
        clock.scheduleAtFixedRate(this::requestFrame, FRAME_NANOS, FRAME_NANOS, TimeUnit.NANOSECONDS);
    }

    private void requestFrame() {
        // Allow one queued frame while the EDT finishes drawing the current one.
        if (!framePending.compareAndSet(false, true)) return;
        SwingUtilities.invokeLater(() -> {
            framePending.set(false);
            tick();
        });
    }

    void clearInput() {
        controls.clear();
    }

    private void tick() {
        long now = System.nanoTime();
        long due = (now - clockStart) / FRAME_NANOS;
        int steps = (int) Math.min(MAX_CATCH_UP_STEPS, due - lastStep);
        if (steps <= 0) return;
        lastStep = due;
        for (int step = 0; step < steps; step++) {
            if (screen != null) {
                screen.update(STEP, controls);
            }
            fade = Math.max(0, fade - STEP);
            controls.endTick();
        }
        double sinceFrame = (now - lastFrame) / 1e9;
        lastFrame = now;
        frameSeconds = frameSeconds * 0.9 + 0.1 * sinceFrame;
        long r0 = System.nanoTime();
        draw(buffer.createGraphics());
        renderMillis = renderMillis * 0.9 + 0.1 * (System.nanoTime() - r0) / 1e6;
        paintImmediately(0, 0, getWidth(), getHeight());
    }

    double fps() {
        return 1.0 / frameSeconds;
    }

    private void draw(Graphics2D canvas) {
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        Art.fill(canvas, 0xFF000000, 0, 0, Screen.WIDTH, Screen.HEIGHT);
        if (screen != null) {
            screen.render(canvas);
        }
        if (paperFilter) drawPaperFilter(canvas);
        if (fade > 0) {
            Art.fill(canvas, (int) Math.min(255, fade / FADE_SECONDS * 255) << 24, 0, 0, Screen.WIDTH, Screen.HEIGHT);
        }
        canvas.dispose();
    }

    private static final double FADE_SECONDS = 0.35;
    private double fade;
    private boolean paperFilter;
    private BufferedImage paperOverlay;

    void fadeIn() {
        fade = FADE_SECONDS;
    }

    void setPaperFilter(boolean on) {
        paperFilter = on;
    }

    private void drawPaperFilter(Graphics2D g) {
        if (paperOverlay == null) paperOverlay = paperFilterImage();
        g.drawImage(paperOverlay, 0, 0, null);
    }

    // Old paper: a soft dark vignette and faint blue squares.
    static BufferedImage paperFilterImage() {
        return Art.get("ui/paper-filter");
    }

    BufferedImage snapshot() {
        double savedFade = fade;
        fade = 0;                    // screenshots show the screen itself, not the fade-in
        try {
            BufferedImage copy = new BufferedImage(Screen.WIDTH * SNAPSHOT_SCALE, Screen.HEIGHT * SNAPSHOT_SCALE,
                BufferedImage.TYPE_INT_RGB);
            Graphics2D g = copy.createGraphics();
            g.scale(SNAPSHOT_SCALE, SNAPSHOT_SCALE);
            draw(g);
            return copy;
        } finally {
            fade = savedFade;
        }
    }

    private Rectangle viewport() {
        double scale = Math.min(getWidth() / (double) Screen.WIDTH, getHeight() / (double) Screen.HEIGHT);
        int width = (int) Math.round(Screen.WIDTH * scale);
        int height = (int) Math.round(Screen.HEIGHT * scale);
        return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D display = (Graphics2D) graphics;
        Rectangle view = viewport();
        double deviceScale = display.getTransform().getScaleY();
        boolean shrinking = view.height * deviceScale < buffer.getHeight();
        display.setRenderingHint(RenderingHints.KEY_INTERPOLATION, shrinking
            ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        display.drawImage(buffer, view.x, view.y, view.width, view.height, null);
    }
}
