import java.util.List;

// GOAT's office: one screen
final class GoatRoom {
    static final double DESK_LEFT = 330, DESK_RIGHT = 630;
    static final double SHELF_LEFT_END = 200, SHELF_RIGHT_START = 760;

    private GoatRoom() {}

    static Level build() {
        Level level = new Level("Phòng GOAT", Screen.WIDTH, 110);
        level.theme = Level.Theme.GOAT_OFFICE;
        level.ground.add(new Level.Span(0, Screen.WIDTH));
        // Bookcases: two shelves each. The desk top is a third ledge in the middle.
        level.platforms.add(new Level.Platform(20, SHELF_LEFT_END, Level.LOW_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(20, 172, Level.HIGH_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(SHELF_RIGHT_START, 940, Level.LOW_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(788, 940, Level.HIGH_Y, Level.PlatformKind.SHELF));
        level.platforms.add(new Level.Platform(DESK_LEFT, DESK_RIGHT, Level.LOW_Y, Level.PlatformKind.SHELF));
        level.zones.add(new Level.Zone("Phòng GOAT", 0, Screen.WIDTH));
        level.arenaLeft = 0;
        level.arenaRight = Screen.WIDTH;
        level.respawnsOverride = 0;
        level.spawner = start -> List.of(new GoatBoss());
        return level;
    }
}
