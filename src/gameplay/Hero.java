// The student: run-and-gun platformer movement and combat
final class Hero {
    static final double HALF_WIDTH = 17;
    static final double HEIGHT = 84;
    static final double DUCK_HEIGHT = 46;

    private static final double RUN_SPEED = 330;
    private static final double GRAVITY = 3000;
    private static final double JUMP_SPEED = 830;          // ~115 high: reaches tier 2
    private static final double DOUBLE_JUMP_SPEED = 680;   // +77: still short of tier 3 from the ground
    private static final double JUMP_RELEASE_SPEED = 300;
    private static final double PARRY_BOUNCE = 820;
    private static final double MAX_FALL = 1150;
    private static final double DASH_SPEED = 900;
    private static final double DASH_SECONDS = 0.2;
    private static final double DASH_INVULNERABLE = 0.08;
    private static final double DASH_COOLDOWN = 0.22;
    private static final double COYOTE_SECONDS = 0.08;
    private static final double JUMP_BUFFER_SECONDS = 0.12;
    private static final double DROP_SECONDS = 0.25;
    private static final double PARRY_WINDOW = 0.3;
    private static final double RUN_CYCLE = 96;
    private static final double HURT_INVULNERABLE = 1.6;

    double x;
    double y;
    private double vy;
    private int facing = 1;
    private boolean grounded = true;
    private Level.Platform standingOn;
    private Level.Platform droppingThrough;
    private double dropTimer;
    private double coyote;
    private double jumpBuffer;
    private boolean airDashUsed;
    private double dashTime;
    private int dashDirection;
    private double dashCooldown;
    private boolean ducking;
    private boolean locked;
    private boolean running;
    private double runPhase;
    private double safeX;
    private int health;
    private double invulnerable;
    private boolean fellThisTick;

    // Combat.
    private Loadout loadout = Loadout.starter();
    private int weaponSlot;
    private double shootCooldown;
    private double shootPose;
    private boolean holdingFire;
    private double aimX = 1, aimY;
    private double cards;
    private boolean doubleJumpUsed;
    private boolean jumpedThisTick, dashedThisTick, hurtThisTick, specialThisTick;
    private int cardsUsed;
    private boolean doubleJumpedThisTick;
    private double parryTimer;
    private double specialTimer;
    private boolean swappedThisTick;
    private boolean parriedThisTick;

    private final GameAssets assets;

    Hero(double x, GameAssets assets) {
        this.assets = assets;
        this.x = x;
        this.y = Level.GROUND_Y;
        this.safeX = x;
        this.health = maxHealth();
    }

    void setLoadout(Loadout loadout) {
        this.loadout = loadout;
        weaponSlot = 0;
        health = maxHealth();
    }

    void update(double dt, Controls controls, Level level, double minX, double maxX, World world) {
        fellThisTick = false;
        swappedThisTick = false;
        parriedThisTick = false;
        doubleJumpedThisTick = false;
        jumpedThisTick = false;
        dashedThisTick = false;
        hurtThisTick = false;
        specialThisTick = false;
        invulnerable = Math.max(0, invulnerable - dt);
        dashCooldown = Math.max(0, dashCooldown - dt);
        dropTimer = Math.max(0, dropTimer - dt);
        shootCooldown = Math.max(0, shootCooldown - dt);
        shootPose = Math.max(0, shootPose - dt);
        parryTimer = Math.max(0, parryTimer - dt);
        if (dropTimer == 0) droppingThrough = null;
        boolean jumpPressed = controls.pressed(Controls.Action.JUMP);
        jumpBuffer = jumpPressed ? JUMP_BUFFER_SECONDS : Math.max(0, jumpBuffer - dt);

        int horizontal = controls.horizontal();
        int vertical = controls.vertical();
        boolean down = vertical > 0;

        if (controls.pressed(Controls.Action.SWAP)) {
            weaponSlot ^= 1;
            swappedThisTick = true;
        }

        // A special move freezes the hero briefly, even in mid-air.
        if (specialTimer > 0) {
            specialTimer = Math.max(0, specialTimer - dt);
            running = false;
            return;
        }
        if (controls.pressed(Controls.Action.SPECIAL) && cards >= 1 && dashTime == 0) {
            useSpecial(world);
            return;
        }

        // Jump again in mid-air: a double jump that is also a parry attempt.
        if (jumpPressed && !grounded && coyote == 0 && dashTime == 0) {
            if (!doubleJumpUsed) {
                doubleJumpUsed = true;
                vy = Math.min(vy, -DOUBLE_JUMP_SPEED);  // never weakens a jump still rising fast
                doubleJumpedThisTick = true;
            }
            // Every press in the air is a parry attempt, so pink chains can be spammed.
            parryTimer = PARRY_WINDOW;
            jumpBuffer = 0;
        }

        if (controls.pressed(Controls.Action.DASH) && dashTime == 0 && dashCooldown == 0
                && (grounded || !airDashUsed)) {
            dashDirection = horizontal != 0 ? horizontal : facing;
            facing = dashDirection;
            dashTime = DASH_SECONDS;
            dashedThisTick = true;
            if (!grounded) airDashUsed = true;
            vy = 0;
            ducking = false;
            parryTimer = 0;
        }

        locked = grounded && dashTime == 0 && controls.held(Controls.Action.LOCK);
        double startX = x;
        if (dashTime > 0) {
            double step = Math.min(dt, dashTime);
            x += dashDirection * DASH_SPEED * step;
            dashTime -= step;
            if (dashTime <= 0) {
                dashTime = 0;
                dashCooldown = DASH_COOLDOWN;
            }
        } else {
            ducking = grounded && down && !locked && jumpBuffer == 0;
            if (horizontal != 0) facing = horizontal;
            if (!ducking && !locked) x += horizontal * RUN_SPEED * dt;
            if (jumpBuffer > 0 && (grounded || coyote > 0)) {
                jumpBuffer = 0;
                if (down && grounded && standingOn != null) {
                    // Drop down through the platform underfoot.
                    droppingThrough = standingOn;
                    dropTimer = DROP_SECONDS;
                    grounded = false;
                    standingOn = null;
                    y += 1;
                } else {
                    vy = -JUMP_SPEED;
                    jumpedThisTick = true;
                    grounded = false;
                    standingOn = null;
                    parryTimer = PARRY_WINDOW;   // jumping straight into a pink object parries too
                }
                coyote = 0;
                ducking = false;
                locked = false;
            }
            if (!controls.held(Controls.Action.JUMP) && vy < -JUMP_RELEASE_SPEED) {
                vy = -JUMP_RELEASE_SPEED;
            }
        }
        pushOutOfBoxes(level, startX);
        x = Math.max(minX + HALF_WIDTH, Math.min(maxX - HALF_WIDTH, x));

        if (dashTime == 0 && !grounded) {
            vy = Math.min(MAX_FALL, vy + GRAVITY * dt);
        }
        moveVertically(dt, level);

        double moved = Math.abs(x - startX);
        running = grounded && dashTime == 0 && !ducking && !locked && moved > 0.01;
        runPhase = running ? (runPhase + moved / RUN_CYCLE) % 1.0 : 0;
        boolean aimHigh = controls.held(Controls.Action.AIM_HIGH);
        updateAim(aimHigh ? 0 : horizontal, aimHigh ? -1 : vertical);
        holdingFire = controls.held(Controls.Action.SHOOT);
        if (holdingFire && dashTime == 0 && shootCooldown == 0) {
            shoot(world);
        }

        if (grounded) coyote = COYOTE_SECONDS;
        else coyote = Math.max(0, coyote - dt);
        if (grounded && standingOn == null && level.safeGround(x, HALF_WIDTH)) {
            safeX = x;
        }

        if (y > Level.FALL_Y) {
            // Fell into a pit: back to the last safe spot.
            x = safeX;
            y = Level.GROUND_Y;
            vy = 0;
            grounded = true;
            standingOn = null;
            dashTime = 0;
            fellThisTick = true;
        }
    }

    private void pushOutOfBoxes(Level level, double startX) {
        for (Level.Platform p : level.platforms) {
            if (!p.kind().box || y <= p.y() + 1) continue;     // standing on or above it
            if (x + HALF_WIDTH <= p.left() || x - HALF_WIDTH >= p.right()) continue;
            if (startX + HALF_WIDTH <= p.left() + 1) x = p.left() - HALF_WIDTH;
            else if (startX - HALF_WIDTH >= p.right() - 1) x = p.right() + HALF_WIDTH;
            else x = (x < (p.left() + p.right()) / 2) ? p.left() - HALF_WIDTH : p.right() + HALF_WIDTH;
        }
    }

    private void updateAim(int h, int v) {
        double ax, ay;
        if (ducking) {
            ax = facing;
            ay = 0;
        } else if (grounded && (locked || h == 0)) {
            ax = h;
            ay = v;
            if (ax == 0 && ay == 0) ax = facing;
        } else if (grounded) {
            ax = facing;
            ay = v;
        } else {
            ax = h;
            ay = v;
            if (ax == 0 && ay == 0) ax = facing;
        }
        double len = Math.hypot(ax, ay);
        aimX = ax / len;
        aimY = ay / len;
    }

    boolean aimsAboveGround() {
        return grounded && !ducking && !dashing() && !usingSpecial() && aimY < 0;
    }

    int raisedAimColumn() { return running ? 1 + runCel() : 0; }

    GameAssets.AimPose lowerAimPose() {
        if (aimY < 0 || ducking || dashing() || usingSpecial() || !(shootingPose() || locked)) return null;
        int stance = !grounded ? 7 : raisedAimColumn();
        int direction = aimY == 0 ? 0 : aimX == 0 ? 2 : 1;
        return assets.lowerAimPose(stance, direction, recoilCel());
    }

    int recoilCel() {
        if (shootPose > 0.22) return 0; // full reach on the release
        if (shootPose > 0.18) return 2;
        if (shootPose > 0.15) return 1;
        return 0;
    }

    double muzzleX() {
        GameAssets.AimPose pose = lowerAimPose();
        if (pose != null) return x + facing * (pose.tipX() - GameAssets.HERO_CELL_WIDTH / 2.0) * RunAim.SCALE;
        if (aimsAboveGround())
            return x + facing * (RunAim.tipX(raisedAimColumn(), aimX == 0, recoilCel()) - GameAssets.HERO_CELL_WIDTH / 2.0) * RunAim.SCALE;
        if (aimX == 0) return x + facing * 6;
        return x + aimX * 42;
    }

    double muzzleY() {
        GameAssets.AimPose pose = lowerAimPose();
        if (pose != null) return y + (pose.tipY() - pose.anchorY()) * RunAim.SCALE;
        if (aimsAboveGround())
            return y + (RunAim.tipY(raisedAimColumn(), aimX == 0, recoilCel()) - RunAim.FLOOR) * RunAim.SCALE;
        if (ducking) return y - 26;
        return y - 54 + aimY * 40;
    }

    private void shoot(World world) {
        Weapon weapon = weapon();
        shootPose = 0.24;
        Shot[] volley = Shot.fire(weapon, muzzleX(), muzzleY(), aimX, aimY, damageScale());
        for (Shot s : volley) world.addShot(s);
        shootCooldown = weapon.interval;
    }

    private void useSpecial(World world) {
        int cost = loadout.passive().poweredCost();
        boolean powered = cards >= cost;
        cards -= powered ? cost : 1;
        for (Shot s : Shot.special(weapon(), powered, muzzleX(), muzzleY(), aimX, aimY)) world.addShot(s);
        specialTimer = powered ? 0.5 : 0.28;
        specialThisTick = true;
        cardsUsed += powered ? cost : 1;
        if (!grounded) vy = 0;
        if (powered) invulnerable = Math.max(invulnerable, 0.9);
        dashTime = 0;
        world.effect(powered ? Effect.Kind.PARRY : Effect.Kind.HIT, muzzleX(), muzzleY());
    }

    private void moveVertically(double dt, Level level) {
        if (grounded) {
            // Temporary platforms (boss error windows) can vanish from under the hero.
            boolean supported = standingOn != null
                ? standingOn.under(x, HALF_WIDTH) && level.platforms.contains(standingOn)
                : level.groundUnder(x);
            if (supported) {
                return;
            }
            // Walked off an edge.
            grounded = false;
            standingOn = null;
        }
        double prevFeet = y;
        double nextFeet = y + vy * dt;
        if (vy >= 0) {
            Level.Platform platform = level.landingPlatform(x, HALF_WIDTH, prevFeet, nextFeet, droppingThrough);
            boolean ground = level.groundUnder(x) && prevFeet <= Level.GROUND_Y && nextFeet >= Level.GROUND_Y;
            if (platform != null) {
                land(platform.y(), platform);
                return;
            }
            if (ground) {
                land(Level.GROUND_Y, null);
                return;
            }
        }
        y = nextFeet;
    }

    private void land(double feet, Level.Platform platform) {
        y = feet;
        vy = 0;
        grounded = true;
        standingOn = platform;
        airDashUsed = false;
        doubleJumpUsed = false;
        parryTimer = 0;
    }

    boolean canParry() {
        return !grounded && dashTime == 0 && parryTimer > 0;
    }

    boolean parriesBullets() {
        return loadout.passive() == Passive.HOC_BA;
    }

    void parrySucceeded() {
        vy = -PARRY_BOUNCE;
        grounded = false;
        parryTimer = 0;
        airDashUsed = false;
        doubleJumpUsed = false;
        invulnerable = Math.max(invulnerable, 0.35);
        gainCards(1);
        parriedThisTick = true;
    }

    void gainCards(double amount) {
        cards = Math.min(maxCards(), cards + amount);
    }

    // What "1 Đêm là đủ" rolled on the last hit: none, trúng tủ (0), lệch tủ (1), ngủ quên (2)
    enum Luck { NONE, TRUNG_TU, LECH_TU, NGU_QUEN }

    private Luck luck = Luck.NONE;
    private int luckSerial;
    private final java.util.Random dice = new java.util.Random();

    void hurt(boolean costsHealth) {
        if (vulnerable()) {
            int loss = 1;
            if (costsHealth && loadout.passive() == Passive.MOT_DEM) {
                // "1 Đêm là đủ": half the time the night of cramming covered it.
                double roll = dice.nextDouble();
                luck = roll < 0.5 ? Luck.TRUNG_TU : roll < 0.75 ? Luck.LECH_TU : Luck.NGU_QUEN;
                luckSerial++;
                loss = luck == Luck.TRUNG_TU ? 0 : luck == Luck.LECH_TU ? 1 : 2;
                if (loss == 0) {
                    invulnerable = 0.6;           // no re-roll on the very next frame
                    return;
                }
            }
            if (costsHealth) health = Math.max(0, health - loss);
            hurtThisTick = true;
            invulnerable = HURT_INVULNERABLE;
            if (grounded) {
                vy = -380;
                grounded = false;
                standingOn = null;
            }
        }
    }

    void heal(int hearts) {
        health = Math.min(maxHealth(), health + hearts);
    }

    boolean vulnerable() {
        if (invulnerable > 0) return false;
        if (dashTime > 0) {
            double elapsed = DASH_SECONDS - dashTime;
            if (elapsed < DASH_INVULNERABLE) return false;
        }
        return true;
    }

    void respawn(double atX) {
        x = atX;
        y = Level.GROUND_Y;
        vy = 0;
        grounded = true;
        standingOn = null;
        dashTime = 0;
        specialTimer = 0;
        health = maxHealth();
        invulnerable = 0;
        cards = 0;
        safeX = atX;
    }

    int maxHealth() {
        return devHealth ? DEV_HEALTH : loadout.passive().maxHealth();
    }

    // Dev setting: a hundred hearts for testing.
    static final int DEV_HEALTH = 100;
    private boolean devHealth;

    void setDevHealth(boolean on) {
        devHealth = on;
        health = maxHealth();
    }

    double damageScale() {
        return loadout.passive().damageScale();
    }

    int maxCards() {
        return loadout.passive().maxCards();
    }

    int poweredCost() {
        return loadout.passive().poweredCost();
    }

    Luck luck() { return luck; }
    int luckSerial() { return luckSerial; }

    Weapon weapon() {
        return weaponSlot == 0 ? loadout.first() : loadout.second();
    }

    Loadout loadout() { return loadout; }

    boolean grounded() { return grounded; }
    boolean dashing() { return dashTime > 0; }
    double dashProgress() { return 1 - dashTime / DASH_SECONDS; }
    boolean ducking() { return ducking; }
    boolean locked() { return locked; }
    boolean running() { return running; }
    int runCel() { return (int) (runPhase * 6); }
    double verticalSpeed() { return vy; }
    int facing() { return facing; }
    int health() { return health; }
    boolean invulnerable() { return invulnerable > 0; }
    double invulnerableTime() { return invulnerable; }
    boolean fellThisTick() { return fellThisTick; }
    boolean swappedThisTick() { return swappedThisTick; }
    boolean parriedThisTick() { return parriedThisTick; }
    boolean doubleJumpedThisTick() { return doubleJumpedThisTick; }
    boolean jumpedThisTick() { return jumpedThisTick; }
    boolean dashedThisTick() { return dashedThisTick; }
    boolean hurtThisTick() { return hurtThisTick; }
    boolean specialThisTick() { return specialThisTick; }
    int cardsUsed() { return cardsUsed; }
    boolean doubleJumpUsed() { return doubleJumpUsed; }
    boolean parrying() { return parryTimer > 0; }
    boolean usingSpecial() { return specialTimer > 0; }
    boolean shootingPose() { return shootPose > 0 || holdingFire; }
    double shootPoseTime() { return shootPose; }
    double aimX() { return aimX; }
    double aimY() { return aimY; }
    double cards() { return cards; }

    double height() {
        return ducking ? DUCK_HEIGHT : HEIGHT;
    }

    double bodyCenterY() {
        return y - height() / 2;
    }
}
