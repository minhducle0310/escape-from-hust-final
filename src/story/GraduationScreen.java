import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.util.Locale;

final class GraduationScreen implements Screen {
    private static final double CREDITS_AT = 6.4, CONTINUE_AT = 7.2, FADE = 0.6;
    private final StoryFrames clip = new StoryFrames("graduation");
    private final Runnable onDone;
    private final String result;
    private final int resultColor;
    private double clock;
    private boolean done;

    GraduationScreen(App app, double grade, Runnable onDone) {
        this.onDone = onDone;
        String score = grade == Math.rint(grade) ? String.valueOf((int) grade)
            : String.format(Locale.ROOT, "%.1f", grade).replace('.', ',');
        result = "Tốt nghiệp loại " + ResultsScreen.label(grade) + " (điểm " + score + ")";
        resultColor = grade >= 9 ? 0xFFE066 : 0xFFFFFF;
        app.sound(Audio.Sfx.VICTORY);
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        boolean skip = controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK);
        if (!done && (skip || clock >= CONTINUE_AT && controls.confirm())) {
            done = true;
            onDone.run();
        }
    }

    @Override
    public void render(Graphics2D g) {
        clip.draw(g, clock, 0, 0, 1);
        if (clock <= CREDITS_AT) return;
        var old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, (clock - CREDITS_AT) / FADE)));
        Fonts.outlined(g, result, Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT - 72, resultColor, Ui.INK);
        if (clock >= CONTINUE_AT && Ui.blink(clock)) {
            Fonts.outlined(g, Controls.text("Nhấn {JUMP} để xem bảng điểm"), Fonts.f24,
                Screen.WIDTH / 2.0, Screen.HEIGHT - 30, 0xFFFFFF, Ui.INK);
        }
        g.setComposite(old);
    }
}
