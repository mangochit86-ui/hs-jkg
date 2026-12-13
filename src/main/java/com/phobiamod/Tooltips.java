package com.phobiamod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Random;

/** Деменция: названия предметов - странные символы. Дислексия: буквы в названиях перепутаны. */
@Environment(EnvType.CLIENT)
public final class Tooltips {
    private Tooltips() {}

    public static void apply(ItemStack stack, Item.TooltipContext ctx, TooltipType type, List<Text> lines) {
        if (lines.isEmpty() || !ClientState.synced) return;
        String name = stack.getName().getString();
        if (ClientState.has("dementia")) {
            lines.set(0, Text.literal(name).formatted(Formatting.OBFUSCATED));
        } else if (ClientState.has("dyslexia")) {
            lines.set(0, Text.literal(scramble(name)).formatted(Formatting.WHITE));
        }
    }

    static String scramble(String s) {
        String[] words = s.split(" ");
        Random r = new Random(s.hashCode());
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < words.length; k++) {
            char[] ch = words[k].toCharArray();
            for (int i = ch.length - 2; i > 1; i--) {
                int j = 1 + r.nextInt(i);
                char t = ch[i];
                ch[i] = ch[j];
                ch[j] = t;
            }
            if (k > 0) sb.append(' ');
            sb.append(ch);
        }
        return sb.toString();
    }
}
