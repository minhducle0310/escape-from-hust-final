import java.awt.Graphics2D;

// The title: the campus drifting by, the game's name, "press a key"
final class TitleScreen implements Screen {
    private final App app;
    private double clock;

    TitleScreen(App app) {
        this.app = app;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (clock > 0.4 && (controls.confirm() || controls.anyPressedKey() >= 0)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            app.showMainMenu();
        }
    }

    @Override
    public void render(Graphics2D g) {
        double camera = (clock * 30) % (Level1.WIDTH - Screen.WIDTH);
        Ui.campus(g, app.campus(), camera, clock);
        Ui.dim(g, 0.25f);
        double bob = Math.sin(clock * 1.6) * 4;
        Ui.big(g, "ESCAPE", Screen.WIDTH / 2.0, 120 + bob);
        Ui.big(g, "FROM HUST", Screen.WIDTH / 2.0, 205 + bob);
        Fonts.outlined(g, "Thoát khỏi Bách Khoa", Fonts.f24, Screen.WIDTH / 2.0, 262, Ui.CHALK, Ui.INK);
        Ui.hero(g, app.assets, 1, 4 + (int) (clock * 6.5) % 4, 220, Level.GROUND_Y, 1.5, 1);
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("Nhấn {JUMP} hoặc Enter để bắt đầu"), Fonts.f24, Screen.WIDTH / 2.0, 360, 0xFFFFFF, Ui.INK);
        }
        Fonts.outlined(g, "Màn 1 · bản thử", Fonts.f12, Screen.WIDTH - 70, Screen.HEIGHT - 16, Ui.CHALK, Ui.INK);
    }
}
