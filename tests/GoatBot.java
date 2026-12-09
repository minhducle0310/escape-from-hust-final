import java.awt.event.KeyEvent;

// Plays thầy GOAT's fight: stands on the floor shooting up at him, jumps over rolling
// hearts and out of the elevator. "practice" = hits cost nothing
public class GoatBot {
    public static void main(String[] a) {
        boolean practice = a.length > 0 && a[0].equals("practice");
        String weapon = a.length > 1 ? a[1] : "PLUS";
        Level level = GoatRoom.build();
        level.practice = practice;
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        final boolean[] done = {false};
        s.setHooks(new LevelHooks() {
            @Override public void finished(Result r) { done[0] = true; }
        }, java.util.List.of(), new Controls());
        Hero h = s.hero();
        h.setLoadout(new Loadout(Weapon.valueOf(weapon), Weapon.TIMES, Passive.NONE));
        Controls c = new Controls();
        int ticks = 0, hits = 0, lastHp = h.health(), p2 = -1;
        boolean zHeld = false;
        GoatBoss boss = null;
        while (ticks < 60 * 240 && !done[0] && !s.expelledNow()) {
            for (Entity e : s.entities()) if (e instanceof GoatBoss b) boss = b;
            if (boss != null && boss.phase() == 2 && p2 < 0) p2 = ticks;
            for (int k : new int[]{KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_C, KeyEvent.VK_X}) c.keyReleased(k);
            c.keyPressed(KeyEvent.VK_Z);
            boolean jump = false;
            int move = 0;
            double home = 280;
            for (Entity e : s.entities()) {
                if (e.dead) continue;
                double dx = e.x - h.x;
                if (e instanceof GoatBoss.RollingHeart && e.harmful && Math.abs(dx) < 90 && Math.abs(e.y - h.bodyCenterY()) < 60) jump = true;
                if (e instanceof GoatBoss.Elevator el && Math.abs(dx) < 70) jump = true;
                if (e instanceof GoatBoss.GoatHand && Math.abs(dx) < 80) move = dx > 0 ? -1 : 1;
                if (e instanceof GoatBoss.LikeIcon li && li.harmful && Math.abs(dx) < 40 && e.y > 300) jump = true;
            }
            if (move == 0 && Math.abs(h.x - home) > 30) move = h.x < home ? 1 : -1;
            if (move > 0) c.keyPressed(KeyEvent.VK_RIGHT);
            if (move < 0) c.keyPressed(KeyEvent.VK_LEFT);
            // Aim up-right at him while standing still.
            if (move == 0) { c.keyPressed(KeyEvent.VK_C); c.keyPressed(KeyEvent.VK_UP); c.keyPressed(KeyEvent.VK_RIGHT); }
            if (jump && h.grounded() && !zHeld) { c.keyPressed(KeyEvent.VK_SPACE); zHeld = true; }
            else if (zHeld && (h.grounded() || h.verticalSpeed() > 0)) { c.keyReleased(KeyEvent.VK_SPACE); zHeld = false; }
            else if (!zHeld && !h.grounded() && ticks % 5 == 0) { c.keyPressed(KeyEvent.VK_SPACE); zHeld = true; }
            if (h.cards() >= 1 && move == 0) c.keyPressed(KeyEvent.VK_X);
            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.health() < lastHp) {
                hits++;
                String near = "";
                for (Entity e : s.entities()) if (e.harmful && Math.hypot(e.x - h.x, e.y - h.bodyCenterY()) < 120) near += e.getClass().getSimpleName() + " ";
                System.out.printf("  t=%.1f hit at x=%.0f y=%.0f by %s%n", ticks / 60.0, h.x, h.y, near);
            }
            lastHp = h.health();
        }
        System.out.printf("%s %s: %s after %.1f s, phase 2 at %.1f s, hits %d, boss hp %.0f%n", practice ? "practice" : "real",
            weapon, done[0] ? "WON (finishLevel called)" : s.expelledNow() ? "EXPELLED" : "timeout", ticks / 60.0, p2 / 60.0, hits,
            boss == null ? -1 : boss.health);
    }
}
