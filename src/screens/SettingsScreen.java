import java.awt.Graphics2D;

// Volumes, full screen, the squared-paper filter, and a way to the key bindings
final class SettingsScreen implements Screen {
    private final App app;
    private final Screen back;
    private int index;
    private double clock;

    SettingsScreen(App app, Screen back) {
        this.app = app;
        this.back = back;
    }

    private String[] rows() {
        Save s = app.save;
        return new String[]{
            "Âm lượng nhạc", "Âm lượng hiệu ứng", "Toàn màn hình", "Hiệu ứng giấy ô ly", "Đổi phím...", "Dev setting", "Độ khó", "Quay lại"};
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        int n = rows().length;
        if (controls.pressed(Controls.Action.UP)) { index = (index + n - 1) % n; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { index = (index + 1) % n; app.sound(Audio.Sfx.MENU_MOVE); }
        int dir = controls.pressed(Controls.Action.RIGHT) ? 1 : controls.pressed(Controls.Action.LEFT) ? -1 : 0;
        boolean ok = controls.confirm();
        Save s = app.save;
        switch (index) {
            case 0 -> { if (dir != 0) { s.musicVolume = clamp(s.musicVolume + dir); changed(); } }
            case 1 -> { if (dir != 0) { s.sfxVolume = clamp(s.sfxVolume + dir); changed(); app.sound(Audio.Sfx.COIN); } }
            case 2 -> { if (dir != 0 || ok) { app.toggleFullScreen(); changed(); } }
            case 3 -> { if (dir != 0 || ok) { s.paperFilter = !s.paperFilter; changed(); } }
            case 4 -> { if (ok) { app.sound(Audio.Sfx.MENU_SELECT); app.showControls(this); return; } }
            case 5 -> { if (dir != 0 || ok) { s.devMode = !s.devMode; changed(); } }
            case 6 -> { if (dir != 0 || ok) { s.easy = !s.easy; changed(); } }
            default -> { if (ok) { leave(); return; } }
        }
        if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) leave();
    }

    private void changed() {
        app.sound(Audio.Sfx.MENU_MOVE);
        app.saveSettingsAndKeys();
    }

    private void leave() {
        app.sound(Audio.Sfx.MENU_SELECT);
        app.saveSettingsAndKeys();
        app.go(back);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(10, v));
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "CÀI ĐẶT", Screen.WIDTH / 2.0, 62);
        Ui.board(g, 170, 104, 620, 392);
        String[] rows = rows();
        Save s = app.save;
        boolean lit = Ui.blink(clock);
        for (int i = 0; i < rows.length; i++) {
            int y = 150 + i * 45;
            boolean on = i == index;
            if (on) {
                if (lit) Ui.highlight(g, 190, y - 24, 580, 40);
                Ui.pointer(g, 200 + (int) (Math.sin(clock * 8) * 3), y - 4, Ui.GOLD);
            }
            g.setFont(Fonts.f24);
            Fonts.outlined(g, rows[i], Fonts.f24, 380, y - 6, on && lit ? Ui.GOLD : Ui.CHALK, Ui.INK);
            switch (i) {
                case 0 -> bar(g, 560, y - 16, s.musicVolume);
                case 1 -> bar(g, 560, y - 16, s.sfxVolume);
                case 2 -> Fonts.outlined(g, s.fullScreen ? "< Bật >" : "< Tắt >", Fonts.f24, 640, y - 6, Ui.CHALK, Ui.INK);
                case 3 -> Fonts.outlined(g, s.paperFilter ? "< Bật >" : "< Tắt >", Fonts.f24, 640, y - 6, Ui.CHALK, Ui.INK);
                case 5 -> Fonts.outlined(g, s.devMode ? "< Bật: mở hết >" : "< Tắt >", Fonts.f24, 640, y - 6,
                    s.devMode ? 0xFF8A3D : Ui.CHALK, Ui.INK);
                case 6 -> Fonts.outlined(g, "< " + s.difficultyName() + " >", Fonts.f24, 640, y - 6, Ui.CHALK, Ui.INK);
                default -> { }
            }
        }
        Fonts.outlined(g, Controls.text("{UP}{DOWN} chọn   {LEFT} {RIGHT} chỉnh   {JUMP} xác nhận   Esc quay lại"), Fonts.f12,
            Screen.WIDTH / 2.0, Screen.HEIGHT - 30, 0x2A2D33, Ui.PAPER);
    }

    private void bar(Graphics2D g, int x, int y, int value) {
        for (int i = 0; i < 10; i++) {
            Art.drawSized(g, i < value ? "campus-hud/card-full" : "campus-hud/card-empty", x + i * 17, y, 14, 22);
        }
        Fonts.outlined(g, String.valueOf(value), Fonts.f24, x + 190, y + 10, Ui.CHALK, Ui.INK);
    }
}
