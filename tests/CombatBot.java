import java.awt.event.KeyEvent;

// A rough run-and-gun player for Màn 1, through the real controls.
public class CombatBot {
    public static void main(String[] a) {
        Level level = Level1.build();
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        Controls c = new Controls();
        Hero h = s.hero();
        int ticks = 0, hits = 0, lastHealth = h.health();
        double matrixStart = -1, matrixEnd = -1;
        boolean wasLocked = false;
        int[] all = {KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_C, KeyEvent.VK_Z};
        while (h.x < level.arenaLeft && ticks < 60 * 600) {
            for (int k : all) c.keyReleased(k);
            c.keyPressed(KeyEvent.VK_Z);
            boolean locked = s.cameraLocked();
            Entity target = nearestEnemy(s, locked ? 2000 : 520);
            boolean jump = false;
            if (locked) {
                if (matrixStart < 0) matrixStart = ticks / 60.0;
                // Stand and lock-aim at the nearest tile; drift under the matrix centre.
                c.keyPressed(KeyEvent.VK_C);
                if (target != null) aim(c, h, target, true);
            } else {
                c.keyPressed(KeyEvent.VK_RIGHT);
                if (target != null && target.y < h.bodyCenterY() - 70 && target.x > h.x) c.keyPressed(KeyEvent.VK_UP);
            }
            // Jump over boxes, pits and anything dangerous close by.
            for (Level.Platform p : level.platforms)
                if (p.kind().box && h.y > p.y() + 1 && p.left() - h.x > 0 && p.left() - h.x < 50) jump = true;
            for (Level.Span pit : level.pits()) if (h.x > pit.left() - 90 && h.x < pit.left() - 5) jump = true;
            for (Entity e : s.entities()) {
                if (!e.harmful || e.dead) continue;
                double dx = e.x - h.x, dy = e.y - h.bodyCenterY();
                if (Math.abs(dx) < 110 && Math.abs(dy) < 70) jump = true;
            }
            if (jump && h.grounded()) {
                if (locked) c.keyReleased(KeyEvent.VK_C);
                c.keyReleased(KeyEvent.VK_SPACE); c.keyPressed(KeyEvent.VK_SPACE);
            } else if (!h.grounded() && !h.doubleJumpUsed() && h.verticalSpeed() > -60) {
                boolean overPit = false;
                for (Level.Span pit : level.pits()) if (h.x > pit.left() - 20 && h.x < pit.right()) overPit = true;
                if (overPit || jump) { c.keyReleased(KeyEvent.VK_SPACE); c.keyPressed(KeyEvent.VK_SPACE); }
            }
            if (h.cards() >= 1 && target != null && Math.abs(target.x - h.x) < 400) {
                c.keyReleased(KeyEvent.VK_X); c.keyPressed(KeyEvent.VK_X);
            } else c.keyReleased(KeyEvent.VK_X);

            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.health() < lastHealth) hits++;
            lastHealth = h.health();
            if (wasLocked && !s.cameraLocked() && matrixEnd < 0) matrixEnd = ticks / 60.0;
            wasLocked = s.cameraLocked();
            if (ticks % 600 == 0) System.out.printf("  t=%3.0fs x=%5.0f hp=%d deaths=%d cards=%.1f%n", ticks / 60.0, h.x, h.health(), s.deaths(), h.cards());
        }
        System.out.printf("reached arena=%s in %.1f s, hits taken=%d, deaths=%d, matrix %s%n",
            h.x >= level.arenaLeft, ticks / 60.0, hits, s.deaths(),
            matrixEnd > 0 ? String.format("killed in %.1f s", matrixEnd - matrixStart) : "not killed");
    }

    static Entity nearestEnemy(LevelScreen s, double range) {
        Entity best = null;
        double bd = range;
        Hero h = s.hero();
        for (Entity e : s.entities()) {
            if (!e.shootable || e.dead) continue;
            if (e.x < s.cameraX() || e.x > s.cameraX() + Screen.WIDTH) continue;
            double d = Math.hypot(e.x - h.x, e.y - h.bodyCenterY());
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    static void aim(Controls c, Hero h, Entity t, boolean eightWay) {
        double dx = t.x - h.x, dy = t.y - h.muzzleY();
        double ang = Math.atan2(dy, dx);
        int oct = (int) Math.round(ang / (Math.PI / 4));
        int hx = (int) Math.round(Math.cos(oct * Math.PI / 4)), vy = (int) Math.round(Math.sin(oct * Math.PI / 4));
        if (hx > 0) c.keyPressed(KeyEvent.VK_RIGHT);
        if (hx < 0) c.keyPressed(KeyEvent.VK_LEFT);
        if (vy < 0) c.keyPressed(KeyEvent.VK_UP);
        if (vy > 0) c.keyPressed(KeyEvent.VK_DOWN);
    }

    static int count(LevelScreen s) {
        int n = 0;
        for (Entity e : s.entities()) if (e.shootable) n++;
        return n;
    }
}
