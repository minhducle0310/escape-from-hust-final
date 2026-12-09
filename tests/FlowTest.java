import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

// Drives the real screens
public class FlowTest {
    static App app;
    static GamePanel panel;
    static String out;

    public static void main(String[] a) throws Exception {
        out = a[0];
        Path save = Path.of("save.json"), backup = Path.of(out, "save.backup.json");
        boolean hadSave = Files.exists(save);
        if (hadSave) Files.move(save, backup, StandardCopyOption.REPLACE_EXISTING);
        try {
            SwingUtilities.invokeAndWait(() -> {
                panel = new GamePanel();
                Save s = Save.load();
                s.musicVolume = 0;
                s.sfxVolume = 0;
                app = new App(new GameAssets(), panel, s, new Audio());
            });
            SwingUtilities.invokeAndWait(FlowTest::run);
        } finally {
            Files.deleteIfExists(save);
            if (hadSave) Files.move(backup, save, StandardCopyOption.REPLACE_EXISTING);
        }
        System.exit(0);
    }

    static void run() {
        try {
            app.showTitle();
            tick(60); shot("ui-1-title");
            key(KeyEvent.VK_SPACE); tick(30); shot("ui-2-menu");
            key(KeyEvent.VK_SPACE); tick(30);
            check("First Chơi runs the tutorial", panel.screen() instanceof LevelScreen tutorial && tutorial.tutorial());
            key(KeyEvent.VK_ESCAPE); tick(10); shot("ui-9-pause");
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(10); shot("ui-10-pause-keys");
            key(KeyEvent.VK_SPACE); tick(5);
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(20);
            check("Pause returns to the main menu", panel.screen() instanceof MainMenuScreen);

            key(KeyEvent.VK_SPACE);
            LevelScreen tutorial = (LevelScreen) panel.screen();
            Entity door = tutorial.entities().stream().filter(e -> e instanceof TutorialProps.ExitDoor).findFirst().orElseThrow();
            tutorial.teleport(door.x);
            tick(30);
            check("Tutorial completion opens loadout directly", panel.screen() instanceof LoadoutScreen && app.save.tutorialDone);
            shot("ui-15-loadout");
            key(KeyEvent.VK_LEFT);
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_RIGHT); tick(5); shot("ui-16-loadout-integral");
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_RIGHT);
            key(KeyEvent.VK_DOWN); key(KeyEvent.VK_SPACE); tick(30);
            check("Màn 1 opens with its comic", panel.screen() instanceof ComicScreen);
            key(KeyEvent.VK_ESCAPE); tick(30);
            check("level 1 started", panel.screen() instanceof LevelScreen);
            LevelScreen level = (LevelScreen) panel.screen();
            Loadout selected = new Loadout(Weapon.PI, Weapon.INTEGRAL, Passive.MOT_DEM);
            check("both weapons and the passive are available with zero points",
                app.save.coinsTaken(1).isEmpty() && level.hero().loadout().equals(selected));
            check("loadout persists", Save.load().loadout.equals(selected));
            tick(60); shot("ui-17-level");
            for (int i = 0; i < 3; i++) { level.hero().hurt(true); tick(100); }
            tick(1); level.hero().hurt(true); tick(50); shot("ui-18-death-progress");

            loseToGoat();
            app.startLevel1();
            escapeThroughGoat((LevelScreen) panel.screen());
            tick(60 * 5); shot("ui-11-results");
            Save win = Save.load();
            check("graduation, grade and collected points saved",
                win.graduated && win.bestGrade.containsKey(1) && win.coinsTaken(1).size() == 3);
            key(KeyEvent.VK_SPACE);
            check("Results return to main menu", panel.screen() instanceof MainMenuScreen);
            key(KeyEvent.VK_SPACE);
            check("Returning players go directly to loadout", panel.screen() instanceof LoadoutScreen);

            app.showSettings(new MainMenuScreen(app)); tick(20); shot("ui-19-settings");
            for (int i = 0; i < 6; i++) key(KeyEvent.VK_DOWN);
            key(KeyEvent.VK_RIGHT);
            check("Difficulty can be changed from Settings", Save.load().easy);
            app.showControls(new MainMenuScreen(app)); tick(20); shot("ui-20-controls");
            Path save = Path.of("save.json");
            String json = Files.readString(save).replace("\"PI\", \"INTEGRAL\"", "\"SIGMA\", \"PLUS\"");
            Files.writeString(save, json.replaceFirst("\\{", "{\"weapons\":[\"PLUS\",\"SIGMA\"],"));
            Save legacy = Save.load();
            check("legacy Sigma is replaced and the surviving weapon keeps its slot",
                legacy.loadout.equals(new Loadout(Weapon.TIMES, Weapon.PLUS, Passive.MOT_DEM)));
            check("legacy migration preserves grades and collected points",
                legacy.bestGrade.containsKey(1) && legacy.coinsTaken(1).size() == 3);
            Files.writeString(save, Files.readString(save).replace("\"MOT_DEM\"", "\"QUAN_HE\""));
            check("Old hidden-route loadouts still load", Save.load().loadout.passive() == Passive.NONE);
        } catch (Exception e) {
            throw new AssertionError("Could not complete the screen flow test", e);
        }
    }

    private static void loseToGoat() throws Exception {
        app.startLevel1();
        LevelScreen road = (LevelScreen) panel.screen();
        road.bossDefeated();
        road.teleport(road.level().goatEncounterX);
        tick(230);
        check("The defeat test enters GOAT's room",
            panel.screen() instanceof LevelScreen room && room.level().theme == Level.Theme.GOAT_OFFICE);
        LevelScreen room = (LevelScreen) panel.screen();
        room.hero().setLoadout(new Loadout(Weapon.PLUS, Weapon.TIMES, Passive.HOC_BA));
        room.hero().hurt(true);
        tick(100);
        room.hero().hurt(true);
        tick(145);
        check("Losing to GOAT opens the farm comic", panel.screen() instanceof ComicScreen);
        check("Losing to GOAT leaves graduation and grades unearned",
            !Save.load().graduated && Save.load().bestGrade.isEmpty());
        tick(60); shot("goat-defeat-farm-1");
        key(KeyEvent.VK_SPACE);
        tick(60); shot("goat-defeat-farm-2");
        key(KeyEvent.VK_SPACE);
        check("The farm comic returns to the main menu", panel.screen() instanceof MainMenuScreen);
    }

    private static void escapeThroughGoat(LevelScreen road) throws Exception {
        for (int i : new int[]{0, 2, 4}) {
            Level.Coin coin = road.level().coins.get(i);
            road.teleport(coin.x());
            road.hero().y = coin.y() + road.hero().height() / 2;
            tick(1);
        }
        road.teleport(Level1.ARENA_LEFT + 110);
        tick(5);
        BossTV tv = road.entities().stream().filter(BossTV.class::isInstance).map(BossTV.class::cast).findFirst().orElseThrow();
        testTvBlackout(road, tv);
        tv.damage(tv.health + 1, road);
        tick(1);
        check("The lights turn back on when the CRT is defeated", brightnessAtSky() > 250);
        tick(180);
        check("The CRT boss starts the walk toward Parabol", road.walkingOut());
        for (int i = 0; i < 900 && road.hero().x < road.level().goatEncounterX; i++) tick(1);
        tick(30); shot("goat-entrance-drop");
        tick(40); shot("goat-entrance-dialogue");
        check("GOAT interrupts the walk in the level, before the gate",
            panel.screen() == road && road.hero().x >= road.level().goatEncounterX && road.hero().x < Level1.PARABOL_X);
        tick(165);
        check("The dialogue leads automatically to GOAT's room",
            panel.screen() instanceof LevelScreen room && room.level().theme == Level.Theme.GOAT_OFFICE);
        LevelScreen room = (LevelScreen) panel.screen();
        check("GOAT room keeps the chosen loadout", room.hero().loadout().equals(road.hero().loadout()));
        tick(195); shot("goat-room");
        GoatBoss goat = room.entities().stream().filter(GoatBoss.class::isInstance).map(GoatBoss.class::cast).findFirst().orElseThrow();
        for (int i = 0; i < 2; i++) {
            room.addShot(Shot.fire(Weapon.PLUS, goat.x, goat.y, 0, 0, GoatBoss.MAX_HEALTH)[0]);
        }
        tick(1);
        check("A lethal burst stops at GOAT's phase threshold",
            goat.health == GoatBoss.MAX_HEALTH / 2 && !goat.shootable);
        for (int i = 0; i < 220 && room.entities().stream().noneMatch(GoatReactionRush.class::isInstance); i++) tick(1);
        check("GOAT opens phase 2 with the falling reactions",
            goat.phase() == 2 && room.entities().stream().anyMatch(GoatReactionRush.class::isInstance));
        goat.damage(goat.health + 1, room);
        check("GOAT survives until the first row of reactions reaches the floor",
            goat.health == GoatBoss.MAX_HEALTH / 2 && !goat.shootable);
        for (int i = 0; i < 150 && !goat.shootable; i++) tick(1);
        check("GOAT takes damage again during the barrage", goat.shootable);
        goat.damage(goat.health + 1, room);
        tick(275);
        check("Defeating GOAT opens graduation", panel.screen() instanceof GraduationScreen);
        tick(445); shot("goat-victory-graduation");
        key(KeyEvent.VK_SPACE);
        check("Graduation leads to results", panel.screen() instanceof ResultsScreen);
    }

    private static void testTvBlackout(LevelScreen road, BossTV tv) throws Exception {
        road.hero().setDevHealth(true);
        tv.damage(tv.health - BossTV.MAX_HEALTH * 0.1, road);
        tick(200);
        int lit = brightnessAtSky();
        shot("crt-blackout-flash");
        tick(20);
        check("The CRT blackout flickers between lit and dark", lit > 250 && brightnessAtSky() < lit - 100);
        var keys = road.entities().stream().filter(e -> e instanceof BossTV.FlyingKey && e.harmful).toList();
        check("The CRT throws three keys with one pink parry", keys.size() == 3 && keys.stream().filter(e -> e.parryable).count() == 1);
        shot("crt-blackout-keys");
        tick(100);
        check("The ground-level AC wave follows the key volley",
            road.entities().stream().anyMatch(e -> e instanceof BossTV.StaticWave && e.harmful));
        tick(55);
        shot("crt-blackout-ac");
    }

    private static int brightnessAtSky() {
        var image = panel.snapshot();
        int color = image.getRGB(image.getWidth() / 2, image.getHeight() / 24);
        return (color >> 16 & 255) + (color >> 8 & 255) + (color & 255);
    }

    static void key(int code) {
        panel.controls().keyPressed(code);
        tick(1);
        panel.controls().keyReleased(code);
        tick(1);
    }

    static void tick(int n) {
        for (int i = 0; i < n; i++) {
            panel.screen().update(1 / 60.0, panel.controls());
            panel.controls().endTick();
        }
    }

    static void shot(String name) throws Exception {
        ImageIO.write(panel.snapshot(), "png", new File(out, name + ".png"));
    }

    static void check(String what, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) throw new AssertionError(what);
    }
}
