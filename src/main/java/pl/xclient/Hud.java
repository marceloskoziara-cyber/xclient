package pl.xclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Hud {
    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** kolor z alfa 0..1 */
    public static int a(int rgb, float alpha) {
        alpha = Math.max(0f, Math.min(1f, alpha));
        return ((int) (alpha * 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** kolor motywu; i przesuwa gradient w gore/dol listy */
    public static int color(int i) {
        float t = System.currentTimeMillis() / 1000f;
        float w = (float) ((Math.sin(t * 2 + i * 0.35) + 1) / 2);
        switch (ModuleManager.HUD.theme.index) {
            case 1: return lerp(0xFF4FD8FF, 0xFF4F7BFF, w);
            case 2: return Color.HSBtoRGB((t * 0.2f + i * 0.04f) % 1f, 0.6f, 1f);
            default: return lerp(0xFFFF8FB8, 0xFFC77DFF, w);
        }
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ModuleManager.updateAnims();
        ModuleManager.HudModule h = ModuleManager.HUD;
        if (!h.isEnabled()) return;
        TextRenderer tr = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        if (h.watermark.value) {
            int ping = 0;
            if (mc.getNetworkHandler() != null) {
                var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            String txt = "XClient  |  " + mc.getCurrentFps() + " FPS  |  " + ping + " ms";
            int w = tr.getWidth(txt) + 10;
            ctx.fill(4, 4, 4 + w, 17, a(0x0B0B10, 0.7f));
            ctx.fill(4, 4, 4 + w, 5, color(0));
            ctx.drawTextWithShadow(tr, txt, 9, 7, color(2));
        }

        if (h.arrayList.value) {
            List<Module> list = new ArrayList<>();
            for (Module m : ModuleManager.MODULES) if (m != h && m.anim > 0.02f) list.add(m);
            list.sort(Comparator.comparingInt((Module m) -> tr.getWidth(m.name)).reversed());
            int y = 4, i = 0;
            for (Module m : list) {
                int w = tr.getWidth(m.name) + 8;
                int x = sw - w - 2 + (int) ((1f - m.anim) * (w + 4));
                float al = Math.min(1f, m.anim * 1.5f);
                ctx.fill(x, y, x + w, y + 11, a(0x0B0B10, 0.65f * al));
                ctx.fill(x + w - 2, y, x + w, y + 11, a(color(i), al));
                ctx.drawTextWithShadow(tr, m.name, x + 3, y + 2, a(color(i), al));
                y += 11;
                i++;
            }
        }

        if (h.info.value) {
            String c = "XYZ  " + mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ();
            ctx.drawTextWithShadow(tr, c, 4, sh - 12, color(4));
        }

        if (h.potions.value) {
            int y = sh / 2 - 20;
            int i = 0;
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String name = e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1);
                int sec = e.getDuration() / 20;
                String t = name + "  " + (sec / 60) + ":" + String.format("%02d", sec % 60);
                int w = tr.getWidth(t) + 8;
                ctx.fill(4, y, 4 + w, y + 11, a(0x0B0B10, 0.65f));
                ctx.fill(4, y, 6, y + 11, color(i));
                ctx.drawTextWithShadow(tr, t, 9, y + 2, 0xFFFFFFFF);
                y += 12;
                i++;
            }
        }
    }
}
