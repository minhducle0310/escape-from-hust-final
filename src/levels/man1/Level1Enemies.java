import java.util.List;

// Enemy placement for Màn 1
final class Level1Enemies {
    private Level1Enemies() {}

    static void add(List<Entity> list, double start) {
        double g = Level.GROUND_Y, t2 = Level.LOW_Y, t3 = Level.HIGH_Y;
        put(list, start, new Enemies.XHopper(950, t2, false));                 // on the guard booth roof
        put(list, start, new Enemies.ZeroRoller(1450, g));
        wave(list, start, 980, 2, 1.2, 300);
        put(list, start, new Enemies.DivideTurret(1760, t3));                 // on the flame-tree branch

        put(list, start, new Enemies.Fraction(2900, t2));
        put(list, start, new Enemies.ZeroRoller(3100, g));
        put(list, start, new Enemies.DivideTurret(3330, t3));                 // end of the upper balcony
        put(list, start, new Enemies.XHopper(3600, g, true));                 // pink: parry it

        wave(list, start, 4500, 2, 1.3, 250);                                 // over the pink stairway
        put(list, start, new Enemies.Fraction(5250, g));
        put(list, start, new Enemies.DivideTurret(5800, t3));                 // on the tower ledge
        put(list, start, new MatrixBoss(6400));                               // mini-boss in the clearing

        put(list, start, new Enemies.Fraction(8250, t3));
        put(list, start, new Enemies.ZeroRoller(8500, g));
        put(list, start, new Enemies.XHopper(8800, t2, true));
        put(list, start, new Enemies.DivideTurret(9050, t3));
        wave(list, start, 9450, 2, 1.2, 330);
        put(list, start, new Enemies.DivideTurret(10030, t2));                // guarding the hidden point
        put(list, start, new Enemies.Fraction(10560, g));

        if (start < Level1.ARENA_RIGHT - 200) list.add(new BossTV(Level1.ARENA_LEFT, Level1.ARENA_RIGHT));
    }

    private static void put(List<Entity> list, double start, Entity e) {
        if (e.x > start + 200) list.add(e);
    }

    private static void wave(List<Entity> list, double start, double trigger, int count, double interval, double y) {
        if (trigger < start + 100) return;
        list.add(new Enemies.Wave(trigger, count, interval,
            w -> new Enemies.PlusShuriken(w.cameraX() + Screen.WIDTH + 30, y, -1)));
    }
}
