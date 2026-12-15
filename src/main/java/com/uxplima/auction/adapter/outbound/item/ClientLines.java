package com.uxplima.auction.adapter.outbound.item;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import org.bukkit.Registry;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;

import com.uxplima.uxmlib.item.Tooltips;
import org.jspecify.annotations.Nullable;

public final class ClientLines {

    private static final String NAMESPACE = "minecraft";

    private volatile Set<DataComponentType> hidden;

    private ClientLines(Set<DataComponentType> hidden) {
        this.hidden = Set.copyOf(hidden);
    }

    public static ClientLines everything() {
        return new ClientLines(Set.of());
    }

    public static ClientLines of(List<String> names, Consumer<String> unknown) {
        ClientLines lines = new ClientLines(Set.of());
        lines.quiet(names, unknown);
        return lines;
    }

    public void quiet(List<String> names, Consumer<String> unknown) {
        Objects.requireNonNull(names, "names");
        Objects.requireNonNull(unknown, "unknown");
        Registry<DataComponentType> registry =
                RegistryAccess.registryAccess().getRegistry(RegistryKey.DATA_COMPONENT_TYPE);
        Set<DataComponentType> found = new LinkedHashSet<>();
        for (String name : names) {
            DataComponentType type = type(registry, name);
            if (type == null) {
                unknown.accept(name);
            } else {
                found.add(type);
            }
        }
        hidden = Set.copyOf(found);
    }

    public void applyTo(ItemStack item) {
        Objects.requireNonNull(item, "item");
        Set<DataComponentType> quiet = hidden;
        if (!quiet.isEmpty()) {
            Tooltips.hide(item, quiet);
        }
    }

    private static @Nullable DataComponentType type(Registry<DataComponentType> registry, String name) {
        String written = name.trim().toLowerCase(Locale.ROOT);
        try {
            return registry.get(written.indexOf(':') < 0 ? Key.key(NAMESPACE, written) : Key.key(written));
        } catch (InvalidKeyException notAKey) {
            return null;
        }
    }
}
