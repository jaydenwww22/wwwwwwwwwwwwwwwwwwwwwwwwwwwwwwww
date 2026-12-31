package dev.killsound;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static final int W = 220, H = 150;
    private final Screen parent;

    public MenuScreen(Screen parent) {
        super(Component.literal("Haircut Kill Sound"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = (width - W) / 2 + 15, y = (height - H) / 2 + 36, w = W - 30;

        addRenderableWidget(Button.builder(state(), b -> {
            KillSoundMod.config.enabled = !KillSoundMod.config.enabled;
            b.setMessage(state());
        }).bounds(x, y, w, 20).build());

        addRenderableWidget(new AbstractSliderButton(x, y + 25, w, 20, Component.empty(), KillSoundMod.config.volume) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Component.literal("Lautstärke: " + Math.round(value * 100) + " %"));
            }

            @Override
            protected void applyValue() {
                KillSoundMod.config.volume = (float) value;
            }
        });

        addRenderableWidget(Button.builder(Component.literal("♪ Sound testen"), b -> KillSoundMod.play())
                .bounds(x, y + 50, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
                .bounds(x, y + 80, w, 20).build());
    }

    private static Component state() {
        return Component.literal(KillSoundMod.config.enabled ? "§a● Kill-Sound: AN" : "§c● Kill-Sound: AUS");
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x, y, x + W, y + H, 0xE0151821);
        g.fill(x, y, x + W, y + 3, 0xFFFFB020);
        g.drawCenteredString(font, "✂ Haircut Kill Sound ✂", width / 2, y + 16, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        KillSoundMod.config.save();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
