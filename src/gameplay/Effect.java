import java.awt.Graphics2D;

// Short-lived visual feedback: hit sparks, explosions, parry flashes
final class Effect {
    enum Kind { HIT, SPARK_OFF, BOOM, BIG_BOOM, PARRY, CARD, SHATTER }

    final Kind kind;
    final double x;
    final double y;
    double age;

    Effect(Kind kind, double x, double y) {
        this.kind = kind;
        this.x = x;
        this.y = y;
    }

    double life() {
        return switch (kind) {
            case HIT, SPARK_OFF -> 0.16;
            case BOOM -> 0.35;
            case BIG_BOOM -> 0.5;
            case PARRY -> 0.4;
            case CARD -> 0.8;
            case SHATTER -> 0.6;
        };
    }

    boolean done() {
        return age >= life();
    }

    void render(Graphics2D g, double cameraX) {
        double t = Math.max(0, Math.min(1, age / life()));
        float fade = (float) (1 - t);
        int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
        switch (kind) {
            case HIT -> Art.drawScaled(g, "campus-fx/hit", cx, cy, 0.45 + t * 0.65, fade);
            case SPARK_OFF -> Art.drawScaled(g, "campus-fx/smoke", cx, cy, 0.4 + t * 0.6, fade);
            case BOOM, BIG_BOOM -> {
                // Twenty pictures from the first flash to the last.
                int frame = Math.min(20, (int) (t * 20));
                Art.draw(g, "effect/" + (kind == Kind.BOOM ? "boom-" : "big-boom-") + frame, cx, cy);
            }
            case PARRY -> Art.drawScaled(g, "campus-fx/parry", cx, cy, 0.35 + t * 1.15, fade);
            case SHATTER -> {
                // Shards fly out and fall, with a quick flash at the start.
                if (t < 0.25) {
                    int r = (int) (10 + t * 60);
                    Art.draw(g, "effect/shatter-flash-" + r, cx, cy);
                }
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI * 2 / 10 + i * 0.37;
                    double speed = 160 + (i * 53) % 120;
                    double sxp = cx + Math.cos(a) * speed * age;
                    double syp = cy + Math.sin(a) * speed * age + 900 * age * age;
                    Art.drawScaled(g, "campus-fx/scrap", sxp, syp, i % 3 == 0 ? 1 : 0.75, fade);
                }
            }
            case CARD -> {
                int dy = (int) (t * 30);
                Art.draw(g, "effect/card", cx, cy - dy);
            }
        }
    }
}
