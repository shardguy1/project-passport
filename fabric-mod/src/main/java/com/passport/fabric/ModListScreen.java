package com.passport.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.*;

public class ModListScreen extends Screen {
    private final List<ModEntry> mods;
    private int page = 0;
    private static final int MODS_PER_PAGE = 15;
    private static final int LINE_HEIGHT = 12;
    private static final int TOP_OFFSET = 40;

    public ModListScreen(String targetName, List<ModEntry> mods) {
        super(Component.literal("Mods of " + targetName));
        this.mods = mods;
    }

    @Override
    protected void init() {
        super.init();
        // Done button to close the screen
        this.addRenderableWidget(
                Button.builder(Component.literal("Done"), btn -> this.onClose())
                        .pos(this.width / 2 - 100, this.height - 30)
                        .width(200)
                        .build()
        );
        // Previous page button (if not already on the first page)
        if (page > 0) {
            this.addRenderableWidget(
                    Button.builder(Component.literal("<< Previous"), btn -> {
                        page--;
                        this.rebuildWidgets(); // Re-initialize the screen with new buttons
                    }).pos(10, this.height - 30).width(80).build()
            );
        }
        // Next page button (if there are more pages)
        if ((page + 1) * MODS_PER_PAGE < mods.size()) {
            this.addRenderableWidget(
                    Button.builder(Component.literal("Next >>"), btn -> {
                        page++;
                        this.rebuildWidgets();
                    }).pos(this.width - 90, this.height - 30).width(80).build()
            );
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // This call is essential to render the screen background, widgets, etc.
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        // Manually center the title by calculating the X position
        int titleWidth = this.font.width(this.title);
        int titleX = (this.width - titleWidth) / 2;
        graphics.text(this.font, this.title, titleX, 15, 0xFFFFFFFF, false);

        // Draw the mod list entries
        int y = TOP_OFFSET;
        int start = page * MODS_PER_PAGE;
        int end = Math.min(start + MODS_PER_PAGE, mods.size());
        for (int i = start; i < end; i++) {
            ModEntry mod = mods.get(i);
            // Highlight blacklisted mods with a red [!] prefix and red text color
            String line = (mod.blacklisted() ? "[!] " : "") + mod.name() + " (" + mod.id() + ")";
            // Use 0xAARRGGBB format for color (required for 1.21.6 and above)
            int color = mod.blacklisted() ? 0xFFFF5555 : 0xFF55FF55;
            graphics.text(this.font, line, 20, y, color, false);
            y += LINE_HEIGHT;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public record ModEntry(String id, String name, boolean blacklisted) {}
}