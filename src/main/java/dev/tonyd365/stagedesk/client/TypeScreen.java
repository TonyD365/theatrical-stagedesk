package dev.tonyd365.stagedesk.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Holds the keyboard while typing on a desk's command line from the normal view (Esc or Enter-less clicks leave it). */
public class TypeScreen extends Screen {

    public TypeScreen() {
        super(Component.literal("StageDesk command line"));
    }

    @Override
    public boolean charTyped(char c, int mods) {
        return CommandTyping.charTyped(c) || super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            CommandTyping.stop();
            onClose();
            return true;
        }
        return CommandTyping.keyPressed(key, mods) || super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        CommandTyping.stop();
        onClose();
        return true;
    }

    //? if <1.20 {
    /*@Override
    public void render(com.mojang.blaze3d.vertex.PoseStack pose, int mx, int my, float partial) {
        render(new GuiGraphics(pose), mx, my, partial);
    }

    *///?} else
    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        String hint = "Typing on the command line: words + Space, Enter ends, Esc stops";
        g.drawString(font, hint, (width - font.width(hint)) / 2, height - 30, 0xFFF0A030);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        CommandTyping.stop();
    }
}
