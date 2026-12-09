import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

// A playable side-scrolling level
final class LevelScreen implements Screen, World {
    private static final double CAMERA_LEAD = 0.40;
    private static final double PARRY_REACH = 24;

    private final Level level;
    private final Hero hero;
    private final LevelScene scene;
    private final LevelHud hud;
    private final Set<Level.Coin> collected = new HashSet<>();
    private final List<Entity> entities = new ArrayList<>();
    private final List<Entity> spawned = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final List<Effect> effects = new ArrayList<>();
    private double cameraX;
    private int checkpointsReached;
    private double clock;
    private double lockLeft = Double.NaN;
    private int deaths;
    private boolean easy;
    // Bosses and mini-bosses run slower and take more damage on Thường.
    private static final double EASY_TEMPO = 0.85, EASY_DAMAGE = 1.2;
    private boolean walkingOut;
    private GoatEntrance goatEntrance;
    private final List<Double> positivePoints = new ArrayList<>();
    private final Set<Double> claimedPoints = new HashSet<>();
    private static final double DEATH_SECONDS = 2.2;
    private boolean farmShown;
    private int luckSeen;
    private boolean expelled;
    private int expelIndex;
    private double expelClock;
    private double dyingTime = -1;
    private double deathX, deathY;
    // In GOAT's room progress measures the share of his health depleted.
    private double deathBossDone = -1;
    private boolean completed;
    private final Controls walkRight = new Controls();
    {
        walkRight.keyPressed(KeyEvent.VK_RIGHT);
    }
    private LevelHooks hooks = LevelHooks.NONE;
    private final Set<Integer> takenBefore = new HashSet<>();
    private boolean musicStarted;
    private boolean shotSoundThisTick, hitSoundThisTick;
    private double elapsed;
    private int parries;
    private final PauseMenu pauseMenu = new PauseMenu();
    private Controls keyNames = new Controls();

    LevelScreen(GameAssets assets, Level level, Supplier<Double> fps) {
        this(assets, level, Loadout.starter(), fps);
    }

    LevelScreen(GameAssets assets, Level level, Loadout loadout, Supplier<Double> fps) {
        this.level = level;
        hero = new Hero(level.startX, assets);
        hero.setLoadout(loadout);
        scene = new LevelScene(assets, level, hero);
        hud = new LevelHud(level, hero, assets.pixelFont.deriveFont(12f), fps);
        Fonts.init(assets);
        entities.addAll(level.spawner.apply(level.startX));
        cameraX = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD);
    }

    void setHooks(LevelHooks hooks, java.util.Collection<Integer> coinsAlreadyTaken, Controls keyNames) {
        this.hooks = hooks;
        this.takenBefore.addAll(coinsAlreadyTaken);
        this.keyNames = keyNames;
    }

    LevelHooks.Result result() {
        return new LevelHooks.Result(elapsed, hero.health(), hero.maxHealth(), parries, hero.cardsUsed(), deaths,
            easy, takenBefore.size() + collected.size(), level.coins.size());
    }

    @Override public Hero hero() { return hero; }
    @Override public List<Entity> entities() { return entities; }
    @Override public void addEntity(Entity entity) { spawned.add(entity); }
    @Override
    public void addShot(Shot shot) {
        shots.add(shot);
        if (!shotSoundThisTick && !shot.special) {
            shotSoundThisTick = true;
            hooks.sound(Audio.Sfx.SHOOT);
        }
    }

    @Override public void gainCards(double cards) { hero.gainCards(cards); }

    @Override
    public void effect(Effect.Kind kind, double x, double y) {
        effects.add(new Effect(kind, x, y));
        switch (kind) {
            case HIT -> { if (!hitSoundThisTick) { hitSoundThisTick = true; hooks.sound(Audio.Sfx.HIT); } }
            case BOOM, BIG_BOOM, SHATTER -> hooks.sound(Audio.Sfx.EXPLODE);
            default -> { }
        }
    }

    @Override public void playMusic(Audio.Song song) { hooks.music(song); }
    @Override public double clock() { return clock; }
    boolean tutorial() { return level.practice; }
    @Override public Level level() { return level; }
    @Override public double cameraX() { return cameraX; }
    @Override public void lockCamera(double left) { lockLeft = left; }
    @Override public void unlockCamera() { lockLeft = Double.NaN; }
    @Override public void announce(String text) { hud.showToast(text); }
    @Override public void banner(String text, double seconds) {
        hud.showBanner(text, seconds);
    }
    @Override public boolean easy() { return easy; }

    @Override
    public void bossDefeated() {
        lockLeft = Double.NaN;
        walkingOut = true;
        hooks.stopMusic();
        hooks.sound(Audio.Sfx.VICTORY);
        shots.clear();
        for (Entity e : entities) if (e.harmful) e.dead = true;
    }

    @Override
    public void finishLevel() {
        if (completed) return;
        completed = true;
        if (level.theme != Level.Theme.LECTURE_HALL) hooks.stopMusic();
        hooks.finished(result());
    }

    @Override
    public void positivePoint(double x) {
        // The board appears (and becomes the respawn point) now; the heart comes only on touching it.
        positivePoints.add(x);
        hud.showToast("Điểm tích cực! Chạm vào bảng để hồi 1 tim");
        effect(Effect.Kind.PARRY, x, Level.GROUND_Y - 120);
    }

    private void touchPositivePoints() {
        for (double px : positivePoints) {
            if (claimedPoints.contains(px) || Math.abs(hero.x - px) > 50 || hero.y < Level.GROUND_Y - 160) continue;
            claimedPoints.add(px);
            boolean healed = hero.health() < hero.maxHealth();
            hero.heal(1);
            hud.showToast(healed ? "Điểm tích cực: +1 tim" : "Điểm tích cực (tim đã đầy)");
            hooks.sound(Audio.Sfx.CHECKPOINT);
            effect(Effect.Kind.PARRY, hero.x, hero.y - 100);
        }
    }

    private double bossTempo() {
        return easy ? EASY_TEMPO : 1;
    }

    private double bossDamage() {
        return easy ? EASY_DAMAGE : 1;
    }

    void setEasy(boolean easy) {
        this.easy = easy;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        hud.updateTimers(dt);
        shotSoundThisTick = false;
        hitSoundThisTick = false;
        if (!musicStarted) {
            musicStarted = true;
            hooks.music(Audio.Song.RUN);
        }
        if (completed) {
            return;
        }
        if (goatEntrance != null) {
            if (goatEntrance.update(dt, controls)) finishLevel();
            return;
        }
        if (pauseMenu.isOpen()) {
            clock -= dt;          // the world stands still
            pauseMenu.update(controls, hooks);
            return;
        }
        if (expelled) {
            updateExpelled(dt, controls);
            return;
        }
        if (controls.pressed(Controls.Action.PAUSE) && dyingTime < 0 && !walkingOut) {
            controls.consume(Controls.Action.PAUSE);
            pauseMenu.open();
            hooks.sound(Audio.Sfx.MENU_SELECT);
            return;
        }
        elapsed += dt;
        if (dyingTime >= 0) {
            updateDying(dt);
            return;
        }
        if (walkingOut) {
            // After the TV fight the hero walks toward Parabol.
            if (hero.x >= level.goatEncounterX) {
                goatEntrance = new GoatEntrance(hero.x + 165, hooks);
                return;
            }
            controls = walkRight;
        }

        double cardsBefore = hero.cards();
        updateHero(dt, controls);
        updateCombat(dt, cardsBefore);
        checkDeath();
        updateCamera(dt);
        updatePickups();
        debugKeys(controls);
    }

    private void updateDying(double dt) {
        // The world keeps moving while the ghost rises; the hero takes no input or hits.
        dyingTime += dt;
        updateEntities(dt);
        removeDeadEntities();
        for (Effect fx : effects) fx.age += dt;
        effects.removeIf(fx -> fx.done());
        if (completed || dyingTime < DEATH_SECONDS) return;
        if (deaths <= respawns()) {
            dyingTime = -1;
            restartFromCheckpoint();
        } else if (hooks.gameOver()) {
            completed = true;
        } else {
            expelled = true;
            expelIndex = 0;
            expelClock = 0;
        }
    }

    private void updateHero(double dt, Controls controls) {
        double[] bounds = heroBounds();
        hero.update(dt, controls, level, bounds[0], bounds[1], this);
        if (hero.swappedThisTick()) hud.showWeapon();
        if (hero.doubleJumpedThisTick()) effect(Effect.Kind.SPARK_OFF, hero.x, hero.y);
        if (hero.jumpedThisTick() || hero.doubleJumpedThisTick()) hooks.sound(Audio.Sfx.JUMP);
        if (hero.dashedThisTick()) hooks.sound(Audio.Sfx.DASH);
        if (hero.specialThisTick()) hooks.sound(Audio.Sfx.SPECIAL);
        if (hero.fellThisTick()) {
            hero.hurt(!level.practice);
        }
    }

    private void updateCombat(double dt, double cardsBefore) {
        updateEntities(dt);
        for (Shot s : shots) s.update(dt, this);
        resolveShots();
        resolveHeroContacts();
        if (hero.parriedThisTick()) {
            parries++;
            hooks.sound(Audio.Sfx.PARRY);
        }
        if (hero.hurtThisTick()) hooks.sound(Audio.Sfx.HURT);
        if (hero.luckSerial() != luckSeen) {
            luckSeen = hero.luckSerial();
            Hero.Luck luck = hero.luck();
            hud.showLuck(luck);
            if (luck == Hero.Luck.TRUNG_TU) hooks.sound(Audio.Sfx.PARRY);
        }
        hud.updateLuck(dt);
        if (hero.cards() > cardsBefore + 0.99) effect(Effect.Kind.CARD, hero.x, hero.y - 110);
        removeDeadEntities();
        shots.removeIf(s -> s.dead);
        effects.removeIf(fx -> fx.done());
        for (Effect fx : effects) fx.age += dt;
    }

    private void checkDeath() {
        if (hero.health() != 0 || dyingTime >= 0) return;
        dyingTime = 0;
        deathX = hero.x;
        deathY = hero.y;
        deathBossDone = -1;
        if (level.theme == Level.Theme.GOAT_OFFICE) {
            for (Entity e : entities) if (e instanceof GoatBoss boss) deathBossDone = boss.damageDone();
        }
        effect(Effect.Kind.SHATTER, hero.x, hero.bodyCenterY());
        deaths++;
        if (level.theme != Level.Theme.GOAT_OFFICE) banner(deathTitle(deaths), DEATH_SECONDS);
        hooks.sound(deaths > respawns() ? Audio.Sfx.DEATH : Audio.Sfx.BELL);
    }

    private void updatePickups() {
        if (hero.health() > 0) touchPositivePoints();
        for (int i = checkpointsReached; i < level.checkpoints.size(); i++) {
            if (hero.x >= level.checkpoints.get(i).x()) {
                checkpointsReached = i + 1;
                boolean healed = hero.health() < hero.maxHealth();
                hero.heal(1);
                if (healed) effect(Effect.Kind.PARRY, hero.x, hero.y - 100);
                hud.showToast("Đã điểm danh! (" + checkpointsReached + "/" + level.checkpoints.size() + ")"
                    + (healed ? "  +1 tim" : ""));
                hooks.sound(Audio.Sfx.CHECKPOINT);
            }
        }
        for (int i = 0; i < level.coins.size(); i++) {
            Level.Coin coin = level.coins.get(i);
            if (!coinVisible(i)) continue;
            if (Math.abs(coin.x() - hero.x) < 26 && Math.abs(coin.y() - hero.bodyCenterY()) < hero.height() / 2 + 12) {
                collected.add(coin);
                hooks.coinTaken(i);
                hooks.sound(Audio.Sfx.COIN);
                hud.showToast("+1 Điểm cộng (" + coinsTotal() + "/" + level.coins.size() + ")");
            }
        }
    }

    private boolean coinVisible(int index) {
        return !takenBefore.contains(index) && !collected.contains(level.coins.get(index));
    }

    private int coinsTotal() {
        return takenBefore.size() + collected.size();
    }

    private void updateEntities(double dt) {
        for (Entity e : entities) e.update(e.boss ? dt * bossTempo() : dt, this);
        entities.addAll(spawned);
        spawned.clear();
    }

    private void removeDeadEntities() {
        for (Entity e : entities) if (e.dead) e.removed(this);
        entities.removeIf(e -> e.dead);
    }

    private double[] heroBounds() {
        double min = cameraX, max = cameraX + Screen.WIDTH;
        for (Entity e : entities) {
            if (!e.solid || e.dead) continue;
            // Only things at the hero's height block her (an elevator wall on another tier does not).
            if (Math.abs(hero.bodyCenterY() - e.y) >= e.halfHeight + hero.height() / 2) continue;
            if (e.x > hero.x) max = Math.min(max, e.x - e.halfWidth);
            else min = Math.max(min, e.x + e.halfWidth);
        }
        return new double[]{min, max};
    }

    private void resolveShots() {
        for (Shot s : shots) {
            if (s.dead) continue;
            for (Entity e : entities) {
                if (s.dead) break;
                if (!e.shootable || e.dead || !e.overlapsCircle(s.x, s.y, s.radius)) continue;
                if (!s.canHit(e, clock)) continue;
                s.markHit(e, clock);
                if (e.specialOnly && !s.special) {
                    effect(Effect.Kind.SPARK_OFF, s.x, s.y);
                    s.dead = true;
                    continue;
                }
                double damage = s.contactDamage();
                e.damage(e.bossPart ? damage * bossDamage() : damage, this);
                if (!s.special) hero.gainCards(damage / Shot.DAMAGE_PER_CARD);
                effect(Effect.Kind.HIT, s.x, s.y);
                s.onHit(this, e);
            }
        }
    }

    private void resolveHeroContacts() {
        double cy = hero.bodyCenterY(), hh = hero.height() / 2;
        // Parries first, over every entity: a parry this tick means no damage this tick,
        // whatever order the things touching the hero are listed in.
        boolean parried = false;
        for (Entity e : entities) {
            if (e.dead || !hero.canParry()) continue;
            boolean pink = e.parryable || hero.parriesBullets() && e.erasable && e.harmful;
            // Parrying is forgiving: a box well larger than the body.
            if (pink && e.overlaps(hero.x, cy, Hero.HALF_WIDTH + PARRY_REACH, hh + PARRY_REACH)) {
                hero.parrySucceeded();
                effect(Effect.Kind.PARRY, e.x, e.y);
                e.parried(this);
                parried = true;
                break;
            }
        }
        for (Entity e : entities) {
            if (e.dead || parried) continue;
            if (!e.overlaps(hero.x, cy, Hero.HALF_WIDTH, hh)) continue;
            if (e.harmful && hero.vulnerable()) {
                hero.hurt(!level.practice);
                effect(Effect.Kind.HIT, hero.x, cy);
            }
        }
        if (level.practice) {
            for (Entity e : entities) {
                if (e instanceof TutorialProps.ExitDoor door
                        && Math.abs(hero.x - door.x) < door.halfWidth && hero.grounded()) {
                    finishLevel();
                    break;
                }
            }
        }
    }

    private void updateExpelled(double dt, Controls controls) {
        expelClock += dt;
        dyingTime = Math.min(DEATH_SECONDS - 0.01, dyingTime + dt);
        for (Effect fx : effects) fx.age += dt;
        effects.removeIf(fx -> fx.done());
        if (expelClock < 0.8) return;          // let the decree land before taking input
        if ((controls.pressed(Controls.Action.UP) || controls.pressed(Controls.Action.DOWN)) && (!withdrawal() || farmShown)) {
            expelIndex = 1 - expelIndex;
            hooks.sound(Audio.Sfx.MENU_MOVE);
        }
        if (controls.pressed(Controls.Action.JUMP) || controls.pressed(Controls.Action.CONFIRM)) {
            hooks.sound(Audio.Sfx.MENU_SELECT);
            if (withdrawal() && !farmShown) {
                // The letter is signed; the trip home comes before the menu.
                farmShown = true;
                hooks.farmComic();
                return;
            }
            if (expelIndex == 0) hooks.restart();
            else hooks.quitToMenu();
        }
    }

    private boolean withdrawal() {
        return hero.loadout().passive() == Passive.HS_NGHEO && level.theme != Level.Theme.GOAT_OFFICE;
    }

    int respawns() {
        return level.respawnsOverride >= 0 ? level.respawnsOverride : hero.loadout().passive().respawns();
    }

    private String deathTitle(int n) {
        if (n > respawns()) return withdrawal() ? "THÔI HỌC..." : "ĐUỔI HỌC!";
        return switch (hero.loadout().passive()) {
            case NAM_DAU -> n == 1 ? "TRƯỢT 7 TÍN" : "CẢNH CÁO MỨC " + (n - 1);
            case HS_NGHEO -> "CẢNH CÁO";
            default -> "CẢNH CÁO MỨC " + n;
        };
    }

    private void restartFromCheckpoint() {
        hero.respawn(respawnX());
        lockLeft = Double.NaN;
        cameraX = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD);
        shots.clear();
        for (Entity e : entities) e.removed(this);
        entities.clear();
        spawned.clear();
        level.platforms.removeIf(p -> p.kind() == Level.PlatformKind.TEMPORARY);
        entities.addAll(level.spawner.apply(respawnX()));
        String title = deathTitle(deaths);
        hud.showToast(title.charAt(0) + title.substring(1).toLowerCase(java.util.Locale.ROOT) + " · hồi sinh tại "
            + (checkpointsReached == 0 ? "đầu màn" : "Điểm danh " + checkpointsReached));
    }

    private double respawnX() {
        double x = checkpointsReached == 0 ? level.startX : level.checkpoints.get(checkpointsReached - 1).x() + 40;
        for (double p : positivePoints) x = Math.max(x, p);
        return x;
    }

    private void updateCamera(double dt) {
        if (!Double.isNaN(lockLeft)) {
            // Glide onto the arena, then hold still.
            cameraX += (lockLeft - cameraX) * Math.min(1, dt * 6);
            if (Math.abs(lockLeft - cameraX) < 0.5) cameraX = lockLeft;
            return;
        }
        double target = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD + hero.facing() * 40);
        cameraX += (target - cameraX) * Math.min(1, dt * 5);
        cameraX = clampCamera(cameraX);
        // Never let the hero leave the screen while the camera catches up.
        cameraX = Math.max(cameraX, hero.x + Hero.HALF_WIDTH - Screen.WIDTH + 80);
        cameraX = Math.min(cameraX, hero.x - Hero.HALF_WIDTH - 80);
        cameraX = clampCamera(cameraX);
    }

    private double clampCamera(double x) {
        return Math.max(0, Math.min(level.width - Screen.WIDTH, x));
    }

    private void debugKeys(Controls controls) {
        for (int i = 0; i < level.zones.size() && i < 9; i++) {
            if (controls.pressedKey(KeyEvent.VK_1 + i)) {
                teleport(level.zones.get(i).left() + 120);
                hud.showToast(level.zones.get(i).name());
            }
        }
        if (controls.pressedKey(KeyEvent.VK_F3)) hud.toggleDebug();
    }

    @Override
    public void render(Graphics2D g) {
        scene.drawBackdrop(g, cameraX, clock);
        scene.drawCheckpoints(g, cameraX, checkpointsReached);
        scene.drawPositivePoints(g, cameraX, clock, positivePoints, claimedPoints);
        scene.drawCoins(g, cameraX, clock, this::coinVisible);
        for (Entity e : entities) {
            if (e.x + e.halfWidth + 80 > cameraX && e.x - e.halfWidth - 80 < cameraX + Screen.WIDTH) {
                e.render(g, cameraX, clock);
            }
        }
        scene.drawParryHints(g, entities, cameraX, clock);
        if (goatEntrance != null) scene.drawIdleHero(g, cameraX, clock);
        else if (dyingTime >= 0) scene.drawDeath(g, cameraX, dyingTime, deathX, deathY, DEATH_SECONDS);
        else scene.drawHero(g, cameraX, clock);
        for (Shot s : shots) s.render(g, cameraX);
        for (Effect fx : effects) fx.render(g, cameraX);
        scene.drawAtmosphere(g, cameraX);
        if (goatEntrance != null) goatEntrance.draw(g, cameraX);

        hud.drawStatus(g, cameraX, clock, coinsTotal(), respawns(), deaths);
        if (expelled) {
            hud.drawExpelled(g, expelClock, clock, withdrawal(), respawns(), deathProgress(), farmShown, expelIndex);
        } else {
            hud.drawBanner(g);
            if (dyingTime >= 0) {
                hud.drawDeathProgress(g, dyingTime, deathProgress(), deathBossDone >= 0, respawns() - deaths, withdrawal());
            }
        }
        if (pauseMenu.isOpen()) pauseMenu.draw(g, keyNames, clock);
        if (completed && goatEntrance == null && dyingTime < 0) Art.draw(g, "level-hud/complete", 0, 0);
        hud.drawDiagnostics(g, cameraX, shots.size(), entities.size());
    }

    @Override
    public void setDarkness(double amount, double lightX, double lightY) {
        scene.setDarkness(amount, lightX, lightY);
    }

    private double deathProgress() {
        double end = level.arenaRight > 0 ? level.arenaRight : level.width;
        return deathBossDone >= 0 ? deathBossDone : Math.max(0, Math.min(1, deathX / end));
    }

    void teleport(double x) {
        hero.respawn(x);
        lockLeft = Double.NaN;
        cameraX = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD + hero.facing() * 40);
    }

    int deaths() { return deaths; }
    boolean expelledNow() { return expelled; }
    boolean walkingOut() { return walkingOut; }
    boolean cameraLocked() { return !Double.isNaN(lockLeft); }
}
