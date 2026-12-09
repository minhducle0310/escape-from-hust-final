import java.awt.Graphics2D;
import java.util.List;

// Before every level: two weapons and one available passive
final class LoadoutScreen implements Screen {
    private static final List<Weapon> WEAPONS = List.of(Weapon.values());
    private static final int OPTION_LEFT = 394, OPTION_RIGHT = 776, ICON_CENTER = 325;
    private final App app;
    private final Runnable start;
    private final List<Passive> passives;
    private Weapon first, second;
    private Passive passive;
    private int row;            // 0 weapon 1, 1 weapon 2, 2 passive, 3 start
    private double clock;

    LoadoutScreen(App app, Runnable start) {
        this.app = app;
        this.start = start;
        passives = app.save.availablePassives();
        Loadout l = app.save.loadout;
        first = l.first();
        second = l.second();
        passive = passives.contains(l.passive()) ? l.passive() : Passive.NONE;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (controls.pressed(Controls.Action.UP)) { row = (row + 3) % 4; app.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { row = (row + 1) % 4; app.sound(Audio.Sfx.MENU_MOVE); }
        int dir = controls.pressed(Controls.Action.RIGHT) ? 1 : controls.pressed(Controls.Action.LEFT) ? -1 : 0;
        if (dir != 0 && row < 3) {
            app.sound(Audio.Sfx.MENU_MOVE);
            if (row == 0) first = cycle(first, second, dir);
            else if (row == 1) second = cycle(second, first, dir);
            else passive = cyclePassive(dir);
        }
        if (controls.confirm()) {
            if (row < 3) {
                row = 3;
                app.sound(Audio.Sfx.MENU_MOVE);
            } else {
                app.sound(Audio.Sfx.MENU_SELECT);
                app.save.loadout = new Loadout(first, second, passive);
                app.save.write();
                start.run();
            }
        } else if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            app.sound(Audio.Sfx.MENU_SELECT);
            app.showMainMenu();
        }
    }

    private Weapon cycle(Weapon current, Weapon other, int dir) {
        int i = Math.floorMod(WEAPONS.indexOf(current) + dir, WEAPONS.size());
        if (WEAPONS.get(i) == other) i = Math.floorMod(i + dir, WEAPONS.size());
        return WEAPONS.get(i);
    }

    private Passive cyclePassive(int dir) {
        return passives.get(Math.floorMod(passives.indexOf(passive) + dir, passives.size()));
    }

    @Override
    public void render(Graphics2D g) {
        Ui.notebook(g, clock);
        Ui.big(g, "CHỌN TRANG BỊ", Screen.WIDTH / 2.0, 52);
        Ui.board(g, 130, 100, 700, 280);
        boolean lit = Ui.blink(clock);
        String[] labels = {"Vũ khí 1", "Vũ khí 2", "Nội tại"};
        for (int i = 0; i < 3; i++) {
            int y = 150 + i * 80;
            boolean on = row == i;
            if (on) {
                if (lit) Art.drawSized(g, "level-ui/menu-highlight", 146, y - 30, 668, 64);
                Ui.pointer(g, 160, y, Ui.GOLD);
            }
            Fonts.outlined(g, labels[i], Fonts.f24, 226, y - 2, on && lit ? Ui.GOLD : Ui.CHALK, Ui.INK);
            Art.drawSized(g, "study-hud/weapon-slot", ICON_CENTER - 24, y - 24, 48, 48);
            if (i < 2) {
                Weapon w = i == 0 ? first : second;
                Glyphs.draw(g, w.glyph, ICON_CENTER, y, 4, w.core, w.glow);
                drawOption(g, w.displayName, w.shotDescription + " · Chiêu: " + w.specialName, y, on);
            } else {
                Fonts.outlined(g, passive.icon(), passive.icon().length() > 2 ? Fonts.f12 : Fonts.f24,
                    ICON_CENTER, y - 2, Ui.GOLD, Ui.INK);
                drawOption(g, passive.displayName, passive.description, y, on);
            }
        }
        boolean on = row == 3 && lit;
        int bx = Screen.WIDTH / 2 - 110, by = 400;
        Ui.card(g, bx, by, 220, 46, on ? CampusArt.HUST_RED : 0x9E0F1E, on);
        Fonts.outlined(g, "VÀO THI!", Fonts.f24, Screen.WIDTH / 2.0, by + 20, 0xFFFFFF, Ui.INK);
        Ui.subtitle(g, Controls.text("{UP}{DOWN} chọn ô · {LEFT}{RIGHT} đổi trang bị · {SWAP} đổi vũ khí trong trận"), clock);
    }

    private void drawOption(Graphics2D g, String name, String description, int y, boolean selected) {
        if (selected) {
            Fonts.outlined(g, "<", Fonts.f24, OPTION_LEFT - 18, y - 12, Ui.GOLD, Ui.INK);
            Fonts.outlined(g, ">", Fonts.f24, OPTION_RIGHT + 18, y - 12, Ui.GOLD, Ui.INK);
        }
        g.setFont(Fonts.f24);
        LevelText.outlinedAt(g, name, OPTION_LEFT, y - 4, Ui.CHALK, Ui.INK);
        g.setFont(Fonts.f12);
        int baseline = y + 14;
        for (String line : Ui.wrap(g, description, Fonts.f12, OPTION_RIGHT - OPTION_LEFT - 4)) {
            LevelText.outlinedAt(g, line, OPTION_LEFT, baseline, 0xB9C2B4, Ui.INK);
            baseline += 14;
        }
    }
}
