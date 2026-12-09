// Layout and fingertip registration of hero/raised-aim.png, in sprite pixels.
// Column zero is planted. Columns one through six follow the normal run cycle.
// Each direction has three rows: reach, recovery and compressed recoil.
final class RunAim {
    static final double SCALE = 1.5, FLOOR = 95.5;
    private static final int[] HIP_X = {31, 31, 31, 34, 32, 32, 31};
    private static final int[] HIP_Y = {73, 64, 62, 62, 62, 63, 64};

    static int tipX(int column, boolean vertical, int recoil) {
        int shoulder = HIP_X[column] + (column == 0 ? 1 : 2) - (recoil + 1) / 2;
        return shoulder + (vertical ? 10 : 20 - recoil);
    }

    static int tipY(int column, boolean vertical, int recoil) {
        return HIP_Y[column] - (vertical ? 38 : 29) + 2 * recoil;
    }
}
