import java.awt.Graphics2D;

// A short in-level encounter on the walk from the TV arena to Parabol.
final class GoatEntrance {
    private static final double FALL = 0.55, SPEAK = FALL + 0.18, END = SPEAK + 3.0;
    private final double x;
    private final LevelHooks hooks;
    private double time;

    GoatEntrance(double x, LevelHooks hooks) {
        this.x = x;
        this.hooks = hooks;
    }

    boolean update(double dt, Controls controls) {
        double before = time;
        time += dt;
        if (before < FALL && time >= FALL) hooks.sound(Audio.Sfx.EXPLODE);
        if (time >= END) return true;
        boolean confirm = time >= SPEAK + 0.7 && controls.confirm();
        if (confirm) {
            controls.consume(Controls.Action.JUMP);
            controls.consume(Controls.Action.CONFIRM);
        }
        return confirm;
    }

    void draw(Graphics2D g, double cameraX) {
        double sx = x - cameraX;
        double fall = Math.min(1, time / FALL);
        Art.draw(g, "goat-scene/arrival", sx, -16 + (Level.GROUND_Y + 16) * fall * fall);
        double dust = time - FALL;
        if (dust >= 0 && dust < 0.35) {
            Art.drawScaled(g, "campus-fx/smoke", sx, Level.GROUND_Y - 8,
                1.4 + dust * 3, (float) (1 - dust / 0.35));
        }
        // “Em nghĩ nơi này dễ thoát thế sao”
        if (time >= SPEAK) Art.draw(g, "goat-scene/threat", sx, Level.GROUND_Y - 132);
    }
}
