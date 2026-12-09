import java.awt.Graphics2D;

// Chơi, Hướng dẫn, Cài đặt, Thoát
final class MainMenuScreen implements Screen {
    private static final String[] ITEMS = {"Chơi", "Hướng dẫn", "Cài đặt", "Thoát"};
    private final App app;
    private int index;
    private double clock;

    MainMenuScreen(App app) {
        this.app = app;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (controls.pressed(Controls.Action.UP)) { index = (index + ITEMS.length - 1) % ITEMS.length; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { index = (index + 1) % ITEMS.length; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.confirm()) {
            app.sound(Audio.Sfx.MENU_SELECT);
            switch (index) {
                case 0 -> app.play();
                case 1 -> app.startTutorial(false);
                case 2 -> app.showSettings(this);
                default -> app.quit();
            }
        } else if (controls.pressed(Controls.Action.BACK) || controls.pressed(Controls.Action.PAUSE)) {
            app.showTitle();
        }
    }

    @Override
    public void render(Graphics2D g) {
        double camera = (2000 + clock * 30) % (Level1.WIDTH - Screen.WIDTH);
        Ui.campus(g, app.campus(), camera, clock);
        Ui.dim(g, 0.35f);
        Ui.big(g, "ESCAPE FROM HUST", Screen.WIDTH / 2.0, 70);
        Ui.board(g, 320, 140, 320, 270);
        Ui.menu(g, ITEMS, index, Screen.WIDTH / 2, 205, 56, clock);
        Ui.hero(g, app.assets, 1, 4 + (int) (clock * 6.5) % 4, 180, Level.GROUND_Y, 1.5, 1);
        int x = 260;
        g.setFont(Fonts.f12);
        x += Ui.keycap(g, "↑↓", x, Screen.HEIGHT - 44) + 6;
        Fonts.outlined(g, "chọn", Fonts.f12, x + 16, Screen.HEIGHT - 32, 0xFFFFFF, Ui.INK);
        x += 50;
        x += Ui.keycap(g, Ui.keyName(app.controls().keyFor(Controls.Action.JUMP)), x, Screen.HEIGHT - 44) + 6;
        Fonts.outlined(g, "xác nhận", Fonts.f12, x + 26, Screen.HEIGHT - 32, 0xFFFFFF, Ui.INK);
        x += 80;
        x += Ui.keycap(g, "Esc", x, Screen.HEIGHT - 44) + 6;
        Fonts.outlined(g, "quay lại", Fonts.f12, x + 24, Screen.HEIGHT - 32, 0xFFFFFF, Ui.INK);
    }
}
