package dev.skinweapon.client;

import java.util.Locale;

import dev.skinweapon.Payloads;
import dev.skinweapon.Presets;
import dev.skinweapon.SkinWeaponMod;
import dev.skinweapon.WeaponBase;
import dev.skinweapon.WeaponSkin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class WorkshopScreen extends Screen {
    private static final int CANVAS_PX = 160;
    private static final int[] PALETTE = {
            0xFF000000, 0xFF444444, 0xFF8D99A6, 0xFFFFFFFF,
            0xFFB71C1C, 0xFFFF6D00, 0xFFFFD600, 0xFFD4A017,
            0xFF2E7D32, 0xFF76FF03, 0xFF00E5FF, 0xFF1565C0,
            0xFF7C4DFF, 0xFFFF4081, 0xFF6D4C28, 0xFF3E2723};

    // состояние сохраняется между открытиями меню
    private static final Canvas canvas = new Canvas();
    private static boolean workshop;
    private static int preset, template;
    private static WeaponBase base = WeaponBase.SWORD;
    private static String weaponName = "";
    private static float damage = 7, speed = 1.6f;

    private EditBox hexBox;
    private boolean painting;
    private int left, top;

    WorkshopScreen() {
        super(Component.literal("Оружейная мастерская"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        left = width / 2 - 160;
        top = Math.max(2, height / 2 - 112);
        button(left, top, 158, (workshop ? "" : "» ") + "Готовые скины", () -> switchTab(false));
        button(left + 162, top, 158, (workshop ? "» " : "") + "Мастерская", () -> switchTab(true));
        if (workshop) initWorkshop(); else initGallery();
    }

    private void initGallery() {
        for (int i = 0; i < Presets.NAMES.length; i++) {
            int index = i;
            button(left + 24, top + 28 + i * 22, 140, (preset == i ? "» " : "") + Presets.NAMES[i], () -> {
                preset = index;
                rebuildWidgets();
            });
        }
        button(left + 190, top + 120, 120, "Получить", () -> sendPreset(false));
        button(left + 190, top + 142, 120, "Применить в руке", () -> sendPreset(true));
    }

    private void initWorkshop() {
        int x = left + 166, y = top + 24;
        for (Canvas.Tool tool : Canvas.Tool.values()) {
            button(x, y, 74, (canvas.tool == tool ? "» " : "") + tool.title, () -> {
                canvas.tool = tool;
                rebuildWidgets();
            });
            y += 18;
        }
        button(x, y, 74, "Зерк.: " + canvas.mirror.title, () -> {
            canvas.mirror = Canvas.Mirror.values()[(canvas.mirror.ordinal() + 1) % 3];
            rebuildWidgets();
        });
        button(x, y + 18, 74, "Холст " + canvas.size, () -> {
            canvas.resize(canvas.size == 16 ? 32 : 16);
            rebuildWidgets();
        });
        button(x, y + 36, 74, "Заготовка", () -> {
            canvas.load(Presets.create(template));
            base = Presets.BASES[template];
            template = (template + 1) % Presets.NAMES.length;
            rebuildWidgets();
        });
        button(x, y + 54, 74, "Отменить", () -> {
            canvas.undo();
            rebuildWidgets();
        });
        button(x, y + 72, 74, "Очистить", canvas::clear);

        int rx = left + 244;
        hexBox = new EditBox(font, rx, top + 92, 76, 16, Component.literal("HEX"));
        hexBox.setMaxLength(7);
        hexBox.setValue(hex(canvas.color));
        hexBox.setResponder(value -> {
            String s = value.startsWith("#") ? value.substring(1) : value;
            if (s.matches("[0-9a-fA-F]{6}")) canvas.color = 0xFF000000 | Integer.parseInt(s, 16);
        });
        addRenderableWidget(hexBox);

        EditBox nameBox = new EditBox(font, rx, top + 112, 76, 16, Component.literal("Название"));
        nameBox.setMaxLength(32);
        nameBox.setHint(Component.literal("Название"));
        nameBox.setValue(weaponName);
        nameBox.setResponder(value -> weaponName = value);
        addRenderableWidget(nameBox);

        button(rx, top + 132, 76, "Тип: " + base.title, () -> {
            base = WeaponBase.values()[(base.ordinal() + 1) % WeaponBase.values().length];
            rebuildWidgets();
        });
        if (base == WeaponBase.CUSTOM) {
            button(rx, top + 150, 76, "Урон: " + (int) damage, () -> {
                damage = damage >= 20 ? 1 : damage + 1;
                rebuildWidgets();
            });
            button(rx, top + 168, 76, String.format(Locale.ROOT, "Скор.: %.1f", speed), () -> {
                speed = speed >= 3.95f ? 0.6f : speed + 0.2f;
                rebuildWidgets();
            });
        }
        button(left + 44, top + 190, 130, "Создать и выдать", () -> sendCanvas(false));
        button(left + 178, top + 190, 130, "Применить в руке", () -> sendCanvas(true));
    }

    private void button(int x, int y, int w, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 16).build());
    }

    private void switchTab(boolean toWorkshop) {
        workshop = toWorkshop;
        rebuildWidgets();
    }

    private void sendPreset(boolean toHand) {
        send(Presets.NAMES[preset], Presets.BASES[preset], WeaponSkin.of(Presets.create(preset)), toHand);
    }

    private void sendCanvas(boolean toHand) {
        boolean empty = true;
        for (int pixel : canvas.pixels) if (pixel != 0) { empty = false; break; }
        if (empty) {
            if (minecraft.player != null) {
                minecraft.player.sendOverlayMessage(Component.literal("Холст пуст"));
            }
            return;
        }
        send(weaponName, base, WeaponSkin.of(canvas.pixels), toHand);
    }

    private void send(String name, WeaponBase type, WeaponSkin skin, boolean toHand) {
        if (!ClientPlayNetworking.canSend(Payloads.Create.TYPE)) {
            if (minecraft.player != null) {
                minecraft.player.sendOverlayMessage(Component.literal("На сервере нет мода Skin Weapon"));
            }
        } else {
            ClientPlayNetworking.send(new Payloads.Create(name, type.ordinal(), damage, speed, skin.bytes(), toHand));
        }
        onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(left - 4, top - 2, left + 324, top + 224, 0xC0101010);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (!workshop) {
            for (int i = 0; i < Presets.NAMES.length; i++) {
                preview(graphics, WeaponSkin.of(Presets.create(i)), left + 4, top + 28 + i * 22, 1);
            }
            preview(graphics, WeaponSkin.of(Presets.create(preset)), left + 218, top + 40, 4);
            return;
        }
        int cell = CANVAS_PX / canvas.size;
        int cy = top + 24;
        for (int y = 0; y < canvas.size; y++) {
            for (int x = 0; x < canvas.size; x++) {
                int color = canvas.pixels[y * canvas.size + x];
                if (color == 0) color = (x + y) % 2 == 0 ? 0xFF555555 : 0xFF6A6A6A;
                graphics.fill(left + x * cell, cy + y * cell, left + (x + 1) * cell, cy + (y + 1) * cell, color);
            }
        }
        for (int i = 0; i < PALETTE.length; i++) {
            int px = left + 244 + (i % 4) * 19, py = top + 24 + (i / 4) * 16;
            if (PALETTE[i] == canvas.color) graphics.fill(px - 1, py - 1, px + 18, py + 15, 0xFFFFFF00);
            graphics.fill(px, py, px + 17, py + 14, PALETTE[i]);
        }
        graphics.fill(left, top + 188, left + 36, top + 224, 0xFF303030);
        preview(graphics, WeaponSkin.of(canvas.pixels), left + 2, top + 190, 2);
    }

    /** Превью тем же рендерером, что и в мире. */
    private void preview(GuiGraphicsExtractor graphics, WeaponSkin skin, int x, int y, int scale) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        SkinWeaponMod.decorate(stack, skin, "");
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.item(stack, 0, 0);
        graphics.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (workshop && event.button() == 0) {
            for (int i = 0; i < PALETTE.length; i++) {
                int px = left + 244 + (i % 4) * 19, py = top + 24 + (i / 4) * 16;
                if (event.x() >= px && event.x() < px + 17 && event.y() >= py && event.y() < py + 14) {
                    canvas.color = PALETTE[i];
                    hexBox.setValue(hex(canvas.color));
                    return true;
                }
            }
            if (onCanvas(event.x(), event.y())) {
                if (canvas.tool != Canvas.Tool.PICKER) canvas.snapshot();
                painting = canvas.tool == Canvas.Tool.BRUSH || canvas.tool == Canvas.Tool.ERASER;
                paint(event.x(), event.y());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (painting) {
            if (onCanvas(event.x(), event.y())) paint(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        painting = false;
        return super.mouseReleased(event);
    }

    private boolean onCanvas(double x, double y) {
        return x >= left && x < left + CANVAS_PX && y >= top + 24 && y < top + 24 + CANVAS_PX;
    }

    private void paint(double mx, double my) {
        int cell = CANVAS_PX / canvas.size;
        canvas.apply((int) (mx - left) / cell, (int) (my - top - 24) / cell);
        if (canvas.tool == Canvas.Tool.PICKER) hexBox.setValue(hex(canvas.color));
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
    }
}
