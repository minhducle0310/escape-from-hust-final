import java.awt.event.KeyEvent;

// Plays the tutorial through the real controls.
public class TutorialBot {
    static boolean done;

    public static void main(String[] a) {
        GameAssets assets = new GameAssets();
        LevelScreen s = new LevelScreen(assets, TutorialLevel.build(), () -> 60.0);
        Controls c = new Controls();
        s.setHooks(new LevelHooks() {
            @Override public void finished(Result result) { done = true; }
        }, java.util.List.of(), c);
        Hero h = s.hero();
        int ticks = 0, hurts = 0, parries = 0, specials = 0;
        double lastX = h.x, stuck = 0;
        boolean wasInvulnerable = false;
        String phase = "";
        while (!done && ticks < 60 * 180) {
            release(c);
            String p;
            if (h.x < 1700) p = "run+jump";
            else if (h.x < 2100) p = "duck";
            else if (h.x < 2600) p = "dash gap";
            else if (h.x < 3950 && alive(s, TutorialProps.TargetBoard.class)) p = "shoot";
            else if (h.x < 4970) p = "parry";
            else if (alive(s, TutorialProps.HardExam.class)) p = "special";
            else if (alive(s, TutorialProps.WallClock.class)) p = "lock aim";
            else p = "exit";
            if (!p.equals(phase)) {
                System.out.printf("t=%5.1fs x=%5.0f  -> %s (cards %.1f)%n", ticks / 60.0, h.x, p, h.cards());
                phase = p;
            }
            switch (p) {
                case "run+jump", "exit" -> {
                    hold(c, KeyEvent.VK_RIGHT);
                    if (h.grounded() && (stuck > 0.1 || blockedAhead(s))) jump(c, h); else hold(c, KeyEvent.VK_SPACE);
                }
                case "duck" -> {
                    boolean plane = false;
                    for (Entity e : s.entities())
                        if (e instanceof TutorialProps.PaperPlane && e.x > h.x - 10 && e.x - h.x < 170) plane = true;
                    if (plane) hold(c, KeyEvent.VK_DOWN); else hold(c, KeyEvent.VK_RIGHT);
                }
                case "dash gap" -> {
                    hold(c, KeyEvent.VK_RIGHT);
                    if (h.grounded() && h.x > 2150 && h.x < 2200) jump(c, h);
                    else if (!h.grounded() && !h.doubleJumpUsed() && h.verticalSpeed() > -100) retap(c, KeyEvent.VK_SPACE);
                    else if (!h.grounded() && h.doubleJumpUsed() && h.verticalSpeed() > -100 && h.x < 2450)
                        tap(c, KeyEvent.VK_SHIFT);
                    else hold(c, KeyEvent.VK_SPACE);
                }
                case "shoot" -> { if (h.x < 3700) hold(c, KeyEvent.VK_RIGHT); hold(c, KeyEvent.VK_Z); }
                case "parry" -> {
                    // Steer: stop drifting while directly above the next pink orb so we fall onto it.
                    Entity next = null;
                    for (Entity e : s.entities())
                        if (e.parryable && e.x > h.x - 20 && (next == null || e.x < next.x)) next = e;
                    boolean above = next != null && !h.grounded() && Math.abs(next.x - h.x) < 24 && h.y < next.y;
                    if (!above) hold(c, KeyEvent.VK_RIGHT);
                    if (h.grounded() && h.x > 4300) jump(c, h);
                    else if (h.grounded() && stuck > 0.1) jump(c, h);
                    if (!h.grounded()) {
                        hold(c, KeyEvent.VK_SPACE);
                        for (Entity e : s.entities())
                            if (e.parryable && h.verticalSpeed() > -200
                                    && e.overlaps(h.x, h.bodyCenterY(), Hero.HALF_WIDTH + 8, h.height() / 2 + 8))
                                retap(c, KeyEvent.VK_SPACE);
                    }
                }
                case "special" -> {
                    hold(c, KeyEvent.VK_RIGHT);
                    if (stuck > 0.2 && h.cards() >= 1) { tap(c, KeyEvent.VK_X); specials++; }
                    else if (stuck > 0.2) hold(c, KeyEvent.VK_Z);
                }
                case "lock aim" -> {
                    if (h.x < 5890) hold(c, KeyEvent.VK_RIGHT);
                    else { hold(c, KeyEvent.VK_C); hold(c, KeyEvent.VK_UP); hold(c, KeyEvent.VK_RIGHT); hold(c, KeyEvent.VK_Z); }
                }
            }
            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.parriedThisTick()) parries++;
            if (h.invulnerable() && !wasInvulnerable && !h.parriedThisTick() && !h.usingSpecial()) hurts++;
            wasInvulnerable = h.invulnerable();
            stuck = Math.abs(h.x - lastX) < 0.5 && h.grounded() ? stuck + 1 / 60.0 : 0;
            lastX = h.x;
        }
        System.out.printf("finished=%s in %.1f s, parries=%d, specials=%d, hits taken=%d, final x=%.0f%n",
            done, ticks / 60.0, parries, specials, hurts, h.x);
    }

    static final java.util.Set<Integer> held = new java.util.HashSet<>();

    static void release(Controls c) {
        for (int k : new int[]{KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_DOWN, KeyEvent.VK_UP, KeyEvent.VK_Z, KeyEvent.VK_C}) {
            c.keyReleased(k);
        }
    }

    static void hold(Controls c, int k) { c.keyPressed(k); }

    static void tap(Controls c, int k) { c.keyReleased(k); c.keyPressed(k); c.keyReleased(k); c.keyPressed(k); }

    static void retap(Controls c, int k) { c.keyReleased(k); c.keyPressed(k); }

    static void jump(Controls c, Hero h) { c.keyReleased(KeyEvent.VK_SPACE); c.keyPressed(KeyEvent.VK_SPACE); }

    static boolean blockedAhead(LevelScreen s) {
        Hero h = s.hero();
        for (Level.Platform p : s.level().platforms)
            if (p.kind().box && h.y > p.y() + 1 && p.left() - h.x > 0 && p.left() - h.x < 60) return true;
        return false;
    }

    static boolean alive(LevelScreen s, Class<?> type) {
        for (Entity e : s.entities()) if (type.isInstance(e) && !e.dead) return true;
        return false;
    }
}
