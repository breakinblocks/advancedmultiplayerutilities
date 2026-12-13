package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.level.block.state.BlockState;

public final class VirtualStationCommands implements AMUCommand {
    public VirtualStationCommands() {}

    @FunctionalInterface
    private interface MenuFactory {
        AbstractContainerMenu create(int id, Inventory inventory, ServerPlayer player);
    }

    @Override
    public boolean enabled() {
        AMUConfig.Misc misc = AMUConfig.get().misc;
        return misc.anvil.enabled
                || misc.crafting.enabled
                || misc.smithing.enabled
                || misc.stonecutter.enabled
                || misc.enchanting.enabled
                || misc.grindstone.enabled
                || misc.loom.enabled
                || misc.cartography.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        AMUConfig.Misc misc = AMUConfig.get().misc;
        LiteralArgumentBuilder<CommandSourceStack> open = Commands.literal("open")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        if (misc.anvil.enabled) {
            open.then(station("anvil", "block.minecraft.anvil", VirtualAnvilMenu::new));
        }
        if (misc.crafting.enabled) {
            open.then(station("crafting", "block.minecraft.crafting_table", VirtualCraftingMenu::new));
        }
        if (misc.smithing.enabled) {
            open.then(station("smithing", "block.minecraft.smithing_table", VirtualSmithingMenu::new));
        }
        if (misc.stonecutter.enabled) {
            open.then(station("stonecutter", "block.minecraft.stonecutter", VirtualStonecutterMenu::new));
        }
        if (misc.enchanting.enabled) {
            open.then(station("enchanting", "block.minecraft.enchanting_table", VirtualEnchantmentMenu::new));
        }
        if (misc.grindstone.enabled) {
            open.then(station("grindstone", "block.minecraft.grindstone", VirtualGrindstoneMenu::new));
        }
        if (misc.loom.enabled) {
            open.then(station("loom", "block.minecraft.loom", VirtualLoomMenu::new));
        }
        if (misc.cartography.enabled) {
            open.then(station("cartography", "block.minecraft.cartography_table", VirtualCartographyMenu::new));
        }
        return List.of(open);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> station(
            String name, String titleKey, MenuFactory factory) {
        return Commands.literal(name).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> factory.create(id, inventory, player), Translations.translatable(titleKey)));
            return 1;
        });
    }

    private static ContainerLevelAccess access(ServerPlayer player) {
        return ContainerLevelAccess.create(player.level(), player.blockPosition());
    }

    private static final class VirtualAnvilMenu extends AnvilMenu {
        VirtualAnvilMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        protected boolean isValidBlock(BlockState state) {
            return true;
        }
    }

    private static final class VirtualSmithingMenu extends SmithingMenu {
        VirtualSmithingMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        protected boolean isValidBlock(BlockState state) {
            return true;
        }
    }

    private static final class VirtualCraftingMenu extends CraftingMenu {
        VirtualCraftingMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static final class VirtualStonecutterMenu extends StonecutterMenu {
        VirtualStonecutterMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static final class VirtualEnchantmentMenu extends EnchantmentMenu {
        VirtualEnchantmentMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static final class VirtualGrindstoneMenu extends GrindstoneMenu {
        VirtualGrindstoneMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static final class VirtualLoomMenu extends LoomMenu {
        VirtualLoomMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static final class VirtualCartographyMenu extends CartographyTableMenu {
        VirtualCartographyMenu(int id, Inventory inventory, ServerPlayer player) {
            super(id, inventory, access(player));
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
