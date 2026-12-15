package com.uxplima.auction.adapter.outbound;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.auction.application.port.Permissions;
import org.jspecify.annotations.Nullable;

public final class BukkitPermissions implements Permissions {

    @Override
    public boolean has(UUID player, String node) {
        @Nullable Player online = Bukkit.getPlayer(player);
        return online != null && online.hasPermission(node);
    }
}
