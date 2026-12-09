import java.util.Set;

// Owns the save, sound and window, and moves between screens
final class App {
    static final int LEVEL_1 = 1;

    final GameAssets assets;
    final GamePanel panel;
    final Save save;
    final Audio audio;
    GameWindow window;
    private CampusArt.Layers campus;

    App(GameAssets assets, GamePanel panel, Save save, Audio audio) {
        this.assets = assets;
        this.panel = panel;
        this.save = save;
        this.audio = audio;
        Fonts.init(assets);
        save.keys.forEach((action, code) -> panel.controls().rebind(action, code));
        Controls.active = panel.controls();
        applySettings();
    }

    Controls controls() {
        return panel.controls();
    }

    CampusArt.Layers campus() {
        if (campus == null) campus = CampusArt.layers(Level.Theme.CAMPUS);
        return campus;
    }

    void applySettings() {
        audio.setVolumes(save.musicVolume, save.sfxVolume);
        panel.setPaperFilter(save.paperFilter);
    }

    void saveSettingsAndKeys() {
        save.keys.clear();
        save.keys.putAll(controls().bindings());
        save.write();
        applySettings();
    }

    void sound(Audio.Sfx sfx) {
        audio.play(sfx);
    }

    void go(Screen next) {
        panel.setScreen(next);
        panel.fadeIn();
    }

    void showTitle() {
        audio.music(Audio.Song.MENU);
        go(new TitleScreen(this));
    }

    void showMainMenu() {
        audio.music(Audio.Song.MENU);
        go(new MainMenuScreen(this));
    }

    void play() {
        if (save.tutorialDone) showLoadout(this::enterLevel1);
        else startTutorial(true);
    }

    private void showComic(String story, Runnable then) {
        audio.music(Audio.Song.MENU);
        go(new ComicScreen(this, story, then));
    }

    void showSettings(Screen back) {
        go(new SettingsScreen(this, back));
    }

    void showControls(Screen back) {
        go(new ControlsScreen(this, back));
    }

    void showLoadout(Runnable start) {
        go(new LoadoutScreen(this, start));
    }

    void startTutorial(boolean thenLevel) {
        LevelScreen tutorial = new LevelScreen(assets, TutorialLevel.build(), save.loadout, panel::fps);
        tutorial.setHooks(new GameHooks() {
            @Override public void restart() { startTutorial(thenLevel); }
            @Override public void finished(Result result) {
                save.tutorialDone = true;
                save.write();
                if (thenLevel) showLoadout(App.this::enterLevel1);
                else showMainMenu();
            }
        }, Set.of(), controls());
        go(tutorial);
    }

    void enterLevel1() {
        showComic("intro-1", this::startLevel1);
    }

    private LevelScreen createLevel(Level map) {
        LevelScreen level = new LevelScreen(assets, map, save.loadout, panel::fps);
        level.setEasy(save.easy);
        level.hero().setDevHealth(save.devMode);
        return level;
    }

    void startLevel1() {
        LevelScreen level = createLevel(Level1.build());
        level.setHooks(new GameHooks() {

            @Override
            public void coinTaken(int index) {
                save.coinsTaken(LEVEL_1).add(index);
                save.write();
            }

            @Override
            public void finished(Result result) {
                startGoatFight(result);
            }

            @Override
            public void farmComic() {
                showComic("farm", () -> go(level));
            }
        }, save.coinsTaken(LEVEL_1), controls());
        go(level);
    }

    private void startGoatFight(LevelHooks.Result road) {
        LevelScreen fight = createLevel(GoatRoom.build());
        fight.setHooks(new GameHooks() {
            @Override
            public void finished(Result room) {
                finishEscape(new Result(road.seconds() + room.seconds(), room.health(), room.maxHealth(),
                    road.parries() + room.parries(), road.cardsUsed() + room.cardsUsed(), road.deaths() + room.deaths(),
                    road.easy(), road.coinsTaken(), road.coinsTotal()));
            }

            @Override
            public boolean gameOver() {
                showComic("farm", App.this::showMainMenu);
                return true;
            }
        }, Set.of(), controls());
        go(fight);
    }

    private class GameHooks implements LevelHooks {
        @Override public void sound(Audio.Sfx sfx) { audio.play(sfx); }
        @Override public void music(Audio.Song song) { audio.music(song); }
        @Override public void stopMusic() { audio.stopMusic(); }
        @Override public void restart() { startLevel1(); }
        @Override public void quitToMenu() { showMainMenu(); }
    }

    private void finishEscape(LevelHooks.Result result) {
        double grade = ResultsScreen.grade(result);
        boolean hocBa = save.unlocked(Passive.HOC_BA);
        if (!result.easy()) {
            save.clearedNormal.add(LEVEL_1);
            if (result.deaths() == 0) save.clearedPerfect.add(LEVEL_1);
        }
        String unlockNote = !hocBa && save.unlocked(Passive.HOC_BA) ? "Mở khóa nội tại: Học bá!" : null;
        save.levelsCleared.add(LEVEL_1);
        save.bestGrade.merge(LEVEL_1, grade, Math::max);
        save.graduated = true;
        save.write();
        go(new GraduationScreen(this, grade, () -> {
            audio.music(Audio.Song.MENU);
            go(new ResultsScreen(this, result, grade, unlockNote));
        }));
    }

    void quit() {
        save.write();
        System.exit(0);
    }

    void toggleFullScreen() {
        if (window != null) {
            window.toggleFullScreen();
            save.fullScreen = window.isFullScreen();
            save.write();
        }
    }
}
