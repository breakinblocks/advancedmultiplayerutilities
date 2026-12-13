package com.breakinblocks.amu.data;

import com.breakinblocks.amu.util.ContainerTransfer;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public final class KitManager {
    private static final Map<String, Kit> KITS = new HashMap<>();

    private KitManager() {}

    public static void load(NBTTagCompound tag) {
        KITS.clear();
        for (Object keyObject : tag.func_150296_c()) {
            String key = (String) keyObject;
            KITS.put(key, Kit.read(key, tag.getCompoundTag(key)));
        }
    }

    public static NBTTagCompound save() {
        NBTTagCompound tag = new NBTTagCompound();
        for (Map.Entry<String, Kit> entry : KITS.entrySet()) {
            tag.setTag(entry.getKey(), entry.getValue().write());
        }
        return tag;
    }

    public static void clear() {
        KITS.clear();
    }

    public static Optional<Kit> get(String name) {
        return Optional.ofNullable(KITS.get(name));
    }

    public static Kit require(String name) throws KitException {
        Kit kit = KITS.get(name);
        if (kit == null) {
            throw new KitException(Translations.translatable("amu.kit.no_such_kit", name));
        }
        return kit;
    }

    public static Collection<Kit> all() {
        return Collections.unmodifiableCollection(KITS.values());
    }

    public static void give(String name, EntityPlayerMP player) throws KitException {
        Kit kit = require(name);
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data != null) {
            kit.giveTo(player, data, true);
        }
    }

    public static void delete(String name) throws KitException {
        if (KITS.remove(name) == null) {
            throw new KitException(Translations.translatable("amu.kit.no_such_kit", name));
        }
        PlayerDataStore.forEach(data -> data.setKitUseTime(name, 0L));
        WorldData.markDirty();
    }

    public static void createFromPlayer(String name, EntityPlayerMP player, long cooldown, boolean hotbarOnly)
            throws KitException {
        List<ItemStack> source = new ArrayList<>();
        int count = hotbarOnly ? 9 : player.inventory.mainInventory.length;
        for (int i = 0; i < count; i++) {
            source.add(player.inventory.mainInventory[i]);
        }
        create(name, cooldown, source);
    }

    public static void createFromBlock(String name, World world, int x, int y, int z, int side, long cooldown)
            throws KitException {
        if (!ContainerTransfer.hasInventory(world, x, y, z, side)) {
            throw new KitException(Translations.translatable("amu.kit.no_inventory"));
        }
        create(name, cooldown, ContainerTransfer.getItems(world, x, y, z, side));
    }

    private static void create(String name, long cooldown, List<ItemStack> source) throws KitException {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : source) {
            if (stack != null && stack.stackSize > 0) {
                items.add(stack.copy());
            }
        }
        if (items.isEmpty()) {
            throw new KitException(Translations.translatable("amu.kit.no_items"));
        }
        put(new Kit(name, items, cooldown, false), false);
    }

    public static void put(Kit kit, boolean overwrite) throws KitException {
        if (!overwrite && KITS.containsKey(kit.name())) {
            throw new KitException(Translations.translatable("amu.kit.already_exists", kit.name()));
        }
        KITS.put(kit.name(), kit);
        WorldData.markDirty();
    }
}
