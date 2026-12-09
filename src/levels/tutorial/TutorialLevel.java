import java.util.ArrayList;
import java.util.List;

// The short tutorial before Màn 1: a lecture hall where chalkboards teach each move in order
final class TutorialLevel {
    static final double WIDTH = 6680;

    private TutorialLevel() {}

    static Level build() {
        Level level = new Level("Hướng dẫn", WIDTH, 140);
        level.theme = Level.Theme.LECTURE_HALL;
        level.practice = true;
        double t2 = Level.LOW_Y, t3 = Level.HIGH_Y;
        level.zones.add(new Level.Zone("Giảng đường · Hướng dẫn", 0, WIDTH));

        level.ground.add(new Level.Span(-200, 2200));
        level.ground.add(new Level.Span(2520, 4350));
        level.ground.add(new Level.Span(4950, WIDTH + 200));

        platform(level, 600, 720, t2, Level.PlatformKind.DESK);
        platform(level, 830, 1100, t3, Level.PlatformKind.SHELF);
        platform(level, 1180, 1280, t2, Level.PlatformKind.BOOKSTACK);
        platform(level, 2900, 3000, t2, Level.PlatformKind.DESK);
        platform(level, 3060, 3360, t3, Level.PlatformKind.SHELF);

        for (double fx : new double[]{900, 2700, 4150, 6000}) {
            level.foreground.add(fx);
        }

        level.spawner = start -> {
            List<Entity> list = new ArrayList<>();
            list.add(new TutorialProps.PlaneLauncher(1900, Level.GROUND_Y));
            TutorialProps.TargetBoard target = new TutorialProps.TargetBoard(3820, Level.GROUND_Y);
            list.add(target);
            list.add(new TutorialProps.Barrier(3930, target));
            list.add(new ParryOrb(4180, Level.GROUND_Y - 135));                 // practice, over the floor
            list.add(new ParryOrb(4450, Level.GROUND_Y - 130));
            list.add(new ParryOrb(4620, Level.GROUND_Y - 135));
            list.add(new ParryOrb(4790, Level.GROUND_Y - 130));
            list.add(new ParryOrb(5080, Level.GROUND_Y - 125));                 // spare, for more cards
            list.add(new TutorialProps.HardExam(5480, Level.GROUND_Y));
            TutorialProps.WallClock clock = new TutorialProps.WallClock(6120, Level.GROUND_Y - 280);
            list.add(clock);
            list.add(new TutorialProps.Barrier(6210, clock));
            list.add(new TutorialProps.ExitDoor(6520));
            return list;
        };
        return level;
    }

    private static void platform(Level level, double left, double right, double y, Level.PlatformKind kind) {
        level.platforms.add(new Level.Platform(left, right, y, kind));
    }
}
