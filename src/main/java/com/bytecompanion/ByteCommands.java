package com.bytecompanion;

import com.bytecompanion.entity.ByteEntity;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ByteCompanionMod.MODID)
public final class ByteCommands {
    private ByteCommands() {}
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("byte")
            .then(Commands.literal("follow").executes(ctx -> set(ctx.getSource().getPlayerOrException(), ByteEntity.CommandMode.FOLLOW, "Чепушило теперь следует за тобой!")))
            .then(Commands.literal("stay").executes(ctx -> set(ctx.getSource().getPlayerOrException(), ByteEntity.CommandMode.STAY, "Чепушило остаётся на месте.")))
            .then(Commands.literal("guard").executes(ctx -> set(ctx.getSource().getPlayerOrException(), ByteEntity.CommandMode.GUARD, "Чепушило в режиме охраны и будет защищаться.")))
            .then(Commands.literal("mine").executes(ctx -> set(ctx.getSource().getPlayerOrException(), ByteEntity.CommandMode.MINING, "Чепушило ищет камень и руды. Дай ему кирку!")))
            .then(Commands.literal("inventory").executes(ctx -> showInventory(ctx.getSource().getPlayerOrException())))
        );
    }
    private static int showInventory(ServerPlayer player) {
        var companions = player.serverLevel().getEntitiesOfClass(ByteEntity.class, player.getBoundingBox().inflate(24));
        if (companions.isEmpty()) { player.sendSystemMessage(Component.literal("Рядом нет Чепушило.")); return 0; }
        companions.sort((a,b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
        player.sendSystemMessage(Component.literal(companions.get(0).getInventorySummary()));
        return Command.SINGLE_SUCCESS;
    }
    private static int set(ServerPlayer player, ByteEntity.CommandMode mode, String message) {
        var companions = player.serverLevel().getEntitiesOfClass(ByteEntity.class, player.getBoundingBox().inflate(24));
        if (companions.isEmpty()) { player.sendSystemMessage(Component.literal("Рядом нет Чепушило.")); return 0; }
        companions.sort((a,b) -> Double.compare(a.distanceToSqr(player), b.distanceToSqr(player)));
        companions.get(0).setCommandMode(mode);
        player.sendSystemMessage(Component.literal(message));
        return Command.SINGLE_SUCCESS;
    }
}
