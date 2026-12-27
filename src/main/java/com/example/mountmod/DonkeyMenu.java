package com.example.mountmod;

import java.util.List;

import com.example.mountmod.mixin.CraftingMenuInvoker;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The player's own inventory screen plus a donkey's or mule's saddle and chest. */
public class DonkeyMenu extends AbstractCraftingMenu {
    // Slots 0-45 are numbered as in InventoryMenu; vanilla's crafting update requires the result in slot 0.
    public static final int SADDLE_SLOT = InventoryMenu.SHIELD_SLOT + 1;
    public static final int CHEST_START = SADDLE_SLOT + 1;
    /** X offset of the mount's half of the screen. */
    public static final int MOUNT_X = 178;

    private static final Identifier SADDLE_ICON = Identifier.withDefaultNamespace("container/slot/saddle");
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Identifier[] ARMOR_ICONS = {
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
            InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
    };

    public final AbstractHorse mount;
    private final Container chest;
    private final Player owner;

    public DonkeyMenu(int containerId, Inventory inventory, Container chest, AbstractHorse mount) {
        super(MountMod.DONKEY_MENU.get(), containerId, 2, 2);
        this.mount = mount;
        this.chest = chest;
        this.owner = inventory.player;

        this.addResultSlot(this.owner, 154, 28);
        this.addCraftingGridSlots(98, 18);
        for (int i = 0; i < ARMOR.length; i++) {
            this.addSlot(new ArmorSlot(inventory, this.owner, ARMOR[i], 39 - i, 8, 8 + i * 18, ARMOR_ICONS[i]));
        }
        this.addStandardInventorySlots(inventory, 8, 84);
        this.addSlot(new OffhandSlot(inventory));

        this.addSlot(new ArmorSlot(mount.createEquipmentSlotContainer(EquipmentSlot.SADDLE), mount, EquipmentSlot.SADDLE, 0, MOUNT_X + 8, 18, SADDLE_ICON));
        for (int i = 0; i < chest.getContainerSize(); i++) {
            this.addSlot(new Slot(chest, i, MOUNT_X + 8 + i % 5 * 18, 84 + i / 5 * 18, Slot.Section.CONTAINER));
        }
    }

    static DonkeyMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        AbstractHorse mount = (AbstractHorse) inventory.player.level().getEntity(data.readVarInt());
        int chestSize = AbstractMountInventoryMenu.getInventorySize(data.readVarInt());
        return new DonkeyMenu(containerId, inventory, new SimpleContainer(chestSize), mount);
    }

    public static void open(ServerPlayer player, AbstractHorse mount, Container chest) {
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return mount.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                return new DonkeyMenu(containerId, inventory, chest, mount);
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf data) {
                data.writeVarInt(mount.getId());
                data.writeVarInt(mount.getInventoryColumns());
            }
        });
    }

    public boolean hasChest() {
        return this.chest.getContainerSize() > 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return !this.mount.hasInventoryChanged(this.chest)
                && this.chest.stillValid(player)
                && this.mount.isAlive()
                && player.isWithinEntityInteractionRange(this.mount, 4.0);
    }

    @Override
    public void slotsChanged(Container container) {
        if (this.owner.level() instanceof ServerLevel level) {
            CraftingMenuInvoker.mountmod$slotChangedCraftingGrid(this, level, this.owner, this.craftSlots, this.resultSlots, null);
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.resultSlots.clearContent();
        if (!player.level().isClientSide()) {
            this.clearContainer(player, this.craftSlots);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!this.moveToOtherSection(player, slotIndex, stack) || stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }

        if (slotIndex == InventoryMenu.RESULT_SLOT) {
            slot.onQuickCraft(stack, original);
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, original);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        if (slotIndex == InventoryMenu.RESULT_SLOT) {
            // A craft is all or nothing, so whatever did not fit is dropped, as in the vanilla inventory.
            player.drop(stack, false, Prediction.PREDICTED);
        }
        return original;
    }

    private boolean moveToOtherSection(Player player, int slotIndex, ItemStack stack) {
        int inventoryStart = InventoryMenu.INV_SLOT_START;
        int hotbarStart = InventoryMenu.USE_ROW_SLOT_START;
        int hotbarEnd = InventoryMenu.USE_ROW_SLOT_END;
        if (slotIndex < inventoryStart || slotIndex >= hotbarEnd) {
            // As in vanilla, crafting results and the mount's items fill the hotbar first.
            boolean backwards = slotIndex == InventoryMenu.RESULT_SLOT || slotIndex >= SADDLE_SLOT;
            return this.moveItemStackTo(stack, inventoryStart, hotbarEnd, backwards);
        }

        // Empty equipment slots first, then the chest, then between the inventory and the hotbar.
        return this.moveItemStackTo(stack, InventoryMenu.ARMOR_SLOT_START, InventoryMenu.ARMOR_SLOT_END, false)
                || this.moveItemStackTo(stack, SADDLE_SLOT, CHEST_START, false)
                || player.getEquipmentSlotForItem(stack) == EquipmentSlot.OFFHAND
                        && this.moveItemStackTo(stack, InventoryMenu.SHIELD_SLOT, SADDLE_SLOT, false)
                || this.moveItemStackTo(stack, CHEST_START, this.slots.size(), false)
                || (slotIndex < hotbarStart
                        ? this.moveItemStackTo(stack, hotbarStart, hotbarEnd, false)
                        : this.moveItemStackTo(stack, inventoryStart, hotbarStart, false));
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != this.resultSlots && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public Slot getResultSlot() {
        return this.slots.get(InventoryMenu.RESULT_SLOT);
    }

    @Override
    public List<Slot> getInputGridSlots() {
        return this.slots.subList(InventoryMenu.CRAFT_SLOT_START, InventoryMenu.CRAFT_SLOT_END);
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    protected Player owner() {
        return this.owner;
    }

    /** Same as the anonymous offhand slot in InventoryMenu. */
    private static class OffhandSlot extends Slot {
        private final Player owner;

        OffhandSlot(Inventory inventory) {
            super(inventory, Inventory.SLOT_OFFHAND, 77, 62, Slot.Section.EQUIPMENT);
            this.owner = inventory.player;
        }

        @Override
        public void setByPlayer(ItemStack stack, ItemStack previous) {
            this.owner.onEquipItem(EquipmentSlot.OFFHAND, previous, stack);
            super.setByPlayer(stack, previous);
        }

        @Override
        public Identifier getNoItemIcon() {
            return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
        }

        @Override
        public Component getNarrationName() {
            return Component.translatable("narration.slot.name.offhand");
        }
    }
}
