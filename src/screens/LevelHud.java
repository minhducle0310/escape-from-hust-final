import java.awt.AlphaComposite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

// On-screen status, feedback animations, and the end-of-attempt overlays.
final class LevelHud {
    static final int PANEL_HEIGHT = 44;
    static final int HEART_PITCH = 26;
    static final int CARD_PITCH = 20, CARD_WIDTH = 16, CARD_HEIGHT = 28;
    static final int SLOT_WIDTH = 38, SLOT_HEIGHT = 30;
    private static final double LUCK_POPUP_SECONDS = 1.1;
    private static final int LUCK_POPUP_FPS = 60;
    private static final class LuckPopup {
        final String asset;
        final double x, y;
        double age;

        LuckPopup(Hero.Luck luck, double x, double y) {
            this.asset = switch (luck) {
                case TRUNG_TU -> "luck-popup/trung-tu-";
                case LECH_TU -> "luck-popup/lech-tu-";
                default -> "luck-popup/ngu-quen-";
            };
            this.x = x;
            this.y = y;
        }
    }
    private final List<LuckPopup> luckPopups = new ArrayList<>();
    private final Level level;
    private final Hero hero;
    private final Font hudFont;
    private final Supplier<Double> fps;
    private boolean debug;
    private String toastAsset = "";
    private double toastTime;
    private double weaponBanner;
    private String bannerAsset = "";
    private double bannerTime;
    private double bannerLength = 1;

    LevelHud(Level level, Hero hero, Font hudFont, Supplier<Double> fps) {
        this.level = level;
        this.hero = hero;
        this.hudFont = hudFont;
        this.fps = fps;
    }

    void updateTimers(double dt) {
        toastTime = Math.max(0, toastTime - dt);
        weaponBanner = Math.max(0, weaponBanner - dt);
        bannerTime = Math.max(0, bannerTime - dt);
    }

    void showToast(String text) {
        toastAsset = "toast/" + Art.slug(text);
        toastTime = 2.4;
    }

    void showWeapon() {
        weaponBanner = 1.2;
    }

    void showBanner(String text, double seconds) {
        bannerAsset = "banner/" + Art.slug(text);
        bannerTime = seconds;
        bannerLength = seconds;
    }

    void showLuck(Hero.Luck luck) {
        luckPopups.add(new LuckPopup(luck, hero.x, hero.y - 110));
    }

    void updateLuck(double dt) {
        for (LuckPopup popup : luckPopups) popup.age += dt;
        luckPopups.removeIf(popup -> popup.age > LUCK_POPUP_SECONDS);
    }

    void toggleDebug() {
        debug = !debug;
    }

    void drawStatus(Graphics2D g, double cameraX, double clock, int coins, int warnings, int deaths) {
        drawEquipmentHud(g, clock);
        if (!level.coins.isEmpty()) {
            Art.draw(g, "level-hud/coins-" + coins + "-" + level.coins.size(), 14, 14);
        }
        if (!level.practice && warnings > 0) {
            String credits = hero.loadout().passive() == Passive.NAM_DAU ? "-credits" : "";
            Art.draw(g, "level-hud/warnings-" + warnings + "-" + Math.min(warnings, deaths) + credits, 14, 46);
        }
        Level.Zone zone = level.zoneAt(hero.x);
        if (zone != null) {
            Art.draw(g, "level-hud/zone-" + Art.slug(zone.name()), Screen.WIDTH - 14, 14);
        }
        if (toastTime > 0) {
            Art.drawScaled(g, toastAsset, Screen.WIDTH / 2.0, 64, 1, (float) Math.min(1, toastTime * 2));
        }
        drawLuckPopups(g, cameraX);
    }

    void drawDiagnostics(Graphics2D g, double cameraX, int shots, int entities) {
        if (!debug) return;
        g.setFont(hudFont);
        String fpsText = Math.round(fps.get()) + " FPS";
        outlined(g, fpsText, Screen.WIDTH - 20 - g.getFontMetrics().stringWidth(fpsText), 54);
        outlined(g, String.format("x=%.0f  cam=%.0f  shots=%d  ents=%d",
            hero.x, cameraX, shots, entities), 16, 88);
    }

    static int cardsOffset(int maxHealth) {
        return 16 + HEART_PITCH * (maxHealth > 8 ? 3 : maxHealth);
    }

    static int slotOffset(int maxHealth, int maxCards) {
        return cardsOffset(maxHealth) + maxCards * CARD_PITCH + 6;
    }

    private void drawEquipmentHud(Graphics2D g, double clock) {
        int x = 14, y = Screen.HEIGHT - PANEL_HEIGHT - 10;
        int maxHealth = hero.maxHealth(), maxCards = hero.maxCards();
        String hud = maxHealth > 8 ? "level-dev-hud/" : "level-hud/";
        Art.draw(g, hud + "equipment-" + maxHealth + "-" + hero.health() + "-" + maxCards, x, y);
        int cardsX = x + cardsOffset(maxHealth);
        double cards = hero.cards();
        int charge = (int) Math.round(CARD_HEIGHT * cards);
        Art.draw(g, "level-cards/cards-" + maxCards + "-" + charge, cardsX, y + (PANEL_HEIGHT - CARD_HEIGHT) / 2);
        if (cards >= hero.poweredCost() && (int) (clock * 4) % 2 == 0) {
            int w = hero.poweredCost() * CARD_PITCH - (CARD_PITCH - CARD_WIDTH);
            Art.drawSized(g, "study-hud/charge", cardsX, y + PANEL_HEIGHT - 7, w, 2);
        }
        int wx = x + slotOffset(maxHealth, maxCards);
        String weapon = hero.weapon().name().toLowerCase(java.util.Locale.ROOT);
        Art.draw(g, "level-hud/weapon-" + weapon, wx, y + (PANEL_HEIGHT - SLOT_HEIGHT) / 2);
        if (weaponBanner > 0) {
            Art.draw(g, "level-hud/weapon-label-" + weapon, wx + 52, y + 29);
        }
    }

    void drawDeathProgress(Graphics2D g, double dyingTime, double done, boolean bossFight, int respawnsLeft, boolean withdrawal) {
        int w = 560, x = Screen.WIDTH / 2 - w / 2, y = 290;
        Art.draw(g, "level-hud/progress-track", x - 6, y - 6);
        Art.drawSized(g, "study-hud/charge", x, y, (int) (w * Math.min(done, dyingTime / 0.8 * done)), 18);
        Art.draw(g, "level-hud/progress-marks-" + (bossFight ? "boss" : Art.slug(level.name)), x, y);
        if (!bossFight) {
            int hx = x + (int) (w * done);
            Art.draw(g, "hud/progress-marker", hx - 8, y - 2);
        }
        Art.draw(g, "level-hud/progress-" + Math.round(done * 100), Screen.WIDTH / 2.0, y + 44);
        if (bossFight || level.practice || respawnsLeft < 0) return;
        String note = respawnsLeft == 0 ? (withdrawal ? "withdrawal" : "expulsion") : "respawns-" + respawnsLeft;
        Art.draw(g, "level-hud/" + note, Screen.WIDTH / 2.0, y + 80);
    }

    private void drawLuckPopups(Graphics2D g, double cameraX) {
        for (LuckPopup popup : luckPopups) {
            int frame = (int) Math.round(popup.age * LUCK_POPUP_FPS);
            Art.draw(g, popup.asset + frame, popup.x - cameraX, popup.y);
        }
    }

    void drawExpelled(Graphics2D g, double expelClock, double clock, boolean letter, int respawns, double progress, boolean farmShown, int expelIndex) {
        double t = Math.min(1, expelClock / 0.4);
        Ui.dim(g, (float) (0.6 * t));
        Graphics2D p = (Graphics2D) g.create();
        p.translate(Screen.WIDTH / 2.0, 250 + (1 - t) * 300);
        p.rotate(-0.02);
        String paper = letter ? "paper/withdrawal"
            : level.theme == Level.Theme.GOAT_OFFICE ? "goat-scene/decree"
            : "paper/expulsion-sinh-vien-da-nhan-du-" + respawns + "-lan-canh-cao";
        Art.draw(p, paper, 0, 0);
        Art.draw(p, "level-hud/paper-progress-" + Math.round(progress * 100), 0, -34);
        // Stamp lands a moment after the paper.
        double s = Math.max(0, Math.min(1, (expelClock - 0.4) / 0.2));
        if (letter && s > 0) {
            // The student's signature, scribbled in.
            int n = (int) (s * 12);
            Art.draw(p, "level-hud/signature-" + n, 40, 40);
        }
        if (!letter && s > 0) {
            // The stamp swoops down from large to its size, fading in.
            Graphics2D st = (Graphics2D) p.create();
            st.translate(95, 22);
            st.rotate(-0.25);
            double k = 1 + (1 - s) * 1.2;
            st.scale(k, k);
            st.setComposite(AlphaComposite.SrcOver.derive((float) s));
            Art.draw(st, "paper/stamp", 0, 0);
            st.dispose();
        }
        p.dispose();
        if (expelClock >= 0.8) {
            String action = letter && !farmShown ? "sign" : "choice-" + expelIndex;
            Art.draw(g, "level-hud/expel-" + action + (Ui.blink(clock) ? "-on" : ""), Screen.WIDTH / 2, 364);
        }
    }

    void drawBanner(Graphics2D g) {
        if (bannerTime <= 0) return;
        int fade = Math.min(8, (int) Math.ceil(bannerTime * 24));
        double progress = (1 - bannerTime / bannerLength) / 0.12;
        int entrance = (int) Math.round(Math.min(1, progress) * 8);
        String frame = fade < 8 ? "-out-" + fade : "-in-" + entrance;
        Art.draw(g, bannerAsset + frame, Screen.WIDTH / 2.0, 200);
    }

    private void outlined(Graphics2D g, String text, int x, int y) {
        LevelText.outlinedAt(g, text, x, y, 0xFFFFFF, 0x14161C);
    }
}
