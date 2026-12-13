package com.phobiamod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PhobiaMod implements ModInitializer {
    public static final String MOD_ID = "phobiamod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(PhobiaData::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(PhobiaData::save);
        ServerTickEvents.END_SERVER_TICK.register(Engine::tick);
        CommandRegistrationCallback.EVENT.register(Commands::register);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Engine.sync(handler.player));

        // Аквафобия: нельзя пить воду (бутылка с водой).
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayerEntity sp && Engine.has(sp, "aqua")) {
                ItemStack st = player.getStackInHand(hand);
                if (st.isOf(Items.POTION)) {
                    PotionContentsComponent pc = st.get(DataComponentTypes.POTION_CONTENTS);
                    if (pc != null && pc.matches(Potions.WATER)) {
                        Fx.msg(sp, "§bВы не можете заставить себя пить воду!");
                        return ActionResult.FAIL;
                    }
                }
            }
            return ActionResult.PASS;
        });

        // Глоссофобия, социофобия, ангина: часть сообщений в чат не отправляется.
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (Engine.blocksChat(sender) && Fx.R.nextInt(2) == 0) {
                Fx.msg(sender, "§7Вы не смогли выдавить из себя ни слова...");
                return false;
            }
            return true;
        });

        LOGGER.info("Мод «Фобии и болезни»: загружено {} состояний", Conditions.ALL.size());
    }
}
