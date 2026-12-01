package com.bytecompanion;

import com.bytecompanion.entity.ByteEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** A player-shaped renderer for BYTE using the mod's 64x64 skin. */
public class ByteRenderer extends MobRenderer<ByteEntity, PlayerModel<ByteEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(ByteCompanionMod.MODID, "textures/entity/byte_skin.png");

    public ByteRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(ByteEntity entity) {
        return TEXTURE;
    }
}
