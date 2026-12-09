import java.util.ArrayList;
import java.util.List;

// The geometry and scenery of one side-scrolling level, in logical units
final class Level {
    static final double GROUND_Y = 470;
    static final double LOW_Y = GROUND_Y - 100;
    static final double HIGH_Y = GROUND_Y - 206;
    static final double FALL_Y = Screen.HEIGHT + 120;

    // Box kinds reach the ground and block the hero from the side; the rest are overhead ledges
    enum PlatformKind {
        PLANTER(true), BOOTH_ROOF(true), SHED_ROOF(false), WALKWAY_ROOF(false),
        BRANCH(false), DESK(true), BOOKSTACK(true), SHELF(false),
        BALCONY(false), AC_UNIT(false), PODIUM_ROOF(false), TEMPORARY(false);

        final boolean box;

        PlatformKind(boolean box) {
            this.box = box;
        }
    }

    // Which art set draws the level
    enum Theme { CAMPUS, LECTURE_HALL, GOAT_OFFICE }

    // One-way platform: solid from above, passable from below and by dropping down
    record Platform(double left, double right, double y, PlatformKind kind) {
        boolean under(double x, double halfWidth) {
            return x + halfWidth > left && x - halfWidth < right;
        }
    }

    record Span(double left, double right) {}

    record Zone(String name, double left, double right) {}

    record Checkpoint(double x, String label) {}

    record Coin(double x, double y) {}

    final String name;
    final double width;
    final double startX;
    final List<Span> ground = new ArrayList<>();
    final List<Platform> platforms = new ArrayList<>();
    final List<Zone> zones = new ArrayList<>();
    final List<Checkpoint> checkpoints = new ArrayList<>();
    final List<Coin> coins = new ArrayList<>();
    final List<Double> foreground = new ArrayList<>();
    Theme theme = Theme.CAMPUS;

    java.util.function.DoubleFunction<List<Entity>> spawner = start -> List.of();
    boolean practice;
    double arenaLeft;
    double arenaRight;
    double goatEncounterX = Double.POSITIVE_INFINITY;
    int respawnsOverride = -1;

    Level(String name, double width, double startX) {
        this.name = name;
        this.width = width;
        this.startX = startX;
    }

    boolean groundUnder(double x) {
        for (Span span : ground) {
            if (x >= span.left() - 6 && x <= span.right() + 6) {
                return true;
            }
        }
        return false;
    }

    boolean safeGround(double x, double halfWidth) {
        for (Span span : ground) {
            if (x - halfWidth - 40 >= span.left() && x + halfWidth + 40 <= span.right()) {
                return true;
            }
        }
        return false;
    }

    Platform landingPlatform(double x, double halfWidth, double prevFeet, double nextFeet, Platform ignored) {
        Platform best = null;
        for (Platform platform : platforms) {
            if (platform == ignored || !platform.under(x, halfWidth)) {
                continue;
            }
            if (prevFeet <= platform.y() + 0.5 && nextFeet >= platform.y()) {
                if (best == null || platform.y() < best.y()) {
                    best = platform;
                }
            }
        }
        return best;
    }

    Zone zoneAt(double x) {
        for (Zone zone : zones) {
            if (x >= zone.left() && x < zone.right()) {
                return zone;
            }
        }
        return zones.isEmpty() ? null : zones.get(zones.size() - 1);
    }

    List<Span> pits() {
        List<Span> pits = new ArrayList<>();
        for (int i = 0; i + 1 < ground.size(); i++) {
            pits.add(new Span(ground.get(i).right(), ground.get(i + 1).left()));
        }
        return pits;
    }
}
