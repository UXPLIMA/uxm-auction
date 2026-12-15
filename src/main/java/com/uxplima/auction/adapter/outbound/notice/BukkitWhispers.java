package com.uxplima.auction.adapter.outbound.notice;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;

import net.kyori.adventure.audience.Audience;

import com.uxplima.auction.adapter.inbound.answer.Answer;
import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.application.port.Whispers;
import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public final class BukkitWhispers implements Whispers {

    @FunctionalInterface
    public interface Online {

        Optional<Audience> byId(UUID player);
    }

    private final Online online;
    private final Answers answers;
    private final Reports reports;

    public BukkitWhispers(Online online, Answers answers, Reports reports) {
        this.online = Objects.requireNonNull(online, "online");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    public static Online ofServer() {
        return player -> Optional.ofNullable(Bukkit.getPlayer(player));
    }

    @Override
    public void beaten(UUID bidder, Money leading) {
        Objects.requireNonNull(bidder, "bidder");
        Objects.requireNonNull(leading, "leading");
        say(bidder, answers.forBeaten(leading));
    }

    @Override
    public void won(UUID bidder, Listing listing) {
        Objects.requireNonNull(bidder, "bidder");
        Objects.requireNonNull(listing, "listing");
        say(bidder, answers.forWinner());
    }

    @Override
    public void watched(UUID watcher, Listing listing) {
        Objects.requireNonNull(watcher, "watcher");
        Objects.requireNonNull(listing, "listing");
        say(watcher, answers.forWatched(listing));
    }

    private void say(UUID player, Answer line) {
        online.byId(player).ifPresent(who -> reports.send(who, line));
    }
}
