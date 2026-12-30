package dev.skinweapon.client;

import java.util.ArrayDeque;
import java.util.Deque;

/** Логика пиксель-редактора без привязки к Minecraft. */
final class Canvas {
    enum Tool { BRUSH("Кисть"), ERASER("Ластик"), PICKER("Пипетка"), FILL("Заливка");
        final String title;
        Tool(String title) { this.title = title; }
    }

    enum Mirror { NONE("нет"), VERTICAL("верт."), DIAGONAL("диаг.");
        final String title;
        Mirror(String title) { this.title = title; }
    }

    int size = 16;
    int[] pixels = new int[256];
    Tool tool = Tool.BRUSH;
    Mirror mirror = Mirror.NONE;
    int color = 0xFFE0E6EC;
    private final Deque<int[]> history = new ArrayDeque<>();

    void snapshot() {
        history.push(pixels.clone());
        if (history.size() > 50) history.removeLast();
    }

    void undo() {
        if (history.isEmpty()) return;
        pixels = history.pop();
        size = pixels.length == 1024 ? 32 : 16;
    }

    void apply(int x, int y) {
        if (tool == Tool.PICKER) {
            int picked = pixels[y * size + x];
            if (picked != 0) color = picked;
            return;
        }
        applyAt(x, y);
        // диагональ — ось клинка из левого нижнего угла в правый верхний
        if (mirror == Mirror.VERTICAL) applyAt(size - 1 - x, y);
        if (mirror == Mirror.DIAGONAL) applyAt(size - 1 - y, size - 1 - x);
    }

    private void applyAt(int x, int y) {
        int target = tool == Tool.ERASER ? 0 : color;
        if (tool != Tool.FILL) {
            pixels[y * size + x] = target;
            return;
        }
        int from = pixels[y * size + x];
        if (from == target) return;
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{x, y});
        while (!queue.isEmpty()) {
            int[] p = queue.pop();
            if (p[0] < 0 || p[1] < 0 || p[0] >= size || p[1] >= size || pixels[p[1] * size + p[0]] != from) continue;
            pixels[p[1] * size + p[0]] = target;
            queue.add(new int[]{p[0] + 1, p[1]});
            queue.add(new int[]{p[0] - 1, p[1]});
            queue.add(new int[]{p[0], p[1] + 1});
            queue.add(new int[]{p[0], p[1] - 1});
        }
    }

    /** Смена 16 <-> 32 с масштабированием рисунка. */
    void resize(int newSize) {
        if (newSize == size) return;
        snapshot();
        int[] next = new int[newSize * newSize];
        for (int y = 0; y < newSize; y++) {
            for (int x = 0; x < newSize; x++) {
                next[y * newSize + x] = pixels[(y * size / newSize) * size + x * size / newSize];
            }
        }
        pixels = next;
        size = newSize;
    }

    /** Загружает заготовку 16x16 с учётом текущего размера холста. */
    void load(int[] template) {
        snapshot();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) pixels[y * size + x] = template[(y * 16 / size) * 16 + x * 16 / size];
        }
    }

    void clear() {
        snapshot();
        pixels = new int[size * size];
    }
}
