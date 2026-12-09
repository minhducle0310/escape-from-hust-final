import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;

// A hero projectile: the weapons' normal shots and their special moves
final class Shot {
    enum Kind { PLUS, TIMES, INTEGRAL, PI, BIG_PLUS, BOMB, ZONE, ORBIT }

    static final double DAMAGE_PER_CARD = 60;

    final Kind kind;
    final Weapon weapon;
    final boolean special;
    final boolean powered;
    double x, y, vx, vy;
    double life;
    double damage;
    double radius;
    double rehit;
    boolean dead;
    private double age;
    private Entity homing;
    private double dirX, dirY;
    private double angle;
    private final Map<Entity, Double> lastHit = new HashMap<>();

    private Shot(Kind kind, Weapon weapon, boolean special, boolean powered, double x, double y) {
        this.kind = kind;
        this.weapon = weapon;
        this.special = special;
        this.powered = powered;
        this.x = x;
        this.y = y;
    }

    static Shot[] fire(Weapon weapon, double x, double y, double dx, double dy, double damageScale) {
        switch (weapon) {
            case PLUS -> {
                Shot s = straight(Kind.PLUS, weapon, x, y, dx, dy, 1150, 4.0 * damageScale, 0.9, 9);
                return new Shot[]{s};
            }
            case TIMES -> {
                Shot[] spread = new Shot[3];
                for (int i = -1; i <= 1; i++) {
                    double a = Math.atan2(dy, dx) + i * Math.toRadians(14);
                    spread[i + 1] = straight(Kind.TIMES, weapon, x, y, Math.cos(a), Math.sin(a), 920,
                        1.3 * 4.0 / 3 * damageScale, 0.32, 8);   // all three = 1.3 plus bullets
                }
                return spread;
            }
            case INTEGRAL -> {
                Shot s = straight(Kind.INTEGRAL, weapon, x, y, dx, dy, 640, 2.1 * damageScale, 1.6, 8);
                return new Shot[]{s};
            }
            case PI -> {
                Shot s = straight(Kind.PI, weapon, x, y, dx, dy, 780, 4.4 * damageScale, 1.25, 12);
                s.dirX = dx;
                s.dirY = dy;
                s.rehit = 0.22;
                return new Shot[]{s};
            }
        }
        return new Shot[0];
    }

    private static Shot straight(Kind kind, Weapon weapon, double x, double y, double dx, double dy,
                                 double speed, double damage, double life, double radius) {
        Shot s = new Shot(kind, weapon, false, false, x, y);
        s.vx = dx * speed;
        s.vy = dy * speed;
        s.damage = damage;
        s.life = life;
        s.radius = radius;
        return s;
    }

    static Shot[] special(Weapon weapon, boolean powered, double x, double y, double dx, double dy) {
        switch (weapon) {
            case PLUS -> {
                Shot s = new Shot(Kind.BIG_PLUS, weapon, true, powered, x, y);
                double speed = powered ? 700 : 860;
                s.vx = dx * speed;
                s.vy = dy * speed;
                s.radius = powered ? 58 : 26;
                s.damage = powered ? 11 : 9;          // small: 1.5x the old 6
                s.rehit = 0.12;
                s.life = powered ? 2.0 : 1.4;
                return new Shot[]{s};
            }
            case TIMES -> {
                int count = powered ? 8 : 3;
                Shot[] bombs = new Shot[count];
                double facing = dx >= 0 ? 1 : -1;
                for (int i = 0; i < count; i++) {
                    Shot s = new Shot(Kind.BOMB, weapon, true, powered, x, y);
                    double spread = count == 1 ? 0 : i / (double) (count - 1);
                    s.vx = facing * (300 + spread * 380);
                    s.vy = -520 - (i % 2) * 140 + dy * 300;
                    s.radius = 12;
                    // Dealt once, by the blast (a direct hit no longer counts twice).
                    // 3 small bombs = 1.5x a small big-plus; 8 powered bombs = 1.3x a powered big-plus.
                    s.damage = powered ? 9 : 13.5;
                    s.life = 2.5;
                    bombs[i] = s;
                }
                return bombs;
            }
            case INTEGRAL -> {
                int count = powered ? 3 : 1;
                Shot[] zones = new Shot[count];
                for (int i = 0; i < count; i++) {
                    Shot s = new Shot(Kind.ZONE, weapon, true, powered, x, y);
                    s.vx = dx * 420;
                    s.vy = dy * 420 - i * 60;
                    s.radius = powered ? 62 : 42;
                    s.damage = powered ? 11 : 7.5;  // per second while attached
                    s.life = powered ? 4.0 : 2.6;
                    s.angle = i * 2.1;
                    zones[i] = s;
                }
                return zones;
            }
            case PI -> {
                int count = powered ? 3 : 1;
                Shot[] orbit = new Shot[count];
                for (int i = 0; i < count; i++) {
                    Shot s = new Shot(Kind.ORBIT, weapon, true, powered, x, y);
                    s.radius = powered ? 30 : 24;
                    s.damage = powered ? 16 : 10;   // per second while touching
                    s.life = powered ? 5.0 : 2.6;
                    s.angle = i * Math.PI * 2 / count;
                    orbit[i] = s;
                }
                return orbit;
            }
        }
        return new Shot[0];
    }

    void update(double dt, World world) {
        age += dt;
        if (age >= life) {
            if (kind == Kind.BOMB) explode(world);
            dead = true;
            return;
        }
        switch (kind) {
            case PLUS, TIMES, BIG_PLUS -> move(dt);
            case INTEGRAL -> {
                if (homing == null || homing.dead) homing = nearestTarget(world, 900, true);
                if (homing != null) {
                    double want = Math.atan2(homing.y - y, homing.x - x), have = Math.atan2(vy, vx);
                    double turn = Math.atan2(Math.sin(want - have), Math.cos(want - have));
                    have += Math.max(-7 * dt, Math.min(7 * dt, turn));
                    double speed = Math.hypot(vx, vy);
                    vx = Math.cos(have) * speed;
                    vy = Math.sin(have) * speed;
                }
                move(dt);
            }
            case PI -> {
                // Flies out, slows, and swings back past the hero like a boomerang.
                vx -= dirX * 1500 * dt;
                vy -= dirY * 1500 * dt;
                double side = Math.sin(age * 5) * 120 * dt;
                x += -dirY * side;
                y += dirX * side;
                move(dt);
            }
            case BOMB -> {
                vy += 1400 * dt;
                move(dt);
                if (y >= Level.GROUND_Y - 6) explode(world);
            }
            case ZONE -> {
                if (homing == null || homing.dead) homing = nearestTarget(world, 1100, false);
                if (homing != null) {
                    angle += dt * 3;
                    double tx = homing.x + Math.cos(angle) * 10, ty = homing.y + Math.sin(angle) * 10;
                    x += (tx - x) * Math.min(1, dt * 8);
                    y += (ty - y) * Math.min(1, dt * 8);
                } else {
                    move(dt);
                    vx *= Math.max(0, 1 - dt * 1.5);
                    vy *= Math.max(0, 1 - dt * 1.5);
                }
            }
            case ORBIT -> {
                Hero h = world.hero();
                angle += dt * (powered ? 4.2 : 5.5);
                double r = powered ? 112 : 72;
                x = h.x + Math.cos(angle) * r;
                y = h.y - Hero.HEIGHT / 2 + Math.sin(angle) * r;
                // Shield: erase enemy bullets it touches.
                for (Entity e : world.entities()) {
                    if (e.erasable && !e.dead && e.overlapsCircle(x, y, radius + 6)) {
                        e.dead = true;
                        world.effect(Effect.Kind.SPARK_OFF, e.x, e.y);
                    }
                }
            }
        }
        if (y > Screen.HEIGHT + 80 || y < -200) dead = true;
    }

    private void move(double dt) {
        x += vx * dt;
        y += vy * dt;
    }

    private Entity nearestTarget(World world, double range, boolean aheadOnly) {
        Entity best = null;
        double bestDist = range;
        for (Entity e : world.entities()) {
            if (!e.shootable || e.dead) continue;
            if (aheadOnly && (e.x - x) * vx < 0 && Math.abs(e.x - x) > 60) continue;
            double d = Math.hypot(e.x - x, e.y - y);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    boolean canHit(Entity e, double clock) {
        if (kind == Kind.BOMB) return true;
        if (rehit <= 0 && kind != Kind.ZONE && kind != Kind.ORBIT) return true;
        double gap = (kind == Kind.ZONE || kind == Kind.ORBIT) ? 0.1 : rehit;
        Double last = lastHit.get(e);
        return last == null || clock - last >= gap;
    }

    void markHit(Entity e, double clock) {
        lastHit.put(e, clock);
    }

    double contactDamage() {
        if (kind == Kind.BOMB) return 0;        // its damage comes from the explosion
        return (kind == Kind.ZONE || kind == Kind.ORBIT) ? damage * 0.1 : damage;
    }

    boolean pierces() {
        return kind == Kind.PI || kind == Kind.BIG_PLUS || kind == Kind.ZONE || kind == Kind.ORBIT;
    }

    void onHit(World world, Entity target) {
        if (kind == Kind.BOMB) {
            explode(world);
        } else if (!pierces()) {
            dead = true;
        }
    }

    private void explode(World world) {
        if (dead) return;
        dead = true;
        double r = powered ? 92 : 70;
        world.effect(powered ? Effect.Kind.BIG_BOOM : Effect.Kind.BOOM, x, y);
        for (Entity e : world.entities()) {
            if (e.shootable && !e.dead && e.overlapsCircle(x, y, r)) e.damage(damage, world);
        }
    }

    void render(Graphics2D g, double cameraX) {
        double sx = x - cameraX;
        switch (kind) {
            case PLUS, TIMES, INTEGRAL -> {
                double px = kind == Kind.TIMES ? 2 : 3;
                glow(g, sx, y, radius + 4);
                Glyphs.draw(g, weapon.glyph, sx, y, px, weapon.core, weapon.glow);
            }
            case PI -> {
                glow(g, sx, y, radius + 4);
                // Spinning, in steps small enough that its tips move at most a unit.
                int steps = Art.turnSteps(16), frame = Art.turnStep(age * 14, steps);
                Art.drawTurned(g, String.format("shot/pi-%06x", weapon.core & 0xFFFFFF), steps, frame, sx, y);
            }
            case BIG_PLUS -> {
                glow(g, sx, y, radius * 1.3);
                Glyphs.draw(g, Glyphs.PLUS, sx, y, radius / 2.2, weapon.core, weapon.glow);
            }
            case BOMB -> {
                Art.draw(g, "shot/bomb", (int) sx - 12, (int) y - 12);
                Glyphs.draw(g, Glyphs.TIMES, sx, y, 2, weapon.core, -1);
                Art.drawScaled(g, "campus-fx/spark", sx + 8, y - 13, (int) (age * 10) % 2 == 0 ? 0.8 : 0.5, 1);
            }
            case ZONE -> {
                double pulse = 1 + Math.sin(age * 10) * 0.08;
                int r = (int) (radius * pulse);
                Art.draw(g, "shot/zone-ring-" + r, (int) sx - r, (int) y - r);
                Glyphs.draw(g, Glyphs.INTEGRAL, sx, y, radius / 6, weapon.core, weapon.glow);
            }
            case ORBIT -> {
                glow(g, sx, y, radius);
                int steps = Art.turnSteps(radius + 4), frame = Art.turnStep(angle + Math.PI / 2, steps);
                Art.drawTurned(g, String.format("shot/orbit-%06x-%d", weapon.core & 0xFFFFFF, (int) radius), steps, frame, sx, y);
            }
        }
    }

    private void glow(Graphics2D g, double sx, double sy, double r) {
        int d = (int) (r * 2), glowColor = weapon.glow;
        Art.draw(g, String.format("shot/glow-%06x-%d", glowColor & 0xFFFFFF, d), (int) (sx - r), (int) (sy - r));
    }
}
