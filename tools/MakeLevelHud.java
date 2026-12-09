import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import javax.imageio.ImageIO;

// From the project root: compile with src, then run MakeLevelHud to rebuild the HUD PNG.
public final class MakeLevelHud {
    private static final int WHITE = 0xFFFFFF, INK = 0x14161C;
    private static final Graphics2D METRICS = graphics(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB));
    private record Sprite(BufferedImage image, int ox, int oy) {}
    private final Map<String, Sprite> sprites = new LinkedHashMap<>();

    public static void main(String[] args) throws Exception {
        Fonts.init(new GameAssets());
        var hud = new MakeLevelHud();
        var levels = List.of(Level1.build(), TutorialLevel.build(), GoatRoom.build());
        hud.equipment();
        hud.status(levels);
        hud.progress(levels);
        hud.controls();
        hud.pause();
        hud.write();
        METRICS.dispose();
    }

    private void equipment() {
        for (Passive p : Passive.values()) {
            for (int maxHealth : new int[]{p.maxHealth(), Hero.DEV_HEALTH}) {
                for (int health = 0; health <= maxHealth; health++) {
                    int hp = health, cards = p.maxCards();
                    boolean dev = maxHealth == Hero.DEV_HEALTH;
                    int width = LevelHud.slotOffset(maxHealth, cards) + LevelHud.SLOT_WIDTH + 10;
                    String sheet = dev ? "level-dev-hud" : "level-hud";
                    add(sheet, "equipment-" + maxHealth + "-" + hp + "-" + cards, width, LevelHud.PANEL_HEIGHT, 0, 0, g -> {
                        Art.stretch(g, "study-hud/plate", 0, 0, width, LevelHud.PANEL_HEIGHT, 10);
                        if (dev) {
                            Art.draw(g, "study-hud/heart", 10, 12);
                            paperText(g, hp + "/" + maxHealth, 38, 27);
                        } else {
                            for (int i = 0; i < maxHealth; i++) {
                                Art.draw(g, i < hp ? "study-hud/heart" : "study-hud/heart-empty",
                                    10 + LevelHud.HEART_PITCH * i, 12);
                            }
                        }
                    });
                }
            }
        }
        BufferedImage full = Art.get("study-hud/card-full");
        int pitch = LevelHud.CARD_PITCH, cardWidth = LevelHud.CARD_WIDTH, cardHeight = LevelHud.CARD_HEIGHT;
        for (int count : new int[]{5, 6}) {
            for (int charge = 0; charge <= count * cardHeight; charge++) {
                int amount = charge;
                add("level-cards", "cards-" + count + "-" + amount, (count - 1) * pitch + cardWidth, cardHeight, 0, 0, g -> {
                    for (int i = 0; i < count; i++) {
                        int x = i * pitch, top = cardHeight - Math.max(0, Math.min(cardHeight, amount - i * cardHeight));
                        Art.draw(g, "study-hud/card-empty", x, 0);
                        g.drawImage(full, x, top, x + cardWidth, cardHeight, 0, top, cardWidth, cardHeight, null);
                    }
                });
            }
        }
        for (Weapon w : Weapon.values()) {
            String tag = w.name().toLowerCase(Locale.ROOT);
            add("weapon-" + tag, LevelHud.SLOT_WIDTH, LevelHud.SLOT_HEIGHT, 0, 0, g -> {
                Art.draw(g, "study-hud/weapon-slot", 0, 0);
                g.translate(LevelHud.SLOT_WIDTH / 2.0, LevelHud.SLOT_HEIGHT / 2.0);
                g.scale(0.75, 0.75);
                Glyphs.draw(g, w.glyph, 0, 0, 4, w.core, w.glow);
            });
            label("weapon-label-" + tag, w.displayName + " · chiêu: " + w.specialName, Fonts.f24, WHITE, INK, 0);
        }
    }

    private void status(List<Level> levels) {
        for (Level level : levels) {
            int total = level.coins.size();
            for (int i = 0; i <= total && total > 0; i++) {
                String text = i + "/" + total;
                int w = 37 + width(Fonts.f12, text);
                add("coins-" + i + "-" + total, w, 26, 0, 0, g -> {
                    Art.stretch(g, "study-hud/tag", 0, 0, w, 26, 6);
                    Art.draw(g, "hud/coin", 8, 4);
                    paperText(g, text, 29, 17);
                });
            }
            for (Level.Zone zone : level.zones) {
                int w = width(Fonts.f12, zone.name()) + 22;
                add("zone-" + Art.slug(zone.name()), w, 26, w, 0, g -> {
                    Art.stretch(g, "study-hud/tag", 0, 0, w, 26, 6);
                    paperText(g, zone.name(), 11, 17);
                });
            }
        }
        for (Passive p : Passive.values()) {
            int total = p.respawns();
            boolean credits = p == Passive.NAM_DAU;
            for (int i = 0; i <= total; i++) {
                int used = i;
                int w = 72 + total * 20;
                add("warnings-" + total + "-" + used + (credits ? "-credits" : ""), w, 26, 0, 0, g -> {
                    Art.stretch(g, "study-hud/tag", 0, 0, w, 26, 6);
                    paperText(g, "Cảnh cáo", 9, 17);
                    for (int j = 0; j < total; j++) {
                        Art.drawSized(g, "hud/warning-" + (j == 0 && credits ? "credits-" : "") + (j < used ? "given" : "empty"),
                            65 + j * 20, 3, 16, 20);
                    }
                });
            }
        }
        add("complete", Screen.WIDTH, Screen.HEIGHT, 0, 0, g -> {
            Ui.dim(g, 150f / 255);
            LevelText.outlined(g, "ĐÃ THOÁT KHỎI HUST!", Fonts.f36, Screen.WIDTH / 2.0, 230, CampusArt.HUST_YELLOW, INK);
        });
    }

    private static void paperText(Graphics2D g, String text, int x, int baseline) {
        g.setFont(Fonts.f12);
        g.setColor(new Color(INK));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.drawString(text, x, baseline);
    }

    private void progress(List<Level> levels) {
        add("progress-track", 572, 30, 0, 0, g -> Art.stretch(g, "study-hud/track", 0, 0, 572, 30, 8));
        add("progress-marks-boss", 580, 36, 0, 14, g -> Art.draw(g, "level-ui/death-tick", 278, 10));
        for (Level level : levels) {
            add("progress-marks-" + Art.slug(level.name), 580, 36, 0, 14, g -> {
                double end = level.arenaRight > 0 ? level.arenaRight : level.width;
                for (Level.Checkpoint cp : level.checkpoints) {
                    Art.draw(g, "level-ui/death-tick", (int) (560 * Math.min(1, cp.x() / end)) - 2, 10);
                }
                Art.draw(g, "hud/progress-boss", 550, 0);
            });
        }
        for (int i = 0; i <= 100; i++) {
            centered("progress-" + i, i + "% chặng đường", Fonts.f24, WHITE, INK);
            centered("paper-progress-" + i, "Đã đi được " + i + "% chặng đường.", Fonts.f12, 0x2A2D33, 0xFBF8EE);
        }
        centered("expulsion", "Bị cảnh cáo lần nữa là ĐUỔI HỌC!", Fonts.f24, 0xFF6A6A, INK);
        centered("withdrawal", "Thua lần nữa là phải THÔI HỌC!", Fonts.f24, 0xFF6A6A, INK);
        for (int i = 1; i <= Passive.NAM_DAU.respawns(); i++) {
            centered("respawns-" + i, "Còn " + i + " lần hồi sinh", Fonts.f24, CampusArt.HUST_YELLOW, INK);
        }
        for (int i = 0; i <= 12; i++) {
            int frame = i == 8 ? 7 : i;
            add("signature-" + i, 114, 56, 0, 43, g -> {
                Art.draw(g, "paper/signature-" + frame, 0, 43);
                LevelText.outlined(g, "Người làm đơn", Fonts.f12, 55, 17, 0x2A2D33, 0xFBF8EE);
            });
        }
        menu("sign", new String[]{"Ký đơn, về quê..."}, 0);
        String[] actions = {"Thi lại từ đầu", "Về menu"};
        for (int i = 0; i < actions.length; i++) menu("choice-" + i, actions, i);
    }

    private void menu(String name, String[] actions, int selected) {
        for (boolean lit : new boolean[]{false, true}) {
            add("expel-" + name + (lit ? "-on" : ""), 384, 38 * actions.length, 192, 22,
                g -> Ui.menu(g, actions, selected, 192, 22, 38, lit ? 0 : Math.PI / 4));
        }
    }

    private void controls() throws IllegalAccessException {
        var keys = new TreeSet<>(List.of("↑↓"));
        for (var field : KeyEvent.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getName().startsWith("VK_")) {
                keys.add(Ui.keyName(field.getInt(null)));
            }
        }
        for (String key : keys) {
            int half = Math.max(15, width(Fonts.f24, key) / 2 + 6);
            int keyWidth = Math.max(26, width(Fonts.f12, key) + 14);
            add("level-keys", "key-" + Art.slug(key), keyWidth, 26, 0, 0, g -> {
                Art.stretch(g, "level-ui/keycap", 0, 0, keyWidth, 26, 3);
                g.setFont(Fonts.f12);
                LevelText.plain(g, key, 7, 16, Ui.INK);
            });
            for (String state : new String[]{"white", "pink"}) {
                add("level-parry", "parry-" + Art.slug(key) + "-" + state, half * 2, 30, half, 0, g -> {
                    Art.stretch(g, "level-ui/parry-" + state, 0, 0, half * 2, 30, 2);
                    g.setFont(Fonts.f24);
                    LevelText.plain(g, key, half - width(Fonts.f24, key) / 2, 24, 0x8E1F55);
                });
            }
        }
    }

    private void pause() {
        add("level-pause", "keys", 520, 400, 0, 0, g -> {
            Ui.board(g, 10, 10, 500, 380);
            LevelText.outlined(g, "BẢNG PHÍM", Fonts.f24, 260, 38, Ui.GOLD, Ui.INK);
            int baseline = 88;
            g.setFont(Fonts.f24);
            for (Ui.ControlLabel row : Ui.REBINDABLE_CONTROLS) {
                LevelText.plain(g, row.text(), 180, baseline, Ui.CHALK);
                baseline += 26;
            }
            LevelText.plain(g, PauseMenu.PAUSE_KEY.text(), 180, baseline, Ui.CHALK);
        });
        for (int i = 0; i < PauseMenu.ITEMS.length; i++) {
            int selected = i;
            for (boolean lit : new boolean[]{false, true}) {
                add("level-pause", "menu-" + selected + (lit ? "-on" : ""), 384, 280, 192, 0, g -> {
                    Ui.board(g, 42, 10, 300, 260);
                    LevelText.outlined(g, "TẠM DỪNG", Fonts.f24, 192, 40, Ui.GOLD, Ui.INK);
                    Ui.menu(g, PauseMenu.ITEMS, selected, 192, 110, 44, lit ? 0 : Math.PI / 4);
                });
            }
        }
    }

    private void centered(String id, String text, Font font, int color, int outline) {
        label(id, text, font, color, outline, width(font, text) / 2);
    }

    private void label(String id, String text, Font font, int color, int outline, int anchor) {
        int baseline = font.getSize() + 4;
        int relativeBaseline = id.startsWith("weapon-label-") ? 0
            : (int) Math.round(font.getSize() * 0.35);
        add(id, width(font, text) + 8, baseline + 12, anchor + 4, baseline - relativeBaseline, g -> {
            g.setFont(font);
            LevelText.outlinedAt(g, text, 4, baseline, color, outline);
        });
    }

    private static int width(Font font, String text) {
        return METRICS.getFontMetrics(font).stringWidth(text);
    }

    private void add(String name, int w, int h, int ox, int oy, Consumer<Graphics2D> paint) {
        add("level-hud", name, w, h, ox, oy, paint);
    }

    private void add(String sheet, String name, int w, int h, int ox, int oy, Consumer<Graphics2D> paint) {
        String id = sheet + "/" + name;
        if (sprites.containsKey(id)) return;
        var image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(image);
        paint.accept(g);
        g.dispose();
        sprites.put(id, new Sprite(image, ox, oy));
    }

    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }

    private void write() throws Exception {
        for (String sheet : List.of("level-hud", "level-dev-hud", "level-cards", "level-parry", "level-keys", "level-pause")) {
            var entries = sprites.entrySet().stream().filter(e -> e.getKey().startsWith(sheet + "/"))
                .sorted(java.util.Comparator.<Map.Entry<String, Sprite>>comparingInt(e -> e.getValue().image().getHeight())
                    .thenComparingInt(e -> e.getValue().image().getWidth()).reversed())
                .toList();
            writeSheet(sheet, entries);
        }
    }

    private static void writeSheet(String name, List<Map.Entry<String, Sprite>> entries) throws Exception {
        int width = 2048, x = 0, y = 0, rowHeight = 0;
        var index = new ArrayList<String>();
        var positions = new ArrayList<java.awt.Point>();
        for (var entry : entries) {
            Sprite sprite = entry.getValue();
            int w = sprite.image().getWidth(), h = sprite.image().getHeight();
            if (x + w > width) { x = 0; y += rowHeight; rowHeight = 0; }
            positions.add(new java.awt.Point(x, y));
            index.add(entry.getKey() + " " + x + " " + y + " " + w + " " + h + " " + sprite.ox() + " " + sprite.oy());
            x += w;
            rowHeight = Math.max(rowHeight, h);
        }
        var sheet = new BufferedImage(width, y + rowHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(sheet);
        int i = 0;
        for (var entry : entries) {
            var position = positions.get(i++);
            g.drawImage(entry.getValue().image(), position.x, position.y, null);
        }
        g.dispose();
        ImageIO.write(sheet, "png", Path.of("assets/art/" + name + ".png").toFile());
        Files.write(Path.of("assets/art/" + name + ".txt"), index);
        System.out.println(name + ": " + index.size() + " sprites.");
    }
}
