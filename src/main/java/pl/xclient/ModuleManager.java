package pl.xclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    public static final List<Module> MODULES = new ArrayList<>();
    public static HudModule HUD;

    public static void init() {
        MODULES.add(new KillAura());
        MODULES.add(new Sprint());
        MODULES.add(new Fly());
        MODULES.add(new Speed());
        MODULES.add(new Bhop());
        MODULES.add(new Step());
        MODULES.add(new AntiAfk());
        MODULES.add(new Fullbright());
        HUD = new HudModule();
        MODULES.add(HUD);
        HUD.toggle(); // HUD wlaczony domyslnie
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        for (Module m : MODULES) if (m.isEnabled()) m.onTick(mc);
    }

    public static void handleKeys(MinecraftClient mc) {
        long window = mc.getWindow().getHandle();
        for (Module m : MODULES) {
            if (m.key == -1) continue;
            boolean down = InputUtil.isKeyPressed(window, m.key);
            if (down && !m.keyDown) m.toggle();
            m.keyDown = down;
        }
    }

    public static void updateAnims() {
        for (Module m : MODULES) m.anim += ((m.isEnabled() ? 1f : 0f) - m.anim) * 0.15f;
    }

    // ---------------- COMBAT ----------------
    static class KillAura extends Module {
        final Setting.Number range = add(new Setting.Number("Range", 2, 6, 4.0));
        final Setting.Bool players = add(new Setting.Bool("Players", false));
        final Setting.Bool mobs = add(new Setting.Bool("Mobs", true));
        KillAura() { super("KillAura", Category.COMBAT); }
        @Override public void onTick(MinecraftClient mc) {
            if (mc.player.getAttackCooldownProgress(0f) < 1f) return;
            Entity best = null;
            double bestDist = range.value * range.value;
            for (Entity e : mc.world.getEntities()) {
                if (e == mc.player || !(e instanceof LivingEntity le) || !le.isAlive()) continue;
                boolean ok = (mobs.value && e instanceof HostileEntity) || (players.value && e instanceof PlayerEntity);
                if (!ok) continue;
                double d = mc.player.squaredDistanceTo(e);
                if (d < bestDist) { bestDist = d; best = e; }
            }
            if (best != null) {
                mc.interactionManager.attackEntity(mc.player, best);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    // ---------------- MOVEMENT ----------------
    static class Sprint extends Module {
        Sprint() { super("Sprint", Category.MOVEMENT); }
        @Override public void onTick(MinecraftClient mc) {
            if (mc.options.forwardKey.isPressed()) mc.player.setSprinting(true);
        }
    }

    static class Fly extends Module {
        final Setting.Number speed = add(new Setting.Number("Speed", 0.05, 0.5, 0.1));
        Fly() { super("Fly", Category.MOVEMENT); }
        @Override public void onTick(MinecraftClient mc) {
            mc.player.getAbilities().allowFlying = true;
            mc.player.getAbilities().setFlySpeed(speed.f());
        }
        @Override protected void onDisable() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            mc.player.getAbilities().setFlySpeed(0.05f);
            if (!mc.player.isCreative() && !mc.player.isSpectator()) {
                mc.player.getAbilities().allowFlying = false;
                mc.player.getAbilities().flying = false;
            }
        }
    }

    static class Speed extends Module {
        final Setting.Number speed = add(new Setting.Number("Speed", 0.1, 1.0, 0.35));
        Speed() { super("Speed", Category.MOVEMENT); }
        @Override public void onTick(MinecraftClient mc) {
            if (!mc.options.forwardKey.isPressed()) return;
            double yaw = Math.toRadians(mc.player.getYaw());
            mc.player.setVelocity(-Math.sin(yaw) * speed.value, mc.player.getVelocity().y, Math.cos(yaw) * speed.value);
        }
    }

    static class Bhop extends Module {
        Bhop() { super("Bhop", Category.MOVEMENT); }
        @Override public void onTick(MinecraftClient mc) {
            if (mc.options.forwardKey.isPressed() && mc.player.isOnGround()) mc.player.jump();
        }
    }

    static class Step extends Module {
        final Setting.Number height = add(new Setting.Number("Height", 0.6, 3.0, 2.5));
        Step() { super("Step", Category.MOVEMENT); }
        @Override public void onTick(MinecraftClient mc) { set(mc, height.value); }
        @Override protected void onDisable() { set(MinecraftClient.getInstance(), 0.6); }
        private void set(MinecraftClient mc, double v) {
            if (mc.player == null) return;
            EntityAttributeInstance a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(v);
        }
    }

    // ---------------- PLAYER / MISC ----------------
    static class AntiAfk extends Module {
        final Setting.Number seconds = add(new Setting.Number("Seconds", 5, 60, 20));
        private int ticks;
        AntiAfk() { super("AntiAFK", Category.PLAYER); }
        @Override public void onTick(MinecraftClient mc) {
            if (++ticks >= seconds.value * 20) {
                ticks = 0;
                if (mc.player.isOnGround()) mc.player.jump();
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    // ---------------- RENDER ----------------
    static class Fullbright extends Module {
        Fullbright() { super("Fullbright", Category.RENDER); }
        @Override public void onTick(MinecraftClient mc) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        }
        @Override protected void onDisable() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    public static class HudModule extends Module {
        public final Setting.Mode theme = add(new Setting.Mode("Theme", "Sakura", "Ocean", "Rainbow"));
        public final Setting.Bool watermark = add(new Setting.Bool("Watermark", true));
        public final Setting.Bool arrayList = add(new Setting.Bool("ArrayList", true));
        public final Setting.Bool info = add(new Setting.Bool("Coords", true));
        public final Setting.Bool potions = add(new Setting.Bool("Potions", true));
        HudModule() { super("HUD", Category.RENDER); }
    }
}
