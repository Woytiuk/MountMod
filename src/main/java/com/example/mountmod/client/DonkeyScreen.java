package com.example.mountmod.client;

import com.example.mountmod.DonkeyMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class DonkeyScreen extends AbstractContainerScreen<DonkeyMenu> {
    private static final Identifier MOUNT_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/horse.png");
    private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
    private static final Component CRAFTING = Component.translatable("container.crafting");
    private static final int LABEL_COLOR = 0xFF404040;
    private static final int EDGE = 7;
    // horse.png up to the end of its fifth inventory column, which doubles as the 5x3 chest.
    private static final int MOUNT_BODY_WIDTH = 97;

    public DonkeyScreen(DonkeyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DonkeyMenu.MOUNT_X + MOUNT_BODY_WIDTH + EDGE, DEFAULT_IMAGE_HEIGHT);
        this.titleLabelX = DonkeyMenu.MOUNT_X + 8;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int x = this.leftPos;
        int y = this.topPos;
        blit(graphics, INVENTORY_LOCATION, x, y, 0, 0, DEFAULT_IMAGE_WIDTH, DEFAULT_IMAGE_HEIGHT);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, x + 26, y + 8, x + 75, y + 78, 30.0F, 0.0625F, this.minecraft.player);

        int mountX = x + DonkeyMenu.MOUNT_X;
        int bodyHeight = this.menu.hasChest() ? 139 : 76;
        int rightU = DEFAULT_IMAGE_WIDTH - EDGE;
        int bottomV = DEFAULT_IMAGE_HEIGHT - EDGE;
        blit(graphics, MOUNT_TEXTURE, mountX, y, 0, 0, MOUNT_BODY_WIDTH, bodyHeight);
        blit(graphics, MOUNT_TEXTURE, mountX + MOUNT_BODY_WIDTH, y, rightU, 0, EDGE, bodyHeight);
        blit(graphics, MOUNT_TEXTURE, mountX, y + bodyHeight, 0, bottomV, MOUNT_BODY_WIDTH, EDGE);
        blit(graphics, MOUNT_TEXTURE, mountX + MOUNT_BODY_WIDTH, y + bodyHeight, rightU, bottomV, EDGE, EDGE);
        // Cover the empty chest frame baked into horse.png with the plain strip below it.
        graphics.blit(GuiPipeline.TEXTURED, MOUNT_TEXTURE, mountX + 79, y + 17, 79, 73, MOUNT_BODY_WIDTH - 79, 54, MOUNT_BODY_WIDTH - 79, 8,
                BACKGROUND_TEXTURE_WIDTH, BACKGROUND_TEXTURE_HEIGHT);
        graphics.blitSprite(GuiPipeline.TEXTURED, SLOT_SPRITE, mountX + 7, y + 17, 18, 18);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, mountX + 26, y + 18, mountX + 78, y + 70, 17.0F, 0.25F, this.menu.mount);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int width, int height) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, BACKGROUND_TEXTURE_WIDTH, BACKGROUND_TEXTURE_HEIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, CRAFTING, 97, this.titleLabelY, LABEL_COLOR, false);
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR, false);
    }
}
