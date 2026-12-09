import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;

// World artwork and animations in camera space.
final class LevelScene {
    private static final double HERO_SCALE = RunAim.SCALE;
    private static final double HERO_FLOOR_Y = RunAim.FLOOR;
    private static final double HERO_BODY_CENTER_Y = 63.5;

    private final GameAssets assets;
    private final Level level;
    private final Hero hero;
    private final CampusArt.Layers art;
    private final Font hudFont;
    private final Font hudBigFont;
    private final LevelLighting lighting = new LevelLighting();
    private BufferedImage world;
    private double darkness, darkLightX, darkLightY;

    LevelScene(GameAssets assets, Level level, Hero hero) {
        this.assets = assets;
        this.level = level;
        this.hero = hero;
        this.art = CampusArt.layers(level.theme);
        hudFont = assets.pixelFont.deriveFont(12f);
        hudBigFont = assets.pixelFont.deriveFont(24f);
    }

    void setDarkness(double amount, double lightX, double lightY) {
        darkness = amount;
        darkLightX = lightX;
        darkLightY = lightY;
    }

    void drawBackdrop(Graphics2D g, double cameraX, double clock) {
        if (world == null) {
            world = new BufferedImage(Screen.WIDTH / CampusArt.PX + 2, CampusArt.H, BufferedImage.TYPE_INT_RGB);
        }
        double nearArt = cameraX / CampusArt.PX;
        int nearBase = (int) Math.floor(nearArt);
        Graphics2D w = world.createGraphics();
        w.drawImage(art.sky(), 0, 0, null);
        w.drawImage(art.sky(), art.sky().getWidth(), 0, null);
        // Clouds drift slowly and wrap around their strip.
        double cloudSpan = art.clouds().getWidth() - world.getWidth();
        blit(w, art.clouds(), ((cameraX * CampusArt.CLOUD_FACTOR + clock * 4) / CampusArt.PX) % cloudSpan);
        double farFactor = level.theme == Level.Theme.LECTURE_HALL ? CampusArt.FAR_FACTOR + 0.13 : CampusArt.FAR_FACTOR;
        double midFactor = level.theme == Level.Theme.LECTURE_HALL ? CampusArt.MID_FACTOR + 0.2 : CampusArt.MID_FACTOR;
        blit(w, art.far(), cameraX * farFactor / CampusArt.PX);
        blit(w, art.mid(), cameraX * midFactor / CampusArt.PX);
        w.drawImage(art.near(), -nearBase, 0, null);
        w.dispose();
        AffineTransform t = new AffineTransform();
        double renderScale = g.getTransform().getScaleX();
        t.translate(-Math.round((nearArt - nearBase) * CampusArt.PX * renderScale) / renderScale, 0);
        t.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(world, t, null);
    }

    void drawAtmosphere(Graphics2D g, double cameraX) {
        drawForeground(g, cameraX);
        lighting.draw(g, darkness, hero.x - cameraX, hero.bodyCenterY(), darkLightX - cameraX, darkLightY);
    }

    private static void blit(Graphics2D w, BufferedImage layer, double artOffset) {
        w.drawImage(layer, -(int) Math.round(artOffset), 0, null);
    }

    private void drawForeground(Graphics2D g, double cameraX) {
        double left = cameraX * CampusArt.FOREGROUND_FACTOR / CampusArt.PX;
        BufferedImage fg = art.foreground();
        boolean visible = false;
        for (double x : level.foreground) {
            double bx = ((x - Screen.WIDTH / 2.0) * CampusArt.FOREGROUND_FACTOR + Screen.WIDTH / 2.0) / CampusArt.PX;
            if (bx > left - 120 && bx < left + Screen.WIDTH / CampusArt.PX + 120) visible = true;
        }
        if (!visible) return;
        int x0 = Math.max(0, (int) Math.floor(left));
        int x1 = Math.min(fg.getWidth(), x0 + Screen.WIDTH / CampusArt.PX + 2);
        int top = CampusArt.H - 90;
        BufferedImage strip = fg.getSubimage(x0, top, x1 - x0, CampusArt.H - top);
        AffineTransform t = new AffineTransform();
        t.translate(-Math.round((left - x0) * CampusArt.PX * 2) / 2.0, top * CampusArt.PX);
        t.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(strip, t, null);
    }

    void drawParryHints(Graphics2D g, List<Entity> entities, double cameraX, double clock) {
        if (!level.practice) return;
        String key = Controls.key(Controls.Action.JUMP);
        String state = (int) (clock * 5) % 2 == 0 ? "white" : "pink";
        String hint = "level-parry/parry-" + Art.slug(key) + "-" + state;
        boolean baked = Art.hasSprite(hint);
        for (Entity e : entities) {
            if (!e.parryable || e.dead || Math.abs(e.x - hero.x) > 170) continue;
            int cx = (int) Math.round(e.x - cameraX), top = (int) Math.round(e.y) - 58;
            if (baked) {
                Art.draw(g, hint, cx, top - 1);
            } else {
                g.setFont(hudBigFont);
                int width = g.getFontMetrics().stringWidth(key);
                int half = Math.max(15, width / 2 + 6);
                Art.stretch(g, "level-ui/parry-" + state, cx - half, top - 1, half * 2, 30, 2);
                LevelText.plain(g, key, cx - width / 2, top + 23, 0x8E1F55);
            }
        }
    }

    void drawCheckpoints(Graphics2D g, double cameraX, int checkpointsReached) {
        g.setFont(hudFont);
        for (int i = 0; i < level.checkpoints.size(); i++) {
            Level.Checkpoint cp = level.checkpoints.get(i);
            double x = cp.x() - cameraX;
            if (x < -80 || x > Screen.WIDTH + 80) continue;
            boolean on = i < checkpointsReached;
            int bx = (int) Math.round(x) / 2 * 2, top = (int) Level.GROUND_Y - 96;
            int number = i + 1;
            Art.draw(g, "sign/checkpoint-" + number + (on ? "-on" : ""), bx, top);
        }
    }

    void drawPositivePoints(Graphics2D g, double cameraX, double clock, List<Double> positivePoints, Set<Double> claimedPoints) {
        g.setFont(hudFont);
        for (double px : positivePoints) {
            double x = px - cameraX;
            if (x < -90 || x > Screen.WIDTH + 90) continue;
            int bx = (int) Math.round(x) / 2 * 2, top = (int) Level.GROUND_Y - 104;
            Art.draw(g, "sign/positive-point", bx, top);
            int sy = top - 14 + (int) Math.round(Math.sin(clock * 3) * 3);
            if (!claimedPoints.contains(px)) {
                // Unclaimed: a bobbing heart says "touch me for +1".
                heart(g, bx - 13, sy - 22, (int) (clock * 3) % 2 == 0 ? CampusArt.HUST_RED : 0xFF7A86);
            } else {
                // Claimed: a little star.
                Art.draw(g, "sign/positive-point-star", bx, sy);
            }
        }
    }

    void drawCoins(Graphics2D g, double cameraX, double clock, IntPredicate visible) {
        for (int i = 0; i < level.coins.size(); i++) {
            Level.Coin coin = level.coins.get(i);
            if (!visible.test(i)) continue;
            double x = coin.x() - cameraX;
            if (x < -30 || x > Screen.WIDTH + 30) continue;
            double y = coin.y() + Math.sin(clock * 3 + coin.x()) * 4;
            double spin = Math.abs(Math.cos(clock * 2.5 + coin.x() * 0.01));
            int rx = (int) Math.max(2, Math.round(12 * spin)) / 2 * 2;
            boolean front = spin > 0.45;
            // Spinning: one picture per width of the coin.
            Art.draw(g, "coin-" + rx + (front ? "-front" : ""), (int) x, (int) y);
        }
    }

    void drawDeath(Graphics2D g, double cameraX, double t, double deathX, double deathY, double duration) {
        Composite old = g.getComposite();
        GameAssets.HeroFrame body = assets.heroFrame(0, 7);
        if (body != null && t < 0.7 && (int) (t * 14) % 2 == 0) {
            g.setComposite(AlphaComposite.SrcOver.derive((float) (1 - t / 0.7)));
            drawFrame(g, body.image(), deathX - cameraX, deathY, HERO_FLOOR_Y, hero.facing());
        }
        GameAssets.HeroFrame pose = assets.heroFrame(1, 4);
        if (pose != null && t > 0.2) {
            double rise = (t - 0.2) * 120;
            double gx = deathX + Math.sin((t - 0.2) * 4) * 16;
            double gy = deathY - rise;
            float alpha = (float) (Math.min(0.85, (t - 0.2) * 3) * Math.min(1, (duration - t) * 1.5));
            g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, alpha)));
            drawFrame(g, Art.get("hero/ghost"), gx - cameraX, gy, HERO_FLOOR_Y, hero.facing());
            // Halo.
            int hx = (int) Math.round(gx - cameraX), hy = (int) Math.round(gy - 104);
            Art.draw(g, "death-halo", hx, hy);
        }
        g.setComposite(old);
    }

    private void drawFrame(Graphics2D g, BufferedImage image, double x, double feetY, double anchorY, int facing) {
        AffineTransform t = new AffineTransform();
        t.translate(Math.round(x * 2) / 2.0, Math.round(feetY * 2) / 2.0);
        t.scale(facing * HERO_SCALE, HERO_SCALE);
        t.translate(-GameAssets.HERO_CELL_WIDTH / 2.0, -anchorY);
        g.drawImage(image, t, null);
    }

    void drawIdleHero(Graphics2D g, double cameraX, double clock) {
        GameAssets.HeroFrame frame = assets.heroFrame(1, 4 + (int) (clock * 6.5) % 4);
        if (frame != null) drawFrame(g, frame.image(), hero.x - cameraX, hero.y, HERO_FLOOR_Y, hero.facing());
    }

    void drawHero(Graphics2D g, double cameraX, double clock) {
        if (hero.invulnerable() && !hero.usingSpecial() && ((int) (hero.invulnerableTime() * 12)) % 2 == 0) return;
        int[] cell = heroCell(clock);
        boolean airborne = !hero.grounded() && cell[0] == 8;
        boolean movingShot = hero.shootingPose() && !hero.dashing() && !hero.usingSpecial() && !hero.ducking()
            && (hero.running() || airborne);
        GameAssets.HeroFrame frame;
        boolean raisedAim = hero.aimsAboveGround() && (hero.shootingPose() || hero.locked());
        GameAssets.AimPose lowerAim = hero.lowerAimPose();
        if (lowerAim != null) {
            frame = lowerAim.frame();
        } else if (raisedAim) {
            frame = assets.raisedAimFrame(hero.raisedAimColumn(), hero.aimX() == 0, hero.recoilCel());
        } else if (movingShot && hero.running()) {
            frame = assets.sideRunFrame(cell[1]);
        } else if (movingShot) {
            int[] torso = aimTorso();
            frame = assets.shootingFrame(8, 2, torso[0], torso[1]);
        } else {
            frame = assets.heroFrame(cell[0], cell[1]);
        }
        if (frame == null) return;
        double anchorY = hero.grounded() || hero.dashing() || hero.usingSpecial()
            ? HERO_FLOOR_Y
            : (frame.top() + frame.bottom()) / 2.0 + (HERO_FLOOR_Y - HERO_BODY_CENTER_Y);
        AffineTransform t = new AffineTransform();
        if (lowerAim != null) anchorY = lowerAim.anchorY();
        t.translate(Math.round((hero.x - cameraX) * 2) / 2.0, Math.round(hero.y * 2) / 2.0);
        t.scale(hero.facing() * HERO_SCALE, HERO_SCALE);
        t.translate(-GameAssets.HERO_CELL_WIDTH / 2.0, -anchorY);
        g.drawImage(frame.image(), t, null);
        if (movingShot || raisedAim || lowerAim != null) {
            drawMuzzleFlash(g, cameraX);
        }
        if (hero.locked()) {
            // Aim marker while standing locked.
            double ax = hero.muzzleX() + hero.aimX() * 46 - cameraX, ay = hero.muzzleY() + hero.aimY() * 46;
            Art.draw(g, "level-ui/aim-marker", (int) ax - 3, (int) ay - 3);
        }
    }

    private void drawMuzzleFlash(Graphics2D g, double cameraX) {
        if (hero.shootPoseTime() <= 0.18) return;
        double mx = hero.muzzleX() - cameraX, my = hero.muzzleY();
        // Turned to the aim in steps small enough that its tip moves at most a unit, full size or shrunk by recoil.
        int steps = Art.turnSteps(17), frame = Art.turnStep(Math.atan2(hero.aimY(), hero.aimX()), steps);
        boolean small = hero.recoilCel() != 0;
        Art.drawTurned(g, "hero/muzzle-flash" + (small ? "-small" : ""), steps, frame, mx, my);
    }

    // The shooting pose whose arm points the way the hero aims.
    private int[] aimTorso() {
        double up = hero.aimY();
        if (up < 0) return hero.aimX() == 0 ? new int[]{3, 1} : new int[]{6, 6};
        if (up > 0) return new int[]{7, 1};
        return new int[]{6, 3};
    }

    private int[] heroCell(double clock) {
        if (hero.usingSpecial()) return new int[]{6, 3};
        if (hero.dashing()) return new int[]{4, 1 + Math.min(3, (int) (hero.dashProgress() * 4))};
        double rise = hero.verticalSpeed();
        if (hero.parrying() || (hero.doubleJumpUsed() && !hero.grounded() && rise < -250)) {
            return new int[]{3, 2};   // tuck and spin
        }
        if (!hero.grounded()) return rise < -200 ? new int[]{8, 2} : new int[]{8, 3};
        if (hero.ducking()) return new int[]{0, 6};
        if (hero.running()) return new int[]{2, hero.runCel()};
        if (hero.shootingPose() || hero.locked()) {
            double up = hero.aimY();
            if (hero.aimX() == 0 && up < 0) return new int[]{3, 1};
            if (up < 0) return new int[]{6, 6};
            return new int[]{6, 3};
        }
        return new int[]{1, 4 + (int) (clock * 6.5) % 4};
    }

    private void heart(Graphics2D g, int x, int y, int rgb) {
        Art.draw(g, String.format("hud/heart-%06x", rgb), x, y);
    }
}
