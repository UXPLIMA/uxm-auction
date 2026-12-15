package com.uxplima.auction.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.auction.adapter.inbound.gui.Tickets;

public final class HouseListeners implements Listener {

    private final Tickets tickets;

    public HouseListeners(Tickets tickets) {
        this.tickets = Objects.requireNonNull(tickets, "tickets");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent leaving) {
        tickets.forget(leaving.getPlayer().getUniqueId());
    }
}
