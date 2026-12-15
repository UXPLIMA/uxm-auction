package com.uxplima.auction.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.auction.adapter.inbound.answer.Moment;
import com.uxplima.auction.adapter.outbound.config.ConfiguredFees;
import com.uxplima.auction.adapter.outbound.config.ConfiguredRules;
import com.uxplima.auction.adapter.outbound.config.LiveFees;
import com.uxplima.auction.adapter.outbound.config.LiveRules;
import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.Permissions;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

public final class PluginSettings {

    private static final String[] OPERATOR_LISTS = {
        "house.bidding.step",
        "house.price.minimum",
        "house.price.maximum",
        "webhook.least.listing",
        "webhook.least.sale"
    };

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        HoconConfig config = HoconConfig.load(file);
        boolean moved = renamed(config, "moments", "effects");
        moved = renamed(config, "network.server-id", "network.server-name") || moved;
        boolean added = config.mergeDefaults("config.conf", resources, OPERATOR_LISTS);
        if (moved && !added) {
            config.save();
        }
        return moved || added;
    }

    static boolean renamed(HoconConfig config, String from, String to) {
        ConfigurationNode old = config.nodeAt((Object[]) from.split("\\."));
        ConfigurationNode now = config.nodeAt((Object[]) to.split("\\."));
        if (old.virtual() || !now.virtual()) {
            return false;
        }
        now.from(old);
        Objects.requireNonNull(old.parent(), "parent").removeChild(old.key());
        return true;
    }

    public record Moments(Map<Moment, List<String>> lists) {

        public Moments {
            Objects.requireNonNull(lists, "lists");
            Map<Moment, List<String>> copied = new EnumMap<>(Moment.class);
            lists.forEach((moment, written) -> copied.put(moment, List.copyOf(written)));
            for (Moment moment : Moment.values()) {
                if (!copied.containsKey(moment)) {
                    throw new IllegalArgumentException("no list was read for the moment " + moment.id());
                }
            }
            lists = Collections.unmodifiableMap(copied);
        }

        public List<String> of(Moment moment) {
            Objects.requireNonNull(moment, "moment");
            return Objects.requireNonNull(lists.get(moment), moment.id());
        }
    }

    public record Snapshot(
            LanguageSettings language,
            ConfiguredRules rules,
            ConfiguredFees fees,
            Moments moments,
            boolean lockedAtStart) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(fees, "fees");
            Objects.requireNonNull(moments, "moments");
        }
    }

    private final Path file;

    private volatile Snapshot current;

    private final Permissions permissions;

    private final HouseRules rules = new LiveRules(() -> current().rules());
    private final FeeSchedule fees = new LiveFees(() -> current().fees());

    public PluginSettings(Path file, Permissions permissions) {
        this.file = Objects.requireNonNull(file, "file");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    public HouseRules rules() {
        return rules;
    }

    public FeeSchedule fees() {
        return fees;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        return new Snapshot(
                language(config),
                ConfiguredRules.read(config),
                ConfiguredFees.read(config, permissions),
                readMoments(config),
                config.getBoolean("house.locked", false));
    }

    private static final Map<Moment, List<String>> SHIPPED_MOMENTS = shippedMoments();

    private static Map<Moment, List<String>> shippedMoments() {
        Map<Moment, List<String>> shipped = new EnumMap<>(Moment.class);
        for (Moment moment : Moment.values()) {
            shipped.put(moment, List.of("[message] @line"));
        }
        shipped.put(Moment.LISTED_AND_SOLD, List.of("[message] @line", "[sound] entity.player.levelup 0.7 1.4"));
        shipped.put(Moment.AUCTION_SOLD, List.of("[message] @line", "[sound] entity.player.levelup 0.7 1.4"));
        shipped.put(Moment.AUCTION_WON, List.of("[message] @line", "[sound] entity.player.levelup 0.7 1.6"));
        return Collections.unmodifiableMap(shipped);
    }

    private static Moments readMoments(HoconConfig config) {
        Map<Moment, List<String>> read = new EnumMap<>(Moment.class);
        for (Moment moment : Moment.values()) {
            read.put(
                    moment,
                    config.nodeAt("effects", moment.id()).virtual()
                            ? SHIPPED_MOMENTS.get(moment)
                            : List.copyOf(config.getList("effects." + moment.id(), String.class)));
        }
        return new Moments(read);
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
