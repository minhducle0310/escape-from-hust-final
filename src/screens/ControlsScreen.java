import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

// Shows every action with its key; Z on a row waits for a new key
final class ControlsScreen implements Screen {
    private final App app;
    private final Screen back;
    private int index;
    private boolean waiting;
    private double clock;

    ControlsScreen(App app, Screen back) {
        this.app = app;
        this.back = back;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        int bindings = Ui.REBINDABLE_CONTROLS.size();
        int rows = bindings + 2;
        if (waiting) {
            int key = controls.anyPressedKey();
            if (key == KeyEvent.VK_ESCAPE) {
                waiting = false;
            } else if (key >= 0 && key != KeyEvent.VK_F11) {
                controls.rebind(Ui.REBINDABLE_CONTROLS.get(index).action(), key);
                waiting = false;
                app.sound(Audio.Sfx.MENU_SELECT);
                app.saveSettingsAndKeys();
                controls.clear();
            }
            return;
        }
        if (controls.pressed(Controls.Action.UP)) { index = (index + rows - 1) % rows; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { index = (index + 1) % rows; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.CONFIRM) || controls.pressed(Controls.Action.JUMP)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            if (index < bindings) {
                waiting = true;
                controls.clear();
            } else if (index == bindings) {
                controls.restoreDefaults();
                app.saveSettingsAndKeys();
            } else {
                app.go(back);
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.go(back);
        }
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "ĐỔI PHÍM", Screen.WIDTH / 2.0, 50);
        Ui.board(g, 180, 86, 600, 420);
        Controls c = app.controls();
        boolean lit = Ui.blink(clock);
        int bindings = Ui.REBINDABLE_CONTROLS.size();
        for (int i = 0; i < bindings + 2; i++) {
            int y = 116 + i * 30;
            boolean on = i == index;
            if (on) {
                if (lit) Ui.highlight(g, 196, y - 18, 568, 30);
                Ui.pointer(g, 206, y - 3, Ui.GOLD);
            }
            if (i < bindings) {
                Ui.ControlLabel row = Ui.REBINDABLE_CONTROLS.get(i);
                Fonts.outlined(g, row.text(), Fonts.f24, 380, y - 4, on && lit ? Ui.GOLD : Ui.CHALK, Ui.INK);
                if (on && waiting) {
                    Fonts.outlined(g, (int) (clock * 3) % 2 == 0 ? "Nhấn phím mới..." : "", Fonts.f24, 630, y - 4, 0xFFFFFF, Ui.INK);
                } else {
                    Ui.keycap(g, Ui.keyName(c.keyFor(row.action())), 590, y - 16);
                }
            } else {
                String label = i == bindings ? "Khôi phục mặc định" : "Quay lại";
                Fonts.outlined(g, label, Fonts.f24, 480, y - 4, on && lit ? Ui.GOLD : Ui.CHALK, Ui.INK);
            }
        }
        Fonts.outlined(g, "Esc luôn là Tạm dừng · F11 bật/tắt toàn màn hình", Fonts.f12,
            Screen.WIDTH / 2.0, Screen.HEIGHT - 18, 0x2A2D33, Ui.PAPER);
    }
}
