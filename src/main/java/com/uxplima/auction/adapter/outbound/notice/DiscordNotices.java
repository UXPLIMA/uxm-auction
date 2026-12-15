package com.uxplima.auction.adapter.outbound.notice;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public final class DiscordNotices implements Notices {

    @FunctionalInterface
    public interface Away {
        void run(Runnable work);
    }

    public record Lines(String url, String listing, String sale, String admin) {

        public Lines {
            Objects.requireNonNull(url, "url");
            Objects.requireNonNull(listing, "listing");
            Objects.requireNonNull(sale, "sale");
            Objects.requireNonNull(admin, "admin");
        }
    }

    public record Floors(Map<String, Money> listings, Map<String, Money> sales) {

        public Floors {
            listings = Map.copyOf(listings);
            sales = Map.copyOf(sales);
        }

        public static Floors none() {
            return new Floors(Map.of(), Map.of());
        }
    }

    private final Post post;
    private final Away away;
    private final MoneyWords money;
    private final Lines lines;
    private final Floors floors;

    public DiscordNotices(Post post, Away away, MoneyWords money, Lines lines, Floors floors) {
        this.post = Objects.requireNonNull(post, "post");
        this.away = Objects.requireNonNull(away, "away");
        this.money = Objects.requireNonNull(money, "money");
        this.lines = Objects.requireNonNull(lines, "lines");
        this.floors = Objects.requireNonNull(floors, "floors");
    }

    @Override
    public void listed(Listing listing) {
        Objects.requireNonNull(listing, "listing");
        Money worth = listing.unitPrice().times(listing.amount());
        if (isUnder(floors.listings(), worth)) {
            return;
        }
        send(lines.listing()
                .replace("{amount}", String.valueOf(listing.amount()))
                .replace("{item}", listing.item().plainName())
                .replace("{price}", money.ofServer(listing.unitPrice()))
                .replace("{total}", money.ofServer(worth))
                .replace("{seller}", listing.seller().displayName())
                .replace("{kind}", listing.kind().name()));
    }

    @Override
    public void sold(Listing listing, int units, Money total, String buyer) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(buyer, "buyer");
        if (isUnder(floors.sales(), total)) {
            return;
        }
        send(lines.sale()
                .replace("{amount}", String.valueOf(units))
                .replace("{item}", listing.item().plainName())
                .replace("{total}", money.ofServer(total))
                .replace("{seller}", listing.seller().displayName())
                .replace("{buyer}", buyer));
    }

    @Override
    public void operator(String who, String move, String about) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(move, "move");
        Objects.requireNonNull(about, "about");
        send(lines.admin().replace("{who}", who).replace("{move}", move).replace("{about}", about));
    }

    private boolean isUnder(Map<String, Money> floors, Money worth) {
        Optional<Money> floor = Optional.ofNullable(floors.get(worth.currency().value()));
        return floor.isPresent() && !worth.isAtLeast(floor.get());
    }

    private void send(String text) {
        String body = "{\"content\":" + quoted(text) + "}";
        away.run(() -> post.to(lines.url(), body));
    }

    static String quoted(String text) {
        StringBuilder written = new StringBuilder(text.length() + 2).append('"');
        for (int at = 0; at < text.length(); at++) {
            char letter = text.charAt(at);
            switch (letter) {
                case '"' -> written.append("\\\"");
                case '\\' -> written.append("\\\\");
                case '\n' -> written.append("\\n");
                case '\r' -> written.append("\\r");
                case '\t' -> written.append("\\t");
                default -> {
                    if (letter < 0x20) {
                        written.append(String.format("\\u%04x", (int) letter));
                    } else {
                        written.append(letter);
                    }
                }
            }
        }
        return written.append('"').toString();
    }
}
