package dev.skinweapon;

/** Готовые скины. Пиксели ARGB, строка за строкой; 0 = прозрачный. Без зависимостей от Minecraft. */
public final class Presets {
    public static final int N = 16;
    public static final String[] NAMES = {"Катана", "Боевой топор", "Плазменный клинок", "Пистолет", "Винтовка"};
    public static final WeaponBase[] BASES = {WeaponBase.SWORD, WeaponBase.AXE, WeaponBase.SWORD,
            WeaponBase.CROSSBOW, WeaponBase.CROSSBOW};

    private Presets() {}

    public static int[] create(int index) {
        int[] p = new int[N * N];
        switch (index) {
            case 0 -> { // катана: тонкий изогнутый клинок, гарда, оплётка
                line(p, 6, 9, 13, 2, 0xFFE8EEF2);
                line(p, 7, 9, 13, 3, 0xFF9AA8B4);
                set(p, 14, 1, 0xFFFFFFFF);
                line(p, 4, 8, 7, 11, 0xFFD4A017);
                line(p, 1, 14, 4, 11, 0xFF222222);
                set(p, 2, 13, 0xFFB71C1C);
                set(p, 4, 11, 0xFFB71C1C);
            }
            case 1 -> { // топор: рукоять и двойное лезвие
                line(p, 1, 14, 11, 4, 0xFF6D4C28);
                line(p, 2, 14, 11, 5, 0xFF4E3419);
                int[][] head = {{1, 8, 9}, {2, 7, 10}, {3, 7, 11}, {4, 8, 12},
                        {5, 9, 13}, {6, 11, 14}, {7, 11, 14}, {8, 12, 13}}; // строка, от x, до x
                for (int[] r : head) rect(p, r[1], r[0], r[2], r[0], 0xFF8D99A6);
                line(p, 8, 1, 7, 2, 0xFFE0E6EC);
                line(p, 7, 2, 7, 3, 0xFFE0E6EC);
                line(p, 14, 6, 14, 7, 0xFFE0E6EC);
                line(p, 14, 7, 13, 8, 0xFFE0E6EC);
                rect(p, 10, 4, 11, 5, 0xFF37474F);
            }
            case 2 -> { // плазменный клинок
                line(p, 5, 9, 13, 1, 0xFF00B8D4);
                line(p, 6, 10, 14, 2, 0xFF00B8D4);
                line(p, 6, 9, 14, 1, 0xFFE0FFFF);
                line(p, 3, 8, 7, 12, 0xFF7C4DFF);
                line(p, 1, 14, 4, 11, 0xFF455A64);
                line(p, 2, 14, 5, 11, 0xFF263238);
                set(p, 1, 14, 0xFF00E5FF);
            }
            case 3 -> { // пистолет
                rect(p, 3, 4, 13, 6, 0xFF546E7A);
                line(p, 3, 4, 13, 4, 0xFF90A4AE);
                set(p, 13, 5, 0xFF111111);
                rect(p, 4, 7, 9, 7, 0xFF37474F);
                rect(p, 3, 8, 5, 12, 0xFF5D4037);
                set(p, 7, 8, 0xFF263238);
                set(p, 6, 9, 0xFF263238);
            }
            default -> { // винтовка по диагонали
                line(p, 1, 13, 4, 10, 0xFF6D4C28);
                line(p, 2, 14, 5, 11, 0xFF6D4C28);
                line(p, 1, 14, 4, 11, 0xFF4E3419);
                line(p, 5, 10, 10, 5, 0xFF455A64);
                line(p, 6, 10, 10, 6, 0xFF263238);
                line(p, 11, 4, 14, 1, 0xFF90A4AE);
                line(p, 6, 7, 9, 4, 0xFF111111);
                rect(p, 8, 9, 9, 11, 0xFF222222);
            }
        }
        return p;
    }

    private static void set(int[] p, int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < N && y < N) p[y * N + x] = c;
    }

    private static void rect(int[] p, int x1, int y1, int x2, int y2, int c) {
        for (int y = y1; y <= y2; y++) for (int x = x1; x <= x2; x++) set(p, x, y, c);
    }

    /** Только горизонтали, вертикали и диагонали 45°. */
    private static void line(int[] p, int x1, int y1, int x2, int y2, int c) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i++) {
            set(p, x1 + Integer.signum(x2 - x1) * i, y1 + Integer.signum(y2 - y1) * i, c);
        }
    }
}
