import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

final class GoatReactionRush extends Entity {
    private static final String ART = "boss/goat-reactions/";
    private static final int LANES = 6, LANE_WIDTH = 80;
    private static final int LEFT = (Screen.WIDTH - LANES * LANE_WIDTH) / 2;
    private static final int RIGHT = Screen.WIDTH - LEFT;
    private static final int FLOOR = (int) Level.GROUND_Y;
    private static final int ROWS = 12, OPENING_ROWS = 4, SPEED = 420, SHORT = 44, LONG = 166;
    private static final double WARNING = 1.35, FIRST_ROW = 0.52, STAGGER = 0.045;
    private static final double OPENING_BEAT = 0.80, QUICK_BEAT = 0.70;
    static final double FIRST_ROW_CLEARS = FIRST_ROW + 2 * STAGGER + (FLOOR + SHORT) / (double) SPEED;
    static final double DURATION = rowStart(ROWS - 1) + 2 * STAGGER + (FLOOR + LONG) / (double) SPEED;

    private double age;

    private GoatReactionRush() {
        super(Screen.WIDTH / 2.0, 0, (RIGHT - LEFT) / 2.0, 0);
        boss = true;
    }

    private static double rowStart(int row) {
        int openingGaps = Math.min(row, OPENING_ROWS - 1);
        return FIRST_ROW + openingGaps * OPENING_BEAT + (row - openingGaps) * QUICK_BEAT;
    }

    static List<Entity> create(double heroX) {
        List<Entity> pieces = new ArrayList<>();
        pieces.add(new GoatReactionRush());
        pieces.add(new SideWall(true));
        pieces.add(new SideWall(false));

        int safe = Math.max(0, Math.min(LANES - 1, (int) ((heroX - LEFT) / LANE_WIDTH)));
        int direction = safe < LANES / 2 ? 1 : -1;
        for (int row = 0; row < ROWS; row++) {
            if (safe + direction < 0 || safe + direction >= LANES) direction = -direction;
            int next = safe + direction;
            // Keep the current and next lanes open together. The next row keeps
            // the destination open while the player moves across the seam.
            boolean longNote = row % 3 != 0;
            double at = rowStart(row);
            for (int i = 0; i < LANES; i++) {
                int lane = (row + i) % LANES;
                if (lane == safe || lane == next) continue;
                double start = at + (lane % 3) * STAGGER;
                pieces.add(new Note(lane, start, longNote ? LONG : SHORT, (row + lane) % 2 == 0));
                longNote = false;
            }
            safe = next;
        }
        return pieces;
    }

    @Override
    void update(double dt, World world) {
        age += dt;
        if (age >= DURATION) dead = true;
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        int left = (int) Math.round(LEFT - cameraX);
        for (int lane = 0; lane < LANES; lane++) {
            Art.drawScaled(g, ART + "lane", left + lane * LANE_WIDTH, 0, 1, 0.33f);
        }
        if (age < WARNING) {
            Fonts.outlined(g, "Vào giữa! Né trái / phải", Fonts.f24,
                Screen.WIDTH / 2.0 - cameraX, FLOOR + 34, 0xFFFFFF, 0x14161C);
        }
    }

    private static final class SideWall extends Entity {
        private final boolean left;
        private double age;

        SideWall(boolean left) {
            // Put the center outside the screen so heroBounds always clamps
            // towards the lanes, even if the hero is still in the marked area.
            super(left ? -1 : Screen.WIDTH + 1, Screen.HEIGHT / 2.0, LEFT + 1, Screen.HEIGHT / 2.0);
            this.left = left;
            boss = true;
        }

        @Override
        void update(double dt, World world) {
            age += dt;
            solid = age >= WARNING;
            if (age >= DURATION) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            Art.drawScaled(g, ART + (left ? "wall-left" : "wall-right"),
                (left ? 0 : RIGHT) - cameraX, 0, 1, solid ? 0.9f : 0.35f);
        }
    }

    private static final class Note extends Entity {
        private static final int WIDTH = 66;
        private final double start;
        private final int length;
        private final String art;
        private double age;

        Note(int lane, double start, int length, boolean like) {
            super(LEFT + (lane + 0.5) * LANE_WIDTH, -length / 2.0, WIDTH / 2.0, length / 2.0);
            this.start = start;
            this.length = length;
            this.art = ART + (like ? "like" : "love");
            boss = true;
        }

        @Override
        void update(double dt, World world) {
            age += dt;
            if (age < start) return;
            y = (age - start) * SPEED - halfHeight;
            harmful = true;
            if (y - halfHeight >= FLOOR) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (!harmful || dead) return;
            int x = (int) Math.round(this.x - cameraX - halfWidth);
            int top = (int) Math.round(y - halfHeight);
            int head = top + length - SHORT;
            Graphics2D note = (Graphics2D) g.create();
            note.clipRect(x, 0, WIDTH, FLOOR);
            if (length > SHORT) Art.draw(note, art + "-tail", x, top);
            Art.draw(note, art + "-head", x, head);
            note.dispose();
        }
    }
}
