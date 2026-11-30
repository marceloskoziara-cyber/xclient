package pl.xclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public class ClickGui extends Screen {
    static final int W = 100, HEAD = 16, ROW = 14, SROW = 12;
    private static final Map<Category, int[]> POS = new EnumMap<>(Category.class);
    static {
        int i = 0;
        for (Category c : Category.values()) POS.put(c, new int[]{12 + i++ * (W + 6), 20});
    }

    private final long openTime = System.currentTimeMillis();
    private Category dragging;
    private int dragX, dragY;
    private Setting.Number slider;
    private int sliderX;
    private Module listening;

    public ClickGui() { super(Text.literal("XClient")); }

    private int settingsHeight(Module m) { return (int) (m.settings.size() * SROW * m.expandAnim); }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        float open = Math.min(1f, (System.currentTimeMillis() - openTime) / 280f);
        float al = 1f - (1f - open) * (1f - open);

        for (Category c : Category.values()) {
            int[] p = POS.get(c);
            int x = p[0];
            int y = p[1] - (int) ((1f - al) * 14);

            ctx.fill(x, y, x + W, y + HEAD, Hud.a(0x0E0E14, al * 0.95f));
            ctx.fill(x, y, x + W, y + 1, Hud.a(Hud.color(0), al));
            ctx.drawTextWithShadow(textRenderer, c.label, x + 5, y + 4, Hud.a(Hud.color(1), al));

            int cy = y + HEAD;
            int idx = 0;
            for (Module m : ModuleManager.MODULES) {
                if (m.category != c) continue;
                m.expandAnim += ((m.expanded ? 1f : 0f) - m.expandAnim) * 0.25f;
                int sh = settingsHeight(m);
                boolean hover = mx >= x && mx < x + W && my >= cy && my < cy + ROW;

                int base = Hud.lerp(hover ? 0xFF22222C : 0xFF16161D, Hud.color(idx + c.ordinal()), m.anim * 0.55f);
                ctx.fill(x, cy, x + W, cy + ROW, Hud.a(base, al * 0.92f));
                ctx.drawTextWithShadow(textRenderer, m.name, x + 5 + (int) (m.anim * 2), cy + 3, Hud.a(0xFFFFFF, al));

                String ks = listening == m ? "..." : (m.key != -1 ? keyName(m.key) : "");
                if (!ks.isEmpty())
                    ctx.drawTextWithShadow(textRenderer, ks, x + W - 5 - textRenderer.getWidth(ks), cy + 3, Hud.a(0xBBBBBB, al));

                if (sh > 0) {
                    ctx.enableScissor(x, cy + ROW, x + W, cy + ROW + sh);
                    int sy = cy + ROW;
                    for (Setting s : m.settings) {
                        drawSetting(ctx, s, x, sy, al);
                        sy += SROW;
                    }
                    ctx.disableScissor();
                }
                cy += ROW + sh;
                idx++;
            }
            ctx.fill(x, cy, x + W, cy + 2, Hud.a(Hud.color(2), al));
        }
    }

    private void drawSetting(DrawContext ctx, Setting s, int x, int sy, float al) {
        ctx.fill(x, sy, x + W, sy + SROW, Hud.a(0x0A0A0E, al * 0.92f));
        if (s instanceof Setting.Bool b) {
            ctx.drawTextWithShadow(textRenderer, b.name, x + 6, sy + 2, Hud.a(0xDDDDDD, al));
            ctx.fill(x + W - 12, sy + 2, x + W - 4, sy + SROW - 2, Hud.a(b.value ? Hud.color(3) : 0x333340, al));
        } else if (s instanceof Setting.Number n) {
            float r = (float) ((n.value - n.min) / (n.max - n.min));
            ctx.fill(x, sy, x + (int) (W * r), sy + SROW, Hud.a(Hud.color(5), al * 0.45f));
            ctx.drawTextWithShadow(textRenderer, n.name + ": " + n.value, x + 6, sy + 2, Hud.a(0xDDDDDD, al));
        } else if (s instanceof Setting.Mode md) {
            ctx.drawTextWithShadow(textRenderer, md.name + ": " + md.get(), x + 6, sy + 2, Hud.a(0xDDDDDD, al));
        }
    }

    private String keyName(int key) {
        return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
    }

    private void setSlider(double mx) {
        double r = Math.max(0, Math.min(1, (mx - sliderX) / W));
        slider.value = Math.round((slider.min + r * (slider.max - slider.min)) * 100) / 100.0;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Category c : Category.values()) {
            int[] p = POS.get(c);
            int x = p[0], y = p[1];
            if (mx >= x && mx < x + W && my >= y && my < y + HEAD && button == 0) {
                dragging = c; dragX = (int) mx - x; dragY = (int) my - y;
                return true;
            }
            int cy = y + HEAD;
            for (Module m : ModuleManager.MODULES) {
                if (m.category != c) continue;
                int sh = settingsHeight(m);
                if (mx >= x && mx < x + W && my >= cy && my < cy + ROW) {
                    if (button == 0) m.toggle();
                    else if (button == 1 && !m.settings.isEmpty()) m.expanded = !m.expanded;
                    else if (button == 2) listening = (listening == m) ? null : m;
                    return true;
                }
                if (sh > 0 && mx >= x && mx < x + W && my >= cy + ROW && my < cy + ROW + sh) {
                    int i = (int) ((my - cy - ROW) / SROW);
                    if (i >= 0 && i < m.settings.size()) {
                        Setting s = m.settings.get(i);
                        if (s instanceof Setting.Bool b) b.value = !b.value;
                        else if (s instanceof Setting.Mode md) md.cycle();
                        else if (s instanceof Setting.Number n) { slider = n; sliderX = x; setSlider(mx); }
                    }
                    return true;
                }
                cy += ROW + sh;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) {
            int[] p = POS.get(dragging);
            p[0] = (int) mx - dragX;
            p[1] = (int) my - dragY;
            return true;
        }
        if (slider != null) { setSlider(mx); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        slider = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            listening.key = (keyCode == GLFW.GLFW_KEY_ESCAPE) ? -1 : keyCode;
            listening = null;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean shouldPause() { return false; }
}
