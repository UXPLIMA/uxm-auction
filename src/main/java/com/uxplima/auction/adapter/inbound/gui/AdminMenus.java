package com.uxplima.auction.adapter.inbound.gui;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.adapter.outbound.item.ItemCodec;
import com.uxplima.auction.application.RestoreItem;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.Transaction;
import com.uxplima.auction.domain.TransactionId;
import com.uxplima.auction.domain.TransactionKind;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.KnownPlayers;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;

public final class AdminMenus {

    public static final String LOG = "admin/log";

    public static final String LOG_LIST = "auction:log";

    public record Books(TransactionLog log, KnownPlayers players, ItemCodec codec) {

        public Books {
            Objects.requireNonNull(log, "log");
            Objects.requireNonNull(players, "players");
            Objects.requireNonNull(codec, "codec");
        }
    }

    public record Moves(RestoreItem restore, Notices notices) {

        public Moves {
            Objects.requireNonNull(restore, "restore");
            Objects.requireNonNull(notices, "notices");
        }
    }

    public record Log(String who, List<AuctionRow> lines) implements AuctionTokens.Window {

        public Log {
            Objects.requireNonNull(who, "who");
            lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        }

        @Override
        public Map<String, String> values() {
            return Map.of("who", who, "scope", who, "found", String.valueOf(lines.size()));
        }
    }

    private final Menus menus;
    private final Books books;
    private final Moves moves;
    private final MoneyWords money;
    private final Scheduler scheduler;
    private final Answers answers;
    private final Reports reports;

    public AdminMenus(
            MenuBindings bindings,
            Menus menus,
            Books books,
            Moves moves,
            MoneyWords money,
            Scheduler scheduler,
            Answers answers,
            Reports reports) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.books = Objects.requireNonNull(books, "books");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.money = Objects.requireNonNull(money, "money");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");

        Objects.requireNonNull(bindings, "bindings").action("auction:restore", this::restore);
        bindings.condition("log-empty", (ctx, args) -> read(ctx).lines().isEmpty());
        bindings.list(LOG_LIST, ctx -> read(ctx).lines());
    }

    public void openLog(Player operator, String who) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(who, "who");
        String asked = who.trim();
        scheduler.async(() -> {
            Optional<UUID> about = Optional.empty();
            if (!asked.isEmpty()) {
                about = books.players().byName(asked);
                if (about.isEmpty()) {
                    scheduler.entity(operator, () -> reports.send(operator, answers.forUnknownPlayer(asked)));
                    return;
                }
            }
            Log read = new Log(asked, lines(about.orElse(null), Instant.now()));
            scheduler.entity(operator, () -> {
                if (!operator.isOnline()) {
                    return;
                }
                show(operator, LOG, read);
            });
        });
    }

    public void open(Player viewer, String menu) {
        show(Objects.requireNonNull(viewer, "viewer"), Objects.requireNonNull(menu, "menu"), null);
    }

    List<AuctionRow> lines(@Nullable UUID about, Instant now) {
        List<Transaction> found =
                about == null ? books.log().recent(size()) : books.log().of(about, size());
        List<AuctionRow> rows = new ArrayList<>();
        for (Transaction line : found) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("id", line.id().toString());
            values.put("kind", words(line.kind().name()));
            values.put("reason", words(line.reason().name()));
            values.put("units", String.valueOf(line.units()));
            values.put("amount", line.amount().map(money::of).orElse(""));
            values.put("holding", line.amount().map(money::of).orElseGet(() -> line.units() + " " + itemName(line)));
            values.put(
                    "who",
                    books.players()
                            .nameOf(line.actor())
                            .orElse(line.actor().toString().substring(0, 8)));
            boolean restorable = line.holdsAnItem()
                    && line.kind() == TransactionKind.TAKEN
                    && line.restoredOn().isEmpty();
            values.put("restore", restorable ? "restore" : "none");
            values.put("time", Durations.format(since(line.happenedAt(), now)));
            values.put(
                    "restored",
                    line.restoredOn()
                            .map(when -> Durations.format(since(when, now)))
                            .orElse(""));
            rows.add(AuctionRow.of(values));
        }
        return List.copyOf(rows);
    }

    private String itemName(Transaction line) {
        try {
            return books.log()
                    .itemDataOf(line.id())
                    .map(data -> books.codec().decode(data))
                    .map(AdminMenus::named)
                    .orElse("");
        } catch (RuntimeException unreadable) {
            return "";
        }
    }

    private static String named(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            Component name = Objects.requireNonNull(meta.displayName());
            return MiniMessage.miniMessage()
                    .escapeTags(PlainTextComponentSerializer.plainText().serialize(name));
        }
        return "<lang:'" + stack.getType().translationKey() + "'>";
    }

    int size() {
        return menus.registeredSpec(LOG).map(Specs::listSlots).orElse(45);
    }

    private void show(Player viewer, String menu, @Nullable Object about) {
        if (menus.registeredSpec(menu).isEmpty()) {
            reports.send(viewer, answers.forMissingMenu(menu));
            return;
        }
        menus.open(viewer, menu, about);
    }

    private static Log read(MenuContext ctx) {
        Object about = ctx.subjectRaw().orElse(null);
        return about instanceof Log log ? log : new Log("", List.of());
    }

    private void restore(MenuActionContext ctx) {
        Player operator = ctx.player();
        String written = ctx.entry(AuctionRow.class).values().getOrDefault("id", "");
        UUID id;
        try {
            id = UUID.fromString(written.trim());
        } catch (IllegalArgumentException notAnId) {
            reports.send(operator, answers.forBadId());
            return;
        }
        scheduler.async(() -> {
            Instant now = Instant.now();
            RestoreItem.Restored answer = moves.restore().run(new TransactionId(id), now);
            if (answer instanceof RestoreItem.Restored.Back) {
                moves.notices().operator(operator.getName(), "restore", written.trim());
            }
            scheduler.entity(operator, () -> {
                if (!operator.isOnline()) {
                    return;
                }
                reports.send(operator, answers.forRestore(answer, now));
                openLog(operator, "");
            });
        });
    }

    private static String words(String name) {
        return name.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static Duration since(Instant moment, Instant now) {
        Duration passed = Duration.between(moment, now);
        return passed.isNegative() ? Duration.ZERO : passed;
    }
}
