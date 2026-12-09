import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Boss of Màn 1: an old wooden-cabinet CRT television standing on a computer case
final class BossTV extends Entity {
    static final double MAX_HEALTH = 1950;
    private static final double[] PHASE_FLOOR = {MAX_HEALTH * 0.70, MAX_HEALTH * 0.40, MAX_HEALTH * 0.15};
    private static final int INK = 0x14161C;
    private static final String[] KEY_DIGITS = {"7", "8", "9", "4", "5", "6", "1", "2", "3", "0"};

    private final double arenaLeft;
    private final double arenaRight;
    private final Random random = new Random(42);
    private boolean started;
    private int phase = 1;
    private double time;
    private double attackTimer;
    private int attackIndex;
    private double phaseShift;        // brief pause and invulnerability between phases
    private double mouthOpen;
    private double hidden;            // "404": invisible and untouchable
    private double dying = -1;
    private double formatCountdown;
    private final List<Entity> owned = new ArrayList<>();

    // Body layout (world units).
    private final double tvLeft, tvRight, tvTop, tvBottom;
    private final double screenL, screenR, screenT, screenB;

    BossTV(double arenaLeft, double arenaRight) {
        // Hurtbox covers the TV and the case below it, so straight shots from the ground land.
        super(arenaRight - 170, (118 + Level.GROUND_Y) / 2, 150, (Level.GROUND_Y - 118) / 2);
        boss = true; bossPart = true;
        this.arenaLeft = arenaLeft;
        this.arenaRight = arenaRight;
        tvLeft = x - 150;
        tvRight = x + 150;
        tvTop = 118;
        tvBottom = 342;
        screenL = tvLeft + 20;
        screenR = tvLeft + 210;
        screenT = tvTop + 22;
        screenB = tvBottom - 30;
        health = MAX_HEALTH;
        solid = true;
    }

    @Override
    void update(double dt, World world) {
        super.update(dt, world);
        if (!started) {
            double hx = world.hero().x;
            if (hx < arenaLeft + 60 || hx > arenaRight) return;
            started = true;
            world.lockCamera(arenaLeft);
            // Stragglers from the run (a ½ that followed you in, plus signs) leave the stage.
            for (Entity e : world.entities()) {
                if ((e instanceof Enemies.Enemy || e instanceof Enemies.Wave) && !e.dead) {
                    e.dead = true;
                    world.effect(Effect.Kind.HIT, e.x, e.y);
                }
            }
            world.banner("Sẵn sàng? VÀO THI!", 2.0);
            world.playMusic(Audio.Song.BOSS);
            attackTimer = 2.4;
        }
        time += dt;
        mouthOpen = Math.max(0, mouthOpen - dt * 3);
        hidden = Math.max(0, hidden - dt);
        shootable = hidden == 0 && dying < 0 && phaseShift <= 0;

        if (dying >= 0) {
            dying += dt;
            if (random.nextInt(4) == 0) {
                world.effect(Effect.Kind.BOOM, tvLeft + random.nextDouble() * 300, tvTop + random.nextDouble() * 330);
            }
            if (dying > 2.6 && !dead) {
                dead = true;
                for (Entity e : owned) e.dead = true;
                world.bossDefeated();
                world.positivePoint(x);
            }
            return;
        }

        int wanted = phaseFor(health);
        if (wanted != phase) {
            phase = wanted;
            phaseShift = 1.3;
            attackTimer = 1.6;
            attackIndex = 0;
            clearAttacks();
            if (phase == 4) {
                formatCountdown = 3.4;
                world.banner("FORMAT C:", 1.4);
            }
        }
        if (phase == 4) {
            // The CRT's remaining power gives a short flash between blackouts.
            double brightness = time % 1.7 < 0.12 ? 0 : 0.9;
            world.setDarkness(brightness, (screenL + screenR) / 2, (screenT + screenB) / 2);
            formatCountdown = Math.max(0, formatCountdown - dt);
        }
        if (phaseShift > 0) {
            phaseShift -= dt;
            return;
        }
        owned.removeIf(e -> e.dead);
        attackTimer -= dt;
        if (attackTimer <= 0) {
            attack(world);
        }
    }

    private static int phaseFor(double health) {
        if (health > PHASE_FLOOR[0]) return 1;
        if (health > PHASE_FLOOR[1]) return 2;
        if (health > PHASE_FLOOR[2]) return 3;
        return 4;
    }

    @Override
    void damage(double amount, World world) {
        if (!shootable) return;
        super.damage(amount, world);
        if (health <= 0) {
            dead = false;              // play the breakdown before vanishing
            startDying(world);
        }
    }

    @Override
    void destroyed(World world) {}

    @Override
    void removed(World world) {
        if (phase == 4) world.setDarkness(0, 0, 0);
    }

    private void startDying(World world) {
        if (dying >= 0) return;
        dying = 0;
        health = Math.max(0, health);
        clearAttacks();
        if (phase == 4) world.setDarkness(0, 0, 0);
        world.banner("QUA MÔN!", 2.6);
    }

    private void clearAttacks() {
        for (Entity e : owned) e.dead = true;
        owned.clear();
    }

    private void spawn(World world, Entity e) {
        owned.add(e);
        world.addEntity(e);
    }

    private void attack(World world) {
        int step = attackIndex++;
        switch (phase) {
            case 1 -> {
                switch (step % 3) {
                    case 0 -> { codeVolley(world, 3); attackTimer = 3.3; }
                    case 1 -> { bracketCage(world); attackTimer = CAGE_SECONDS + 0.9; }
                    default -> { bugs(world, 2); attackTimer = 2.6; }
                }
            }
            case 2 -> {
                switch (step % 3) {
                    case 0 -> { errorWindows(world); attackTimer = 3.2; }
                    case 1 -> { infiniteLoop(world); attackTimer = 1.8 + 3 * LoopBit.BEAT + 1.0; }
                    default -> { stackOverflow(world); attackTimer = 4.2; }
                }
            }
            case 3 -> {
                switch (step % 3) {
                    case 0 -> { lasers(world); attackTimer = 4.0; }
                    case 1 -> { spawn(world, new Cursor(arenaLeft + 60, 80)); attackTimer = 4.6; }
                    default -> { vanish404(world); attackTimer = 3.6; }
                }
            }
            default -> {
                switch (step % 4) {
                    case 1 -> {
                        spawn(world, new StaticWave(tvLeft - 10));
                        attackTimer = 2.2;
                    }
                    case 3 -> {
                        segfault(world);
                        attackTimer = 2.3;
                    }
                    default -> {
                        throwKeys(world);
                        attackTimer = 2.3;
                    }
                }
            }
        }
    }

    private void throwKeys(World world) {
        int pink = random.nextInt(3);
        for (int i = 0; i < 3; i++) {
            double sx = tvLeft + 40 + random.nextDouble() * 180;
            double sy = tvTop + 200 + random.nextDouble() * 120;
            double targetX = world.hero().x + (i - 1) * 95;
            double flight = 0.9 + i * 0.12;
            double vx = (targetX - sx) / flight;
            double vy = (world.hero().bodyCenterY() - sy) / flight - FlyingKey.GRAVITY * flight / 2;
            String key = i == pink ? "=" : KEY_DIGITS[random.nextInt(KEY_DIGITS.length)];
            spawn(world, new FlyingKey(sx, sy, vx, vy, key, i == pink, i * 0.15));
        }
    }

    private static final String[] CODE = {"for(;;)", "while(1)", "i++", "x/0", "goto 10", "NULL", "malloc()"};
    private static final double LOW_LANE = Level.GROUND_Y - 24;   // jump over
    private static final double MID_LANE = Level.GROUND_Y - 74;   // duck under

    private void codeVolley(World world, int count) {
        for (int i = 0; i < count; i++) {
            double lane = random.nextBoolean() ? LOW_LANE : MID_LANE;
            boolean pink = i == count - 1 && random.nextInt(2) == 0;
            spawn(world, new CodeLine(screenL - 10, lane, CODE[random.nextInt(CODE.length)], pink, i * 1.2));
        }
        mouthOpen = 1;
    }

    private static final double CAGE_SECONDS = BracketWall.WARN + BracketWall.FALL + BracketWall.HOLD
        + (BracketWall.GAP / 2 - 34) / BracketWall.CLOSE_SPEED + BracketWall.SNAP + BracketWall.RISE;

    private void bracketCage(World world) {
        for (Entity e : owned) {
            if (!e.dead && e.harmful) {
                e.dead = true;
                world.effect(Effect.Kind.HIT, e.x, e.y);
            }
        }
        // Always in the middle of the room, so the way out never runs into the TV.
        double center = (arenaLeft + 40 + tvLeft - 30) / 2;
        spawn(world, new BracketWall(center, -1, world.easy()));
        spawn(world, new BracketWall(center, 1, world.easy()));
    }

    private void bugs(World world, int count) {
        for (int i = 0; i < count; i++) spawn(world, new Bug(tvLeft - 20 - i * 40, i * 0.5));
        mouthOpen = 1;
    }

    // Three windows in three of four slots across the floor: the empty slot is always safe.
    private void errorWindows(World world) {
        double left = arenaLeft + 20, slot = (tvLeft - 20 - left) / 4;
        int empty = random.nextInt(4), n = 0;
        for (int s = 0; s < 4; s++) {
            if (s == empty) continue;
            double stop = n % 2 == 0 ? Level.LOW_Y : Level.LOW_Y - 70;
            spawn(world, new ErrorWindow(left + slot * (s + 0.5), stop, n * 0.45));
            n++;
        }
    }

    private void infiniteLoop(World world) {
        double cx = (screenL + screenR) / 2, cy = (screenT + screenB) / 2;
        // Fired two at a time, four beats; one of each pair is pink.
        for (int pair = 0; pair < 4; pair++) {
            int pink = random.nextInt(2);
            for (int k = 0; k < 2; k++) spawn(world, new LoopBit(cx, cy, pair * 2 + k, k == pink));
        }
    }

    // Two staggered waves of wide columns in six slots: stand between the first, then move over.
    private void stackOverflow(World world) {
        double left = arenaLeft + 20, slot = (tvLeft - 20 - left) / 6;
        int first = random.nextInt(2);
        for (int wave = 0; wave < 2; wave++)
            for (int s = (first + wave) % 2; s < 6; s += 2)
                spawn(world, new StackColumn(left + slot * (s + 0.5), slot / 2 - 4, wave * StackColumn.NEXT_WAVE));
    }

    // Four kinds of laser, heights in units above the floor (standing 84, ducking 46, a jump
    // lifts the feet about 115, a double jump about 190):
    //   0 foot laser: jump.  1 foot + waist lasers: double jump.  2 thick high laser: duck or
    //   double jump.  3 foot + ceiling lasers: one jump only, a double jump hits the top one.
    private int laserStep;

    private void lasers(World world) {
        for (int i = 0; i < 2; i++) {
            int kind = (laserStep++ + random.nextInt(2)) % 4;
            double delay = i * 1.9;
            switch (kind) {
                case 0 -> spawn(world, new ScanBeam(arenaLeft, tvLeft, 0, 24, delay));
                case 1 -> {
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 0, 24, delay));
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 70, 92, delay));
                }
                case 2 -> spawn(world, new ScanBeam(arenaLeft, tvLeft, 52, 125, delay));
                default -> {
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 0, 24, delay));
                    spawn(world, new ScanBeam(arenaLeft, tvLeft, 215, 240, delay));
                }
            }
        }
    }

    private void vanish404(World world) {
        hidden = 2.2;
        spawn(world, new PlugLunge(tvLeft, arenaLeft, LOW_LANE, 0.3));
        spawn(world, new PlugLunge(tvLeft, arenaLeft, Level.GROUND_Y - 150, 1.2));
    }

    private void segfault(World world) {
        int sectors = 4;
        double width = (tvLeft - arenaLeft) / sectors;
        int a = random.nextInt(sectors), b = (a + 1 + random.nextInt(sectors - 1)) % sectors;
        for (int s : new int[]{a, b}) spawn(world, new FloorCrack(arenaLeft + s * width, width));
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        if (dead) return;
        Composite old = g.getComposite();
        if (hidden > 0) g.setComposite(AlphaComposite.SrcOver.derive(0.25f));
        int ox = (int) Math.round(-cameraX);
        drawCables(g, ox);
        drawCase(g, ox);
        drawCabinet(g, ox);
        drawScreen(g, ox);
        drawAntennas(g, ox);
        g.setComposite(old);
        if (flashing() && hidden == 0) {
            Art.fill(g, 0x78FFFFFF, (int) (screenL + ox), (int) screenT, (int) (screenR - screenL), (int) (screenB - screenT));
        }
    }

    // One part of the set, its top-left at (x, y).
    private static void part(Graphics2D g, String name, int x, int y) {
        Art.draw(g, "boss/tv/" + name, x, y);
    }

    private void drawCase(Graphics2D g, int ox) {
        int l = (int) (x - 70 + ox), t = (int) tvBottom;
        boolean led = (int) (time * 2) % 2 == 0;
        part(g, "case" + (led ? "-led" : ""), l - 3, t);
    }

    private void drawCabinet(Graphics2D g, int ox) {
        int l = (int) (tvLeft + ox), t = (int) tvTop;
        int px = (int) (screenR + ox) + 22;
        part(g, "cabinet", l - 4, t - 4);
        // The knobs' marks turn.
        for (int i = 0; i < 2; i++) {
            int ky = t + 40 + i * 52;
            double a = time * (i == 0 ? 1.3 : -0.8) + phase;
            Art.fill(g, 0xFF000000 | INK, px + 17 + (int) (Math.cos(a) * 11), ky + 17 + (int) (Math.sin(a) * 11), 4, 4);
        }
    }

    private void drawScreen(Graphics2D g, int ox) {
        int l = (int) (screenL + ox), t = (int) screenT;
        if (hidden > 0) {
            part(g, "screen-404", l, t);
            return;
        }
        int shownPhase = dying >= 0 ? 0 : phase;
        switch (shownPhase) {
            case 1 -> {
                int offset = (int) (time * 40) % 6;
                boolean open = mouthOpen > 0.1;
                String cursor = (int) (time * 2) % 2 == 0 ? ">_" : "> ";
                part(g, "screen1-" + offset + (open ? "-open" : cursor.equals(">_") ? "-cursor" : ""), l, t);
            }
            case 2 -> {
                // Static: sixteen pictures on a loop.
                long seed = (long) (time * 20) % 16;
                part(g, "screen2-" + seed, l, t);
            }
            case 3 -> part(g, "screen3", l, t);
            case 4 -> {
                String text = formatCountdown > 0 ? "C:\\> " + (int) Math.ceil(formatCountdown / 1.13) : "FORMAT C:";
                part(g, "screen4-" + Art.slug(text), l, t);
            }
            default -> {
                // Breaking down: static and a fading line, sixteen pictures on a loop.
                long seed = (long) (time * 30) % 16;
                part(g, "screen-dying-" + seed, l, t);
            }
        }
    }

    private void drawAntennas(Graphics2D g, int ox) {
        int bx = (int) (x - 40 + ox), by = (int) tvTop - 4;
        int sway = (int) (Math.sin(time * 2) * 6);
        part(g, "antennas-" + sway, bx - 110, by - 120);
    }

    private void drawCables(Graphics2D g, int ox) {
        // The left cable sways on the clock (one swing every 222 ticks); the right one hangs still.
        int left = (int) (tvLeft - 90 - 14) - 20 + ox, top = (int) (tvTop + 60) - 10;
        Art.draw(g, Art.loop("boss/tv/cable-left", time), left, top);
        int rl = (int) (tvRight - 6) - 20 + ox, rt = (int) (tvTop + 140) - 10;
        part(g, "cable-right", rl, rt);
    }


    // =================================================================================
    // Attack entities
    // =================================================================================

    // A line of code flying across at foot height (jump) or chest height (duck)
    static final class CodeLine extends Entity {
        private static final double TYPING = 0.55;
        private final String text;
        private double delay;
        private double typed;

        CodeLine(double x, double y, String text, boolean pink, double delay) {
            super(x - text.length() * 7 - 10, y, text.length() * 7 + 10, 14);
            this.text = text;
            this.delay = delay;
            parryable = pink;
            erasable = true;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; harmful = false; return; }
            if (typed < TYPING) { typed += dt; harmful = false; return; }
            harmful = true;
            x -= 280 * dt;
            if (x < world.cameraX() - 200) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int l = (int) Math.round(x - halfWidth - cameraX), t = (int) Math.round(y - halfHeight);
            boolean typing = typed < TYPING;
            String shown = typing ? text.substring(0, Math.max(1, (int) (text.length() * typed / TYPING))) + "_" : text;
            int w = (int) (halfWidth * 2), h = (int) (halfHeight * 2);
            int c = parryable ? 0xFF5FA8 : (typing ? 0x0A1A12 : 0x0E2A1E);
            Art.draw(g, String.format("boss/tv/code-line-%dx%d-%06x", w, h, c), l, t);
            Fonts.outlined(g, shown, Fonts.f24, x - cameraX, y - 3, parryable ? 0xFFFFFF : 0x5CFF7A, INK);
        }
    }

    // One side of the bracket cage: "{" on the left, "}" on the right
    static final class BracketWall extends Entity {
        static final double WARN = 1.3, FALL = 0.3, HOLD = 0.6, CLOSE_SPEED = 62, SNAP = 0.45, RISE = 0.5;
        static final double GAP = 440;
        // Khó: top at GROUND_Y - 236, two orbs to parry out. Thường: a little lower (210), one orb.
        static final double HALF_HEIGHT = 118, EASY_HALF_HEIGHT = 105;
        private final double centerX, landX;
        private final int side;                      // -1 left "{", +1 right "}"
        private double t;
        private double snapTime = -1, riseTime = -1;
        private final List<Entity> orbs = new ArrayList<>();
        private final boolean easy;

        BracketWall(double centerX, int side) {
            this(centerX, side, false);
        }

        BracketWall(double centerX, int side, boolean easy) {
            super(centerX + side * GAP / 2, -260, 30, easy ? EASY_HALF_HEIGHT : HALF_HEIGHT);
            this.easy = easy;
            this.centerX = centerX;
            this.side = side;
            this.landX = x;
        }

        boolean closing() {
            return t >= WARN + FALL + HOLD && snapTime < 0 && riseTime < 0;
        }

        double top() {
            return y - halfHeight;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            double ground = Level.GROUND_Y - halfHeight;
            if (t < WARN) {
                y = -260;
                harmful = false;
            } else if (t < WARN + FALL) {
                double k = (t - WARN) / FALL;
                y = -260 + (ground + 260) * k * k;
                harmful = true;
                if (t - dt < WARN + FALL && t + dt >= WARN + FALL) world.effect(Effect.Kind.BOOM, x, Level.GROUND_Y - 10);
            } else if (riseTime >= 0) {
                riseTime += dt;
                harmful = false;
                y = ground - (ground + 260) * Math.min(1, riseTime / RISE);
                if (riseTime >= RISE) dead = true;
            } else if (snapTime >= 0) {
                snapTime += dt;
                y = ground;
                if (snapTime >= SNAP) riseTime = 0;
            } else {
                y = ground;
                harmful = true;
                if (t >= WARN + FALL + HOLD) {
                    if (side < 0 && orbs.isEmpty()) {
                        // The way out. Khó: one orb a jump up, one higher above it. Thường: one orb near the top of a jump.
                        if (easy) {
                            orbs.add(new ParryOrb(centerX, Level.GROUND_Y - 200));
                        } else {
                            orbs.add(new ParryOrb(centerX, Level.GROUND_Y - 160));
                            orbs.add(new ParryOrb(centerX, Level.GROUND_Y - 280));
                        }
                        for (Entity orb : orbs) {
                            world.addEntity(orb);
                            world.effect(Effect.Kind.PARRY, orb.x, orb.y);
                        }
                    }
                    double stop = centerX + side * (halfWidth + 4);
                    x += -side * CLOSE_SPEED * dt;
                    if ((side < 0 && x >= stop) || (side > 0 && x <= stop)) {
                        x = stop;
                        snapTime = 0;
                        if (side < 0) world.effect(Effect.Kind.BOOM, centerX, Level.GROUND_Y - halfHeight);
                    }
                }
            }
            if (riseTime >= 0 || dead) for (Entity orb : orbs) orb.dead = true;
        }

        @Override
        void removed(World world) {
            for (Entity orb : orbs) orb.dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX);
            if (t < WARN + FALL) {
                // Red warning ring on the ground: a faint outline of where it lands, and a
                // thick ring growing out to it, meeting the outline the moment the bracket hits.
                int lx = (int) Math.round(landX - cameraX);
                double k = Math.min(1, t / (WARN + FALL));
                int fullW = (int) halfWidth + 22, fullH = 16;
                int groundY = (int) Level.GROUND_Y - 2;
                Art.draw(g, "boss/tv/bracket-zone-" + fullW, lx, groundY);
                int w = (int) Math.round(6 + (fullW - 6) * k), h = (int) Math.round(3 + (fullH - 3) * k);
                boolean blink = t > WARN * 0.6 && (int) (t * 14) % 2 == 0;
                Art.draw(g, "boss/tv/bracket-ring-" + w + "x" + h + (blink ? "-blink" : ""), lx, groundY);
            }
            if (y > -230) {
                int c = closing() && (int) (clock * 6) % 2 == 0 ? 0xA8FFB8 : 0x5CFF7A;
                double sy = easy ? 6.4 * EASY_HALF_HEIGHT / 118 : 7.6;
                Art.draw(g, String.format("boss/tv/bracket-%s%s-%06x", side < 0 ? "left" : "right", easy ? "-easy" : "", c), cx, y + (easy ? 18 : 6));
            }
        }
    }

    // A little bug that crawls across the square
    static final class Bug extends Entity {
        private double delay;
        private double age;

        Bug(double x, double delay) {
            super(x, Level.GROUND_Y - 14, 22, 14);
            this.delay = delay;
            shootable = true;
            harmful = true;
            health = 5;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            if (delay > 0) { delay -= dt; return; }
            age += dt;
            x -= 140 * dt;
            if (x < world.cameraX() - 80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            int step = (int) (age * 12) % 2;
            boolean flash = flashing();
            Art.draw(g, "boss/tv/bug-" + step + (flash ? "-flash" : ""), cx, cy);
        }
    }

    // An error window: drops from the sky, then hangs as a temporary platform
    static final class ErrorWindow extends Entity {
        private final double stopY;
        private double delay;
        private double life = 4.2;
        private boolean landed;
        private Level.Platform platform;
        private CloseButton button;

        ErrorWindow(double x, double stopY, double delay) {
            super(x, -80, 80, 40);
            this.stopY = stopY;
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            if (!landed) {
                harmful = true;
                y += 900 * dt;
                if (y - halfHeight >= stopY) {
                    y = stopY + halfHeight;
                    landed = true;
                    harmful = false;
                    platform = new Level.Platform(x - halfWidth, x + halfWidth, stopY, Level.PlatformKind.TEMPORARY);
                    world.level().platforms.add(platform);
                    button = new CloseButton(this);
                    world.addEntity(button);
                }
                return;
            }
            life -= dt;
            if (life <= 0) dead = true;
            if (dead) cleanup(world);
        }

        void cleanup(World world) {
            if (platform != null) world.level().platforms.remove(platform);
            if (button != null) button.dead = true;
        }

        @Override
        void removed(World world) {
            cleanup(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) {
                int cx = (int) Math.round(x - cameraX);
                Art.draw(g, "boss/tv/error-warning", cx - 4, 6);
                return;
            }
            boolean fading = landed && life < 0.8 && (int) (life * 10) % 2 == 0;
            if (fading) return;
            int l = (int) Math.round(x - halfWidth - cameraX), t = (int) Math.round(y - halfHeight);
            int w = (int) (halfWidth * 2), h = (int) (halfHeight * 2);
            Art.draw(g, "boss/tv/error-window", l, t);
        }
    }

    // The pink close button on an error window: parry it to close the window and gain a card
    static final class CloseButton extends Entity {
        private final ErrorWindow window;

        CloseButton(ErrorWindow window) {
            super(window.x + window.halfWidth - 10, window.y - window.halfHeight + 8, 12, 12);
            this.window = window;
            parryable = true;
        }

        @Override
        void update(double dt, World world) {
            if (window.dead) dead = true;
        }

        @Override
        void parried(World world) {
            dead = true;
            window.dead = true;
            window.cleanup(world);
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            Art.draw(g, "boss/tv/close-button", cx, cy);
        }
    }

    // One bit of the infinite loop: orbits the screen, then shoots out at the hero
    static final class LoopBit extends Entity {
        static final double BEAT = 2.0;          // seconds between the pairs
        private final double cx, cy;
        private final int index;
        private double t;
        private double vx, vy;
        private boolean launched;
        private double flying;

        LoopBit(double cx, double cy, int index, boolean pink) {
            super(cx, cy, 13, 15);
            this.cx = cx;
            this.cy = cy;
            this.index = index;
            parryable = pink;
            erasable = true;
            harmful = true;
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            if (!launched) {
                double r = Math.min(175, t * 300);
                double a = index * Math.PI / 4 + t * 2.6;
                x = cx + Math.cos(a) * r;
                y = cy + Math.sin(a) * r;
                if (t > 1.8 + (index / 2) * LoopBit.BEAT) {
                    launched = true;
                    Hero h = world.hero();
                    double ang = Math.atan2(h.bodyCenterY() - y, h.x - x);
                    vx = Math.cos(ang) * 290;
                    vy = Math.sin(ang) * 290;
                }
            } else {
                x += vx * dt;
                y += vy * dt;
                flying += dt;
                if (flying > 6 || y > Screen.HEIGHT + 40 || y < -40) dead = true;
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int px = (int) Math.round(x - cameraX), py = (int) Math.round(y);
            String bit = index % 2 == 0 ? "0" : "1";
            boolean pink = parryable;
            Art.draw(g, "boss/tv/loop-bit-" + bit + (pink ? "-pink" : ""), px, py);
        }
    }

    // Stack overflow: the floor glows, then a stack of frames shoots up and sinks back
    static final class StackColumn extends Entity {
        private double delay;
        private double t;
        private static final double WARN = 0.9, UP = 0.18, STAY = 0.6, DOWN = 0.3, HEIGHT = 150;
        static final double NEXT_WAVE = 1.7;        // the second wave's warning shows while the first is up

        StackColumn(double x, double halfWidth, double delay) {
            super(x, Level.GROUND_Y + 100, halfWidth, HEIGHT / 2);
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            double rise;
            if (t < WARN) rise = 0;
            else if (t < WARN + UP) rise = (t - WARN) / UP;
            else if (t < WARN + UP + STAY) rise = 1;
            else if (t < WARN + UP + STAY + DOWN) rise = 1 - (t - WARN - UP - STAY) / DOWN;
            else { dead = true; return; }
            double top = Level.GROUND_Y - HEIGHT * rise;
            y = top + halfHeight;
            harmful = rise > 0.2;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cx = (int) Math.round(x - cameraX);
            if (t < WARN) {
                boolean blink = (int) (t * 12) % 2 == 0;
                int w = (int) halfWidth;
                Art.drawSized(g, blink ? "campus-fx/warning" : "campus-hud/charge", cx - w, (int) Level.GROUND_Y - 6, w * 2, 6);
                return;
            }
            int top = (int) Math.round(y - halfHeight), w = (int) halfWidth;
            for (int by = top; by < Level.GROUND_Y; by += 30) {
                int h = (int) Math.min(28, Level.GROUND_Y - by);
                // One stack frame (the lowest may be cut off by the floor).
                Art.draw(g, "boss/tv/stack-frame-" + w + "-" + h, cx - w, by);
            }
        }
    }

    // A CRT scan line: a thin warning line, then a beam across the whole square
    static final class ScanBeam extends Entity {
        private double delay;
        private double t;
        private static final double WARN = 0.9, ACTIVE = 0.3;

        // A beam between two heights above the floor.
        ScanBeam(double arenaLeft, double rightEdge, double bottom, double top, double delay) {
            super((arenaLeft + rightEdge) / 2, Level.GROUND_Y - (bottom + top) / 2, (rightEdge - arenaLeft) / 2, (top - bottom) / 2);
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            harmful = t >= WARN && t < WARN + ACTIVE;
            if (t >= WARN + ACTIVE) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int l = (int) Math.round(x - halfWidth - cameraX), w = (int) (halfWidth * 2), cy = (int) Math.round(y);
            int half = (int) halfHeight;
            if (t < WARN) {
                // Dotted lines along both edges of the coming beam.
                int c = (int) (t * 14) % 2 == 0 ? 0xFF7FB2FF : 0xFFFFFFFF;
                for (int px = l; px < l + w; px += 16) {
                    Art.fill(g, c, px, cy - half, 10, 2);
                    Art.fill(g, c, px, cy + half - 2, 10, 2);
                }
            } else {
                Art.drawSized(g, "campus-fx/beam", l, cy - half, w, half * 2);
            }
        }
    }

    // A giant mouse pointer: drifts after the hero and now and then "clicks" (lunges)
    static final class Cursor extends Entity {
        private double t;
        private double clickTimer = 1.1;
        private double lungeX, lungeY, lunge;

        Cursor(double x, double y) {
            super(x, y, 22, 30);
            shootable = true;
            health = 18;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            t += dt;
            Hero h = world.hero();
            harmful = lunge > 0;          // it only hurts while clicking
            if (lunge > 0) {
                lunge -= dt;
                x += lungeX * dt;
                y += lungeY * dt;
            } else {
                double a = Math.atan2(h.bodyCenterY() - y, h.x - x);
                x += Math.cos(a) * 120 * dt;
                y += Math.sin(a) * 120 * dt;
                clickTimer -= dt;
                if (clickTimer <= 0) {
                    lungeX = Math.cos(a) * 560;
                    lungeY = Math.sin(a) * 560;
                    lunge = 0.3;
                    clickTimer = 1.2;
                }
            }
            if (t > 7) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int px = (int) Math.round(x - cameraX - 18), py = (int) Math.round(y - 30);
            String[] arrow = {
                "#.........", "##........", "#o#.......", "#oo#......", "#ooo#.....", "#oooo#....",
                "#ooooo#...", "#oooooo#..", "#ooooooo#.", "#oooo####.", "#oo#o#....", "#o#.#o#...",
                "##..#o#...", "#....#o#..", ".....##..."};
            boolean warn = lunge <= 0 && clickTimer < 0.4 && (int) (clickTimer * 16) % 2 == 0;
            int fill = flashing() ? 0xFFFFFF : (warn ? 0xFF5050 : 0xF4F4F4);
            Art.draw(g, String.format("boss/tv/cursor-%06x", fill), px, py);
        }
    }

    // During "404" a plug lunges across the square at one height
    static final class PlugLunge extends Entity {
        private final double fromX, toX;
        private double delay;
        private double t;
        private static final double WARN = 0.7, OUT = 0.45, BACK = 0.22;

        PlugLunge(double fromX, double toX, double y, double delay) {
            super(fromX, y, 26, 14);
            this.fromX = fromX;
            this.toX = toX;
            this.delay = delay;
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) { delay -= dt; return; }
            t += dt;
            if (t < WARN) { x = fromX; harmful = false; }
            else if (t < WARN + OUT) { x = fromX + (toX - fromX) * (t - WARN) / OUT; harmful = true; }
            else if (t < WARN + OUT + BACK) { x = toX + (fromX - toX) * (t - WARN - OUT) / BACK; harmful = false; }
            else dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (delay > 0) return;
            int cy = (int) Math.round(y);
            if (t < WARN) {
                int c = (int) (t * 16) % 2 == 0 ? 0xFFFFE066 : 0xFFFF5050;
                for (int px = (int) (fromX - cameraX) - 20; px > (int) (toX - cameraX); px -= 26) Art.fill(g, c, px, cy - 2, 12, 4);
                return;
            }
            int head = (int) Math.round(x - cameraX);
            // The cable back to the set, then the plug.
            Art.drawSized(g, "campus-fx/piston", head, cy - 6, (int) (fromX - x), 12);
            Art.draw(g, "boss/tv/plug", head, cy);
        }
    }

    // A falling key from the calculator's old blackout attack.
    static final class FlyingKey extends Entity {
        static final double GRAVITY = 900;
        private static final int STEPS = Art.turnSteps(24);
        private static final int MAX_TILT = (int) Math.ceil(0.4 / (2 * Math.PI) * STEPS) + 1;
        private final double vx;
        private final boolean pink;
        private final String sprite;
        private double vy, delay, spin;

        FlyingKey(double x, double y, double vx, double vy, String key, boolean pink, double delay) {
            super(x, y, 16, 14);
            this.vx = vx;
            this.vy = vy;
            this.delay = delay;
            this.pink = pink;
            sprite = "boss/tv-key-" + Art.slug(key) + (pink ? "-pink" : "");
        }

        @Override
        void update(double dt, World world) {
            if (delay > 0) {
                delay -= dt;
                if (delay > 0) return;
            }
            harmful = true;
            parryable = pink;
            erasable = !pink;
            vy += GRAVITY * dt;
            x += vx * dt;
            y += vy * dt;
            spin += dt * 8;
            if (y > Screen.HEIGHT + 60 || x < world.cameraX() - 80) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            if (!harmful) return;
            int tilt = (int) Math.round(Math.sin(spin) * 0.4 / (2 * Math.PI) * STEPS);
            Art.draw(g, sprite + "-" + (tilt + MAX_TILT), x - cameraX, y);
        }
    }

    // The AC pulse is a low wave that travels the length of the arena.
    static final class StaticWave extends Entity {
        private static final int FRAMES = 12;

        StaticWave(double x) {
            super(x, Level.GROUND_Y - 18, 26, 18);
            harmful = true;
        }

        @Override
        void update(double dt, World world) {
            x -= 430 * dt;
            if (x < world.cameraX() - 60) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int frame = (int) (clock * 30 / (2 * Math.PI) * FRAMES) % FRAMES;
            Art.draw(g, "boss/tv-blackout/wave-" + frame, x - cameraX, Level.GROUND_Y);
        }
    }

    // Segmentation fault: a floor sector cracks (warning), then sparks for a moment
    static final class FloorCrack extends Entity {
        private double t;
        private static final double WARN = 1.0, ACTIVE = 1.2;

        FloorCrack(double left, double width) {
            super(left + width / 2, Level.GROUND_Y - 14, width / 2 - 4, 14);
        }

        @Override
        void update(double dt, World world) {
            t += dt;
            harmful = t >= WARN && t < WARN + ACTIVE;
            if (t >= WARN + ACTIVE) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int l = (int) Math.round(x - halfWidth - cameraX), w = (int) (halfWidth * 2), floor = (int) Level.GROUND_Y;
            if (t < WARN) {
                boolean bright = (int) (t * 10) % 2 == 0;
                for (int i = 0; i < 6; i++) {
                    int cx = l + 10 + i * (w - 20) / 5;
                    Art.draw(g, "boss/tv/crack" + (bright ? "-bright" : ""), cx, floor);
                }
                return;
            }
            Art.fill(g, 0xFF14161C, l, floor, w, 16);
            Random r = new Random((long) (t * 25) + l);
            for (int i = 0; i < 18; i++) {
                Art.drawScaled(g, "campus-fx/spark", l + r.nextInt(w), floor - r.nextInt(30), 0.5, 1);
            }
            Fonts.outlined(g, "SEGFAULT", Fonts.f12, x - cameraX, floor - 36, 0xFF3B3B, INK);
        }
    }
}
