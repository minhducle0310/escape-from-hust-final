import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Plays baked panel artwork with the original page, reveal and dialogue timing.
final class ComicScreen implements Screen {
    private record Panel(int x, int y, int w, int h, String art, String overlay, boolean caption, int bubbles) {}

    private static final double PANEL_DELAY = 0.45;
    private final App app;
    private final List<List<Panel>> pages = new ArrayList<>();
    private final Runnable onDone;
    private List<StoryFrames> clips = List.of();
    private int page;
    private double clock;
    private double pageClock;
    private boolean done;

    ComicScreen(App app, String story, Runnable onDone) {
        this.app = app;
        this.onDone = onDone;
        String path = "art/story/" + story + "/panels.txt";
        String manifest = Objects.requireNonNull(GameAssets.loadText(path), path);
        for (String row : manifest.lines().toList()) {
            if (row.isBlank()) continue;
            String[] f = row.split(" ");
            int pageIndex = Integer.parseInt(f[0]) - 1;
            if (pageIndex == pages.size()) pages.add(new ArrayList<>());
            pages.get(pageIndex).add(new Panel(Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                Integer.parseInt(f[3]), Integer.parseInt(f[4]), story + "/" + f[5], f[6],
                f[7].equals("1"), Integer.parseInt(f[8])));
        }
        loadPage();
    }

    private void loadPage() {
        clips = pages.get(page).stream().map(panel -> new StoryFrames(panel.art())).toList();
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        pageClock += dt;
        if (done) return;
        if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            finish();
        } else if (controls.confirm()) {
            double allShown = pages.get(page).size() * PANEL_DELAY;
            if (pageClock < allShown) {
                pageClock = allShown;
            } else if (page + 1 < pages.size()) {
                page++;
                pageClock = 0;
                loadPage();
                app.sound(Audio.Sfx.MENU_MOVE);
            } else {
                finish();
            }
        }
    }

    private void finish() {
        done = true;
        app.sound(Audio.Sfx.MENU_SELECT);
        onDone.run();
    }

    @Override
    public void render(Graphics2D g) {
        Art.draw(g, "comic/page", 0, 0);
        List<Panel> panels = pages.get(page);
        for (int i = 0; i < panels.size(); i++) {
            double t = pageClock - i * PANEL_DELAY;
            if (t < 0) break;
            drawPanel(g, panels.get(i), clips.get(i), t);
        }
        for (int i = 0; i < pages.size(); i++) {
            Art.fill(g, i == page ? 0xFF000000 | Ui.INK : 0xFFC9C0A8,
                Screen.WIDTH / 2 - pages.size() * 9 + i * 18, Screen.HEIGHT - 20, 10, 10);
        }
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("{JUMP}: tiếp   Esc: bỏ qua"), Fonts.f12,
                Screen.WIDTH - 90, Screen.HEIGHT - 14, 0x6A6558, 0xF3EEDF);
        }
    }

    private void drawPanel(Graphics2D g, Panel panel, StoryFrames clip, double t) {
        double pop = Math.min(1, t / 0.18);
        var old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) pop));
        int x = panel.x(), y = panel.y() + (int) ((1 - pop) * 14);
        Art.fill(g, 0x3C000000, x + 5, y + 5, panel.w(), panel.h());
        Art.fill(g, 0xFF000000 | Ui.INK, x - 4, y - 4, panel.w() + 8, panel.h() + 8);
        clip.draw(g, clock, x, y, CampusArt.PX);
        if (panel.caption()) Art.draw(g, panel.overlay() + "-caption", x, y);
        for (int i = 0; i < panel.bubbles() && t > 0.25 + i * 0.35; i++) {
            Art.draw(g, panel.overlay() + "-bubble" + (i + 1), x, y);
        }
        g.setComposite(old);
    }
}
