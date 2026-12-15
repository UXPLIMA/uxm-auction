package com.uxplima.auction.adapter.outbound.item;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.auction.application.port.HeldItem;
import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.uxmlib.scheduler.RegionCall;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BukkitHand implements HeldItem {

    private final Scheduler scheduler;
    private final Player player;
    private final ItemCodec codec;
    private final ListedItem described;
    private final ItemIdentity identity;
    private final int amount;

    private BukkitHand(
            Scheduler scheduler,
            Player player,
            ItemCodec codec,
            ListedItem described,
            ItemIdentity identity,
            int amount) {
        this.scheduler = scheduler;
        this.player = player;
        this.codec = codec;
        this.described = described;
        this.identity = identity;
        this.amount = amount;
    }

    public static Optional<BukkitHand> of(Scheduler scheduler, Player player, ItemCodec codec) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(codec, "codec");
        return RegionCall.on(scheduler, player, () -> {
                    ItemStack held = player.getInventory().getItemInMainHand();
                    if (held.isEmpty()) {
                        return Optional.<BukkitHand>empty();
                    }
                    return Optional.of(new BukkitHand(
                            scheduler, player, codec, codec.describe(held), codec.identity(held), held.getAmount()));
                })
                .flatMap(found -> found);
    }

    @Override
    public ListedItem describe() {
        return described;
    }

    @Override
    public int amount() {
        return amount;
    }

    @Override
    public Optional<byte[]> take(int units) {
        if (units < 1) {
            return Optional.empty();
        }
        return RegionCall.on(scheduler, player, () -> {
                    ItemStack held = player.getInventory().getItemInMainHand();
                    if (held.isEmpty() || held.getAmount() < units) {
                        return Optional.<byte[]>empty();
                    }
                    if (!codec.identity(held).equals(identity)) {
                        return Optional.<byte[]>empty();
                    }
                    ItemStack one = held.clone();
                    one.setAmount(1);
                    byte[] data = codec.encode(one);
                    int left = held.getAmount() - units;
                    if (left < 1) {
                        player.getInventory().setItemInMainHand(ItemStack.empty());
                    } else {
                        held.setAmount(left);
                        player.getInventory().setItemInMainHand(held);
                    }
                    return Optional.of(data);
                })
                .flatMap(found -> found);
    }
}
