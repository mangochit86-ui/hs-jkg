package com.phobiamod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;

/** Таймер и список фобий/болезней в левом верхнем углу. */
@Environment(EnvType.CLIENT)
public final class Hud {
    private static final int MAX_LINES = 18;

    private Hud() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!ClientState.synced || mc.player == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;

        List<String> lines = new ArrayList<>();
        int sec = Math.max(0, ClientState.ticksLeft / 20);
        lines.add(String.format("§eСледующая через: §f%d:%02d", sec / 60, sec % 60));

        List<String> ph = new ArrayList<>();
        List<String> ds = new ArrayList<>();
        for (String id : ClientState.ids) {
            Condition c = Conditions.BY_ID.get(id);
            if (c == null) continue;
            (c.kind == Condition.Kind.PHOBIA ? ph : ds).add(c.name);
        }
        if (!ph.isEmpty()) {
            lines.add("§5Фобии:");
            for (String n : ph) lines.add("§d  - " + n);
        }
        if (!ds.isEmpty()) {
            lines.add("§4Болезни:");
            for (String n : ds) lines.add("§c  - " + n);
        }
        if (ph.isEmpty() && ds.isEmpty()) lines.add("§7Пока вы здоровы");

        if (lines.size() > MAX_LINES) {
            lines = new ArrayList<>(lines.subList(0, MAX_LINES));
            lines.add("§7...");
        }

        int w = 0;
        for (String l : lines) w = Math.max(w, tr.getWidth(l));
        ctx.fill(3, 3, 3 + w + 8, 3 + lines.size() * 10 + 6, 0x88000000);
        int y = 6;
        for (String l : lines) {
            ctx.drawTextWithShadow(tr, l, 7, y, 0xFFFFFFFF);
            y += 10;
        }
    }
}
