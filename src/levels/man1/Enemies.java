import java.awt.Graphics2D;
import java.util.function.Function;

// The maths monsters of the run-and-gun sections
final class Enemies {
    private Enemies() {}


    // Shared behaviour: wake up near the screen, fall with gravity, stand on ground and ledges
    abstract static class Enemy extends Entity {
        double vx;
        double vy;
        boolean grounded;
        boolean awake;
        Level.Platform standingOn;
        double age;

        Enemy(double x, double feetY, double halfWidth, double halfHeight, double health) {
            super(x, feetY - halfHeight, halfWidth, halfHeight);
            this.health = health;
            shootable = true;
            harmful = true;
        }

        double feet() {
            return y + halfHeight;
        }

        boolean checkAwake(World world) {
            if (!awake) {
                double cx = world.cameraX();
                awake = x < cx + Screen.WIDTH + 120 && x > cx - 200;
            }
            return awake;
        }

        void applyGravity(double dt, World world) {
            Level level = world.level();
            if (grounded) {
                boolean supported = standingOn != null
                    ? standingOn.under(x, halfWidth * 0.4) && level.platforms.contains(standingOn)
                    : level.groundUnder(x);
                if (supported) return;
                grounded = false;
                standingOn = null;
            }
            vy = Math.min(1100, vy + 2400 * dt);
            double prev = feet(), next = prev + vy * dt;
            if (vy >= 0) {
                Level.Platform p = level.landingPlatform(x, halfWidth * 0.4, prev, next, null);
                if (p != null) { land(p.y(), p); return; }
                if (level.groundUnder(x) && prev <= Level.GROUND_Y && next >= Level.GROUND_Y) { land(Level.GROUND_Y, null); return; }
            }
            y += vy * dt;
            if (y > Level.FALL_Y) dead = true;
        }

        void land(double surface, Level.Platform p) {
            y = surface - halfHeight;
            vy = 0;
            grounded = true;
            standingOn = p;
            landed();
        }

        void landed() {}

        boolean blocked(World world, int dir) {
            for (Level.Platform p : world.level().platforms) {
                if (!p.kind().box || feet() <= p.y() + 1) continue;
                double edge = dir > 0 ? p.left() : p.right();
                if (dir > 0 && x + halfWidth <= edge && x + halfWidth + 6 > edge) return true;
                if (dir < 0 && x - halfWidth >= edge && x - halfWidth - 6 < edge) return true;
            }
            return false;
        }

        boolean atLedge(int dir) {
            return standingOn != null && (dir > 0 ? x + 8 > standingOn.right() : x - 8 < standingOn.left());
        }

        int toward(World world) {
            return world.hero().x < x ? -1 : 1;
        }

        void drawFlash(Graphics2D g, double cameraX) {
            if (!flashing()) return;
            int w = (int) (halfWidth * 2), h = (int) (halfHeight * 2);
            Art.draw(g, "enemy/flash-" + w + "x" + h, (int) (x - halfWidth - cameraX), (int) (y - halfHeight));
        }

        void eyes(Graphics2D g, int cx, int cy, int look) {
            Art.draw(g, "enemy/eyes-" + look, cx, cy);
        }
    }

    // A rolling zero: rolls at the hero, drops off ledges, turns at walls
    static final class ZeroRoller extends Enemy {
        private int dir = -1;
        private double spin;

        ZeroRoller(double x, double feetY) {
            super(x, feetY, 22, 24, 7);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            if (age < 0.05) dir = toward(world);
            if (blocked(world, dir)) dir = -dir;
            x += dir * 190 * dt;
            spin += dir * dt * 190 / 22;
            applyGravity(dt, world);
            if (x < world.cameraX() - 300) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            Art.draw(g, "enemy/zero", cx, cy);
            // A notch that turns as it rolls.
            Art.draw(g, "enemy/zero-notch", cx + (int) (Math.cos(spin) * 17) - 3, cy + (int) (Math.sin(spin) * 20) - 3);
            eyes(g, cx, cy - 2, dir);
            drawFlash(g, cameraX);
        }
    }

    // A spinning plus sign flying in a sine wave
    static final class PlusShuriken extends Enemy {
        private final double baseY;
        private final int dir;

        PlusShuriken(double x, double y, int dir) {
            super(x, y + 16, 16, 16, 3);
            this.baseY = y;
            this.dir = dir;
            awake = true;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            age += dt;
            x += dir * 230 * dt;
            y = baseY + Math.sin(age * 3.2) * 46;
            if (x < world.cameraX() - 200 || x > world.cameraX() + Screen.WIDTH + 400) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            // Spinning: enough pictures per turn that its tips move at most a unit between them.
            int steps = Art.turnSteps(24), frame = Art.turnStep(age * 9, steps);
            boolean flash = flashing();
            Art.drawTurned(g, "enemy/plus-shuriken" + (flash ? "-flash" : ""), steps, frame, x - cameraX, y);
        }
    }

    // ½ walking along its tier; shot down, it splits into a 1 and a 2 that keep coming
    static final class Fraction extends Enemy {
        private int dir = -1;

        Fraction(double x, double feetY) {
            super(x, feetY, 20, 38, 10);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            if (age < 0.05) dir = toward(world);
            if (blocked(world, dir) || (grounded && atLedge(dir))) dir = -dir;
            else if (grounded && Math.abs(world.hero().x - x) > 40 && Math.abs(world.hero().y - feet()) < 30) dir = toward(world);
            x += dir * 80 * dt;
            applyGravity(dt, world);
        }

        @Override
        void destroyed(World world) {
            super.destroyed(world);
            world.addEntity(new Half(x - 14, feet(), "1", -1));
            world.addEntity(new Half(x + 14, feet(), "2", 1));
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), top = (int) Math.round(y - halfHeight);
            int step = (int) (age * 8) % 2;
            boolean flash = flashing();
            Art.draw(g, "enemy/fraction-" + step + (flash ? "-flash" : ""), cx, top);
        }
    }

    // Half of a fraction: a small numeral that hops at the hero
    static final class Half extends Enemy {
        private final String digit;
        private double hop = 0.3;

        Half(double x, double feetY, String digit, int dir) {
            super(x, feetY, 12, 16, 3);
            this.digit = digit;
            this.vx = dir * 120;
            this.vy = -420;
            awake = true;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            hop -= dt;
            if (grounded && hop <= 0) {
                vx = toward(world) * 160;
                vy = -460;
                grounded = false;
                standingOn = null;
                hop = 0.7;
            }
            if (!grounded) x += vx * dt;
            applyGravity(dt, world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX);
            int cy = (int) Math.round(y - 4);
            boolean flash = flashing();
            Art.draw(g, "enemy/half-" + digit + (flash ? "-flash" : ""), cx, cy);
        }
    }

    // An x that crouches and leaps at the hero
    static final class XHopper extends Enemy {
        private double timer = 0.8;

        XHopper(double x, double feetY, boolean pink) {
            super(x, feetY, 20, 22, 6);
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            age += dt;
            if (grounded) {
                timer -= dt;
                if (timer <= 0) {
                    double dx = world.hero().x - x;
                    vx = Math.signum(dx) * Math.min(300, Math.abs(dx) * 0.9 + 80);
                    vy = -760;
                    grounded = false;
                    standingOn = null;
                    timer = 1.1;
                }
            } else {
                x += vx * dt;
                if (blocked(world, (int) Math.signum(vx))) vx = -vx * 0.5;
            }
            applyGravity(dt, world);
        }

        @Override
        void parried(World world) {
            dead = true;
            world.effect(Effect.Kind.BOOM, x, y);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            int squash = grounded && timer < 0.25 ? 4 : 0;
            int body = parryable ? 0xFF5FA8 : 0x46A85A;
            int[][] strokes = {{-18, -18 + squash, 14, 20}, {14, -18 + squash, -18, 20}};
            boolean flash = flashing();
            Art.draw(g, "enemy/x-hopper-" + (parryable ? "pink-" : "") + squash + (flash ? "-flash" : ""), cx, cy);
            eyes(g, cx - 1, cy - 2 + squash, (int) Math.signum(vx));
        }
    }

    // A division sign on a stand
    static final class DivideTurret extends Enemy {
        private static final double WINDUP = 0.8;
        private static final double REST = 2.6;
        private static final double SPEED = 210;
        private double timer = 1.2;
        private double windup;
        private double dirX, dirY;
        private int secondShot = -1;
        private double secondTimer;
        private int volleys;
        private double recoil;

        DivideTurret(double x, double feetY) {
            super(x, feetY, 26, 30, 14);
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (!checkAwake(world)) return;
            recoil = Math.max(0, recoil - dt * 4);
            if (secondShot >= 0) {
                secondTimer -= dt;
                if (secondTimer <= 0) {
                    fire(world, secondShot == 1);
                    secondShot = -1;
                }
            }
            if (windup > 0) {
                windup -= dt;
                if (windup <= 0) {
                    volleys++;
                    fire(world, false);
                    secondShot = volleys % 3 == 0 ? 1 : 0;   // second dot is pink every third pair
                    secondTimer = 0.22;
                    timer = REST;
                }
                return;
            }
            timer -= dt;
            if (timer <= 0) {
                // Lock one of the 8 straight directions toward the hero.
                Hero h = world.hero();
                double a = Math.atan2(h.bodyCenterY() - y, h.x - x);
                double snapped = Math.round(a / (Math.PI / 4)) * (Math.PI / 4);
                dirX = Math.cos(snapped);
                dirY = Math.sin(snapped);
                windup = WINDUP;
            }
        }

        private void fire(World world, boolean pink) {
            world.addEntity(new EnemyShot(x + dirX * 20, y + dirY * 20, dirX * SPEED, dirY * SPEED, pink));
            recoil = 1;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            if (windup > 0) {
                // Telegraph: a dotted line along the coming shot, getting brighter.
                boolean blink = (int) (windup * 12) % 2 == 0;
                for (int d = 34; d < 420; d += 22) {
                    Art.draw(g, "enemy/aim-dot-" + (blink ? "bright" : "dim"), (int) (cx + dirX * d) - 3, (int) (cy + dirY * d) - 3);
                }
            }
            int bodyC = flashing() ? 0xFFFFFF : (windup > 0 && (int) (windup * 12) % 2 == 0 ? 0xFFE066 : 0x6F5BD6);
            int pulse = (int) (recoil * 3);
            Art.draw(g, String.format("enemy/divide-turret-%06x-%d", bodyC, pulse), cx, cy);
        }
    }

    // A dot fired by an enemy
    static final class EnemyShot extends Entity {
        private final double vx, vy;
        private double life = 5;

        EnemyShot(double x, double y, double vx, double vy, boolean pink) {
            super(x, y, 8, 8);
            this.vx = vx;
            this.vy = vy;
            harmful = true;
            erasable = true;
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            x += vx * dt;
            y += vy * dt;
            life -= dt;
            if (life <= 0 || y > Screen.HEIGHT + 40 || y < -40) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            Art.draw(g, "enemy/shot" + (parryable ? "-pink" : ""), cx, cy);
        }
    }

    // Releases a wave of enemies once the hero walks past triggerX
    static final class Wave extends Entity {
        private final double triggerX;
        private final int count;
        private final double interval;
        private final Function<World, Entity> make;
        private int released;
        private double timer;
        private boolean started;

        Wave(double triggerX, int count, double interval, Function<World, Entity> make) {
            super(triggerX, -1000, 0, 0);
            this.triggerX = triggerX;
            this.count = count;
            this.interval = interval;
            this.make = make;
        }

        @Override
        void update(double dt, World world) {
            if (!started && world.hero().x >= triggerX) started = true;
            if (!started) return;
            timer -= dt;
            if (timer <= 0 && released < count) {
                world.addEntity(make.apply(world));
                released++;
                timer = interval;
            }
            if (released >= count) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {}
    }
}
