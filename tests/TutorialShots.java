import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// Screenshots of the tutorial and combat moves. Args: outdir
public class TutorialShots {
    static String out;

    public static void main(String[] a) throws Exception {
        out = a[0];
        GameAssets assets = new GameAssets();
        LevelScreen t = new LevelScreen(assets, TutorialLevel.build(), () -> 60.0);
        Controls c = new Controls();

        t.teleport(420); run(t, c, 20); shot(t, "tut-1-jump");
        t.teleport(1500); hold(t, c, 70, KeyEvent.VK_DOWN); shot(t, "tut-2-duck");
        t.teleport(3560); hold(t, c, 26, KeyEvent.VK_Z); shot(t, "tut-3-shoot");
        t.teleport(4300);
        c.keyPressed(KeyEvent.VK_RIGHT); c.keyPressed(KeyEvent.VK_SPACE); run(t, c, 30);
        c.keyReleased(KeyEvent.VK_RIGHT); c.keyReleased(KeyEvent.VK_SPACE); shot(t, "tut-4-parry");
        t.teleport(5250); t.hero().gainCards(1); run(t, c, 5);
        tap(t, c, KeyEvent.VK_X); run(t, c, 14); shot(t, "tut-5-special");
        t.teleport(5900); run(t, c, 5);
        c.keyPressed(KeyEvent.VK_C); c.keyPressed(KeyEvent.VK_UP); c.keyPressed(KeyEvent.VK_RIGHT);
        hold(t, c, 20, KeyEvent.VK_Z); shot(t, "tut-6-lock");
        c.keyReleased(KeyEvent.VK_C); c.keyReleased(KeyEvent.VK_UP); c.keyReleased(KeyEvent.VK_RIGHT);

        // Every weapon's normal shot and powered special on the campus.
        LevelScreen l = new LevelScreen(assets, Level1.build(), () -> 60.0);
        Weapon[] ws = Weapon.values();
        for (int i = 0; i < ws.length; i++) {
            l.hero().setLoadout(new Loadout(ws[i], ws[(i + 1) % 4], Passive.NONE));
            l.teleport(2500);
            run(l, c, 5);
            hold(l, c, 24, KeyEvent.VK_Z);
            l.hero().gainCards(5);
            tap(l, c, KeyEvent.VK_X);
            hold(l, c, 16, KeyEvent.VK_Z);
            shot(l, "weapon-" + ws[i].name().toLowerCase());
        }
    }

    static void run(LevelScreen s, Controls c, int n) { for (int i = 0; i < n; i++) { s.update(1 / 60.0, c); c.endTick(); } }
    static void hold(LevelScreen s, Controls c, int n, int key) { c.keyPressed(key); run(s, c, n); c.keyReleased(key); }
    static void tap(LevelScreen s, Controls c, int key) { c.keyPressed(key); run(s, c, 1); c.keyReleased(key); }

    static void shot(LevelScreen s, String name) throws Exception {
        BufferedImage img = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(2, 2);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        s.render(g);
        g.dispose();
        ImageIO.write(img, "png", new File(out, name + ".png"));
    }
}
