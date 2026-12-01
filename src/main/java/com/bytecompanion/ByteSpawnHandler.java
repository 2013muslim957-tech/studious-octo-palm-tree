package com.bytecompanion;

import com.bytecompanion.entity.ByteEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Spawns one BYTE companion near each player on their first login.
 * The flag is stored in the player's persistent NBT data.
 */
@Mod.EventBusSubscriber(modid = ByteCompanionMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ByteSpawnHandler {
    private static final String SPAWNED_TAG = "bytecompanion_spawned_v1";

    private ByteSpawnHandler() {}

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (player.getPersistentData().getBoolean(SPAWNED_TAG)) return;

        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();

        // Try several nearby positions to avoid spawning inside the player.
        int[][] offsets = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {4, 2}, {-4, -2}};
        for (int[] offset : offsets) {
            BlockPos candidate = origin.offset(offset[0], 0, offset[1]);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, candidate);

            ByteEntity byteEntity = ByteCompanionMod.BYTE.get().create(level);
            if (byteEntity == null) continue;

            byteEntity.moveTo(surface.getX() + 0.5D, surface.getY(), surface.getZ() + 0.5D,
                    player.getYRot(), 0.0F);
            if (level.noCollision(byteEntity)) {
                if (level.addFreshEntity(byteEntity)) {
                    player.getPersistentData().putBoolean(SPAWNED_TAG, true);
                    return;
                }
            }
            byteEntity.discard();
        }

        // Do not mark as spawned if all nearby positions were blocked.
    }
}
