package dev.tonyd365.stagedesk.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The free mouse pointer of the screen view: no background, no pause; clicks and the wheel go to the monitors. */
public class MonitorScreen extends Screen {

    public MonitorScreen() {
        super(Component.literal("StageDesk"));
    }

    private double nx(double x) {
        return x / width * 2 - 1;
    }

    private double ny(double y) {
        return 1 - y / height * 2;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 || button == 1) {
            // a left click on the command line box starts keyboard typing there; any other click ends it
            if (button == 0 && MonitorView.onCommandLine(nx(x), ny(y))) {
                return true;
            }
            CommandTyping.stop();
            dragKind = button == 0 ? MonitorView.kind(nx(x), ny(y)) : "";
            dragFlag = button == 0 && MonitorView.drags(nx(x), ny(y));
            MonitorView.send(nx(x), ny(y), 0, button == 1);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    /** The control a left press started on; pads and charts follow the pointer while the button is held. */
    private String dragKind = "";
    /** The control under the press is marked DRAG in its tab's box tree. */
    private boolean dragFlag;
    private long lastDrag;

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && dragFlag) {
            long now = System.currentTimeMillis();
            if (now - lastDrag >= 40 && MonitorView.kind(nx(x), ny(y)).equals(dragKind)) {
                lastDrag = now;
                MonitorView.send(nx(x), ny(y), 0, false);
            }
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragKind = "";
        dragFlag = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        return CommandTyping.charTyped(c) || super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && CommandTyping.active()) {
            CommandTyping.stop(); // the first Esc stops typing, the next leaves the view
            return true;
        }
        return CommandTyping.keyPressed(key, mods) || super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (delta != 0) {
            MonitorView.send(nx(x), ny(y), delta > 0 ? 1 : -1);
        }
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
        String hover = MonitorView.hover(nx(mx), ny(my));
        String hint = CommandTyping.active() ? "Typing: words + Space, Enter ends, Esc stops" : "Esc";
        g.drawString(font, hint, width - font.width(hint) - 6, 6, 0x80FFFFFF);
        if (hover != null && !hover.isEmpty()) {
            g.drawString(font, hover, 6, height - 14, 0xFFF0A030);
        }
    }

    @Override
    public void resize(net.minecraft.client.Minecraft mc, int w, int h) {
        super.resize(mc, w, h);
        MonitorView.refit();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        MonitorView.exit();
    }
}
