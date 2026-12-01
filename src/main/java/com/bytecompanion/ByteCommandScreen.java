package com.bytecompanion;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class ByteCommandScreen extends Screen {
    public ByteCommandScreen() { super(Component.literal("Команды Чепушило")); }
    @Override protected void init() {
        int w = 170, x = (this.width - w) / 2, y = this.height / 2 - 48;
        addRenderableWidget(Button.builder(Component.literal("Следуй за мной"), b -> send("follow")).bounds(x, y, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Стой на месте"), b -> send("stay")).bounds(x, y + 25, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Режим охраны"), b -> send("guard")).bounds(x, y + 50, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Добывай ресурсы"), b -> send("mine")).bounds(x, y + 75, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Инвентарь"), b -> send("inventory")).bounds(x, y + 100, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose()).bounds(x, y + 125, w, 20).build());
    }
    private void send(String command) {
        if (minecraft != null && minecraft.player != null) minecraft.player.connection.sendCommand("byte " + command);
        onClose();
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, "ЧЕПУШИЛО — ПРИКАЗЫ", width / 2, height / 2 - 85, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    @Override public boolean isPauseScreen() { return false; }
}
