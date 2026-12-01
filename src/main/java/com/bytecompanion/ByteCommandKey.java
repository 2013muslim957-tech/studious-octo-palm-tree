package com.bytecompanion;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ByteCompanionMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ByteCommandKey {
    public static final KeyMapping OPEN_MENU = new KeyMapping("key.bytecompanion.commands", GLFW.GLFW_KEY_R, "key.categories.gameplay");
    private ByteCommandKey() {}
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent event) { event.register(OPEN_MENU); }

    @Mod.EventBusSubscriber(modid = ByteCompanionMod.MODID, value = Dist.CLIENT)
    public static final class ClientTick {
        @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            if (OPEN_MENU.consumeClick()) mc.setScreen(new ByteCommandScreen());
        }
    }
}
