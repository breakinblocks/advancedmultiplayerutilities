package com.breakinblocks.amu.data;

import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class KitManager {
    public static final SimpleCommandExceptionType UNSUPPORTED_INVENTORY =
            new SimpleCommandExceptionType(Translations.translatable("amu.kit.unsupported_inventory"));
    public static final SimpleCommandExceptionType NO_ITEMS =
            new SimpleCommandExceptionType(Translations.translatable("amu.kit.no_items"));
    public static final SimpleCommandExceptionType NOT_ENOUGH_SPACE =
            new SimpleCommandExceptionType(Translations.translatable("amu.kit.not_enough_space"));
    public static final SimpleCommandExceptionType NOT_LOOKING_AT_BLOCK =
            new SimpleCommandExceptionType(Translations.translatable("amu.kit.not_looking_at_block"));
    public static final SimpleCommandExceptionType NO_INVENTORY =
            new SimpleCommandExceptionType(Translations.translatable("amu.kit.no_inventory"));
    public static final DynamicCommandExceptionType NO_SUCH_KIT =
            new DynamicCommandExceptionType(name -> Translations.translatable("amu.kit.no_such_kit", name));
    public static final DynamicCommandExceptionType ALREADY_EXISTS =
            new DynamicCommandExceptionType(name -> Translations.translatable("amu.kit.already_exists", name));
    public static final DynamicCommandExceptionType NO_PERMISSION =
            new DynamicCommandExceptionType(name -> Translations.translatable("amu.kit.no_permission", name));
    public static final Dynamic2CommandExceptionType ONE_TIME_ONLY = new Dynamic2CommandExceptionType(
            (name, player) -> Translations.translatable("amu.kit.one_time_only", name, player));
    public static final Dynamic2CommandExceptionType ON_COOLDOWN = new Dynamic2CommandExceptionType(
            (name, remaining) -> Translations.translatable("amu.kit.on_cooldown", name, remaining));

    private static final Map<String, Kit> KITS = new HashMap<>();

    private KitManager() {}

    public static void load(CompoundTag tag, HolderLookup.Provider provider) {
        KITS.clear();
        for (String key : tag.keySet()) {
            KITS.put(key, Kit.read(key, tag.getCompoundOrEmpty(key), provider));
        }
    }

    public static CompoundTag save(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        KITS.forEach((name, kit) -> tag.put(name, kit.write(provider)));
        return tag;
    }

    public static void clear() {
        KITS.clear();
    }

    public static Optional<Kit> get(String name) {
        return Optional.ofNullable(KITS.get(name));
    }

    public static Kit require(String name) throws CommandSyntaxException {
        Kit kit = KITS.get(name);
        if (kit == null) {
            throw NO_SUCH_KIT.create(name);
        }
        return kit;
    }

    public static Collection<Kit> all() {
        return Collections.unmodifiableCollection(KITS.values());
    }

    public static void give(String name, ServerPlayer player) throws CommandSyntaxException {
        Kit kit = require(name);
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data != null) {
            kit.giveTo(player, data, true);
        }
    }

    public static void delete(String name) throws CommandSyntaxException {
        if (KITS.remove(name) == null) {
            throw NO_SUCH_KIT.create(name);
        }
        PlayerDataStore.forEach(data -> data.setKitUseTime(name, 0L));
        WorldData.markDirty();
    }

    public static void createFromPlayer(String name, ServerPlayer player, long cooldown, boolean hotbarOnly)
            throws CommandSyntaxException {
        List<ItemStack> source = new ArrayList<>();
        int count =
                hotbarOnly ? 9 : player.getInventory().getNonEquipmentItems().size();
        for (int i = 0; i < count; i++) {
            source.add(player.getInventory().getItem(i));
        }
        create(name, cooldown, source);
    }

    public static void createFromBlock(String name, Level level, BlockPos pos, Direction side, long cooldown)
            throws CommandSyntaxException {
        if (!Services.ITEMS.hasInventory(level, pos, side)) {
            throw NO_INVENTORY.create();
        }
        create(name, cooldown, Services.ITEMS.getItems(level, pos, side));
    }

    private static void create(String name, long cooldown, List<ItemStack> source) throws CommandSyntaxException {
        List<ItemStack> items = source.stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
        if (items.isEmpty()) {
            throw NO_ITEMS.create();
        }
        put(new Kit(name, items, cooldown, false), false);
    }

    public static void put(Kit kit, boolean overwrite) throws CommandSyntaxException {
        if (!overwrite && KITS.containsKey(kit.name())) {
            throw ALREADY_EXISTS.create(kit.name());
        }
        KITS.put(kit.name(), kit);
        WorldData.markDirty();
    }
}
