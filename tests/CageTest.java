import java.awt.event.KeyEvent;

// The bracket cage alone in the arena: screenshots of each step, and a scripted escape
// (walk to the middle, jump, tap Z to parry the two orbs, then steer out over a wall).
public class CageTest {
    public static void main(String[] a) throws Exception {
        TutorialShots.out = a[0];
        boolean escape = a.length < 2 || !a[1].equals("stay");
        Level level = Level1.build();
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        s.teleport(11150);
        for (Entity e : s.entities()) e.dead = true;          // no TV, just the cage
        Controls c = new Controls();
        Hero h = s.hero();
        TutorialShots.run(s, c, 5);
        BossTV.BracketWall left = new BossTV.BracketWall(h.x, -1), right = new BossTV.BracketWall(h.x, 1);
        s.addEntity(left);
        s.addEntity(right);
        int ticks = 0, hits = 0, parries = 0, hp0 = h.health();
        boolean zDown = false;
        boolean shotRing = false, shotClose = false, shotEscape = false, out = false;
        while (ticks < 60 * 12 && !(left.dead && right.dead)) {
            for (int k : new int[]{KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_SHIFT}) c.keyReleased(k);
            if (!zDown) c.keyReleased(KeyEvent.VK_SPACE);
            for (Entity e : s.entities()) if (e instanceof BossTV || e instanceof Enemies.Enemy || e instanceof Enemies.Wave) e.dead = true;
            double center = (left.x + right.x) / 2, top = left.top();
            boolean above = h.y < top - 4;
            if (escape && left.y > 0) {
                int move = 0;
                if (above || out) move = -1;
                else if (h.grounded() && Math.abs(h.x - center) > 12) move = h.x < center ? 1 : -1;
                if (move > 0) c.keyPressed(KeyEvent.VK_RIGHT);
                if (move < 0) c.keyPressed(KeyEvent.VK_LEFT);
                if (above && !out && ticks % 4 == 0) c.keyPressed(KeyEvent.VK_SHIFT);    // air dash out
                // Hold Z while rising (full jump / bounce), tap it again once falling (parry try).
                boolean z = h.grounded() ? Math.abs(h.x - center) <= 12 && left.closing()
                    : h.verticalSpeed() < -100 ? zDown : (ticks % 4 < 2);
                if (above || out) z = false;
                if (z) c.keyPressed(KeyEvent.VK_SPACE);
                zDown = z;
            }
            int hp = h.health();
            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.parriedThisTick()) { parries++; System.out.printf("  parry t=%.2f x=%.0f y=%.0f%n", ticks / 60.0, h.x, h.y); }
            if (escape && !h.grounded() && ticks % 5 == 0) System.out.printf("    t=%.2f x=%.0f y=%.0f top=%.0f vy=%.0f%n", ticks / 60.0, h.x, h.y, top, h.verticalSpeed());
            if (h.health() < hp) hits++;
            if (h.x < left.x - 30) out = true;
            if (!shotRing && ticks == 50) { TutorialShots.shot(s, "cage-1-ring"); shotRing = true; }
            if (!shotClose && left.closing() && ticks > 140) { TutorialShots.shot(s, "cage-2-closing"); shotClose = true; }
            if (!shotEscape && above) { TutorialShots.shot(s, "cage-3-escape"); shotEscape = true; }
        }
        System.out.printf("%s: %.1f s, parries=%d, hits=%d, hp %d->%d, escaped=%s, hero x=%.0f walls met at %.0f%n",
            escape ? "escape" : "stay", ticks / 60.0, parries, hits, hp0, h.health(), out, h.x, left.x);
    }
}
