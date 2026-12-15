package com.uxplima.auction.adapter.outbound.item;

import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.auction.application.port.ItemDelivery;
import com.uxplima.uxmlib.scheduler.OnlinePlayers;
import com.uxplima.uxmlib.scheduler.RegionCall;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;

public final class BukkitDelivery implements ItemDelivery {

    private final Scheduler scheduler;
    private final OnlinePlayers players;
    private final ItemCodec codec;

    public BukkitDelivery(Scheduler scheduler, OnlinePlayers players, ItemCodec codec) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public boolean give(UUID player, byte[] itemData, int units) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(itemData, "itemData");
        if (units < 1) {
            return false;
        }
        return players.byId(player)
                .flatMap(online -> RegionCall.on(scheduler, online, () -> deliver(online, itemData, units)))
                .orElse(false);
    }

    private boolean deliver(Player online, byte[] itemData, int units) {
        ItemStack template = codec.decode(itemData);
        if (template.isEmpty()) {
            return false;
        }
        if (roomFor(online, template) < units) {
            return false;
        }
        for (ItemStack stack : stacks(template, units)) {
            HashMap<Integer, ItemStack> left =
                    new HashMap<>(online.getInventory().addItem(stack));
            for (ItemStack rest : left.values()) {
                online.getWorld().dropItemNaturally(online.getLocation(), rest);
            }
        }
        return true;
    }

    private static int roomFor(Player online, ItemStack template) {
        int max = Math.max(1, template.getMaxStackSize());
        int room = 0;
        for (@Nullable ItemStack slot : online.getInventory().getStorageContents()) {
            if (slot == null || slot.isEmpty()) {
                room += max;
            } else if (slot.isSimilar(template)) {
                room += Math.max(0, max - slot.getAmount());
            }
        }
        return room;
    }

    private static ItemStack[] stacks(ItemStack template, int units) {
        int[] sizes = Stacks.split(Math.max(1, template.getMaxStackSize()), units);
        ItemStack[] built = new ItemStack[sizes.length];
        for (int index = 0; index < sizes.length; index++) {
            ItemStack stack = template.clone();
            stack.setAmount(sizes[index]);
            built[index] = stack;
        }
        return built;
    }
}
