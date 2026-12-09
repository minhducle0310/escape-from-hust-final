import java.awt.Graphics2D;

final class PauseMenu {
    private enum Page { CLOSED, MENU, KEYS }

    static final String[] ITEMS = {"Tiếp tục", "Chơi lại", "Bảng phím", "Về menu"};
    static final Ui.ControlLabel PAUSE_KEY = new Ui.ControlLabel(Controls.Action.PAUSE, "Tạm dừng");

    private Page page = Page.CLOSED;
    private int selected;

    boolean isOpen() {
        return page != Page.CLOSED;
    }

    void open() {
        page = Page.MENU;
        selected = 0;
    }

    void update(Controls controls, LevelHooks hooks) {
        boolean back = controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK);
        boolean confirm = controls.pressed(Controls.Action.JUMP) || controls.pressed(Controls.Action.CONFIRM);
        if (page == Page.KEYS) {
            if (back || confirm) {
                page = Page.MENU;
                hooks.sound(Audio.Sfx.MENU_MOVE);
            }
            return;
        }
        if (back) {
            page = Page.CLOSED;
            return;
        }
        if (controls.pressed(Controls.Action.UP)) {
            selected = (selected + ITEMS.length - 1) % ITEMS.length;
            hooks.sound(Audio.Sfx.MENU_MOVE);
        }
        if (controls.pressed(Controls.Action.DOWN)) {
            selected = (selected + 1) % ITEMS.length;
            hooks.sound(Audio.Sfx.MENU_MOVE);
        }
        if (confirm) {
            hooks.sound(Audio.Sfx.MENU_SELECT);
            switch (selected) {
                case 0 -> page = Page.CLOSED;
                case 1 -> hooks.restart();
                case 2 -> page = Page.KEYS;
                default -> hooks.quitToMenu();
            }
        }
    }

    void draw(Graphics2D g, Controls bindings, double clock) {
        Ui.dim(g, 0.55f);
        if (page == Page.KEYS) {
            Art.draw(g, "level-pause/keys", 220, 70);
            int y = 140;
            for (Ui.ControlLabel row : Ui.REBINDABLE_CONTROLS) {
                Ui.keycap(g, Ui.keyName(bindings.keyFor(row.action())), 280, y - 4);
                y += 26;
            }
            Ui.keycap(g, Ui.keyName(bindings.keyFor(PAUSE_KEY.action())), 280, y - 4);
            return;
        }
        boolean lit = Ui.blink(clock + System.nanoTime() / 1e9);
        Art.draw(g, "level-pause/menu-" + selected + (lit ? "-on" : ""), Screen.WIDTH / 2, 120);
    }
}
