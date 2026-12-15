package com.uxplima.auction.adapter.inbound.answer;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.auction.adapter.outbound.PluginSettings;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class ConfiguredMoments implements MomentRunner {

    private static final String KEY_MARK = "@";

    private static final String THIS_LINE = "@line";

    private static final String BROADCAST = "[broadcast]";

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final PluginSettings settings;
    private final Wallet wallet;
    private final Styler styler;

    public ConfiguredMoments(
            Server server,
            Scheduler scheduler,
            Messages messages,
            PluginSettings settings,
            Wallet wallet,
            Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public boolean run(Audience viewer, Answer answer, TagResolver[] values) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(values, "values");
        if (answer.moment().isEmpty() || !(viewer instanceof Player player)) {
            return false;
        }
        List<String> lines = settings.current().moments().of(answer.moment().get());
        scheduler.entity(player, () -> fire(player, answer, lines, values));
        return true;
    }

    private void fire(Player player, Answer answer, List<String> lines, TagResolver[] values) {
        if (lines.isEmpty()) {
            return;
        }
        ActionContext everybody = contextFor(player, server, player, answer, values);
        for (String line : lines) {
            if (namesAKey(line) && reachesEverybody(line)) {
                scheduler.global(() -> {
                    for (Player reader : server.getOnlinePlayers()) {
                        scheduler.entity(reader, () -> run(line, contextFor(player, reader, reader, answer, values)));
                    }
                });
                continue;
            }
            run(line, everybody);
        }
    }

    private void run(String line, ActionContext context) {
        try {
            ActionList.parse(List.of(line)).run(context);
        } catch (IllegalArgumentException unreadable) {
            server.getLogger()
                    .warning("This line of a moment cannot be read, so it did nothing: " + line + " ("
                            + unreadable.getMessage() + ")");
        } catch (ActionCostException unaffordable) {
            server.getLogger()
                    .fine("This line of a moment asked for a cost the player could not pay: " + line + " ("
                            + unaffordable.getMessage() + ")");
        }
    }

    private static MessageKey named(String path, Answer answer) {
        return ("@" + path).equals(THIS_LINE) ? answer.key() : MessageKey.of(path, path);
    }

    private static boolean namesAKey(String line) {
        int close = line.indexOf(']');
        return close >= 0 && line.substring(close + 1).strip().startsWith(KEY_MARK);
    }

    private static boolean reachesEverybody(String line) {
        int close = line.indexOf(']');
        return close >= 0 && line.substring(0, close + 1).strip().equals(BROADCAST);
    }

    private ActionContext contextFor(Player player, Audience room, Player reader, Answer answer, TagResolver[] values) {
        return ActionContext.builder(Operands.standard())
                .player(player)
                .style(line -> styler.tokens(line, messages.localeOf(reader)))
                .words(path ->
                        MiniMessage.miniMessage().serialize(messages.render(reader, named(path, answer), values)))
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast(room)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((shownTo, shownBar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .later(takesTheBarDown(player))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
