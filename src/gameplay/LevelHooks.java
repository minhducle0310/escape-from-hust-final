// How a running level talks to the rest of the game (sound, saving, menus)
interface LevelHooks {
    // Everything a results screen needs about one finished run
    record Result(double seconds, int health, int maxHealth, int parries, int cardsUsed, int deaths,
                  boolean easy, int coinsTaken, int coinsTotal) {}

    default void sound(Audio.Sfx sfx) {}

    default void music(Audio.Song song) {}

    default void stopMusic() {}

    default void coinTaken(int index) {}

    default void finished(Result result) {}

    // Returns true if the defeat was handled by a story transition.
    default boolean gameOver() { return false; }

    default void restart() {}

    default void quitToMenu() {}

    default void farmComic() {}

    LevelHooks NONE = new LevelHooks() {};
}
