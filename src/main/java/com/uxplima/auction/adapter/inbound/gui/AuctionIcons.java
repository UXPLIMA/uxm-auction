package com.uxplima.auction.adapter.inbound.gui;

import java.util.Locale;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.menu.providers.IconProvider;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import org.jspecify.annotations.Nullable;

/**
 * The icon of a row that is an item somebody listed.
 *
 * <p>Every window of the house draws things that already exist in the world: the item on the shelf, the item
 * in a mailbox, the item a watch is waiting for. A file writes {@code material = "auction:item"} on such a
 * tile and the row answers with the stack, so the file names no material and the window draws what the seller
 * actually put there, enchantments and all.
 *
 * <p>A row whose item the house can no longer read draws the material written after a second colon:
 * {@code auction:item:CHEST}. That keeps the fallback in the file, where every other look of the house is
 * decided, rather than in the plugin. A spec with no fallback and a row with no item falls through, and the
 * renderer draws its own last resort.
 *
 * <p>The stack is decoded where the row is read, off the thread of the click, and the row carries it. This
 * runs on the thread of the viewer, once for every tile of every draw, so it does no work beyond handing back
 * a copy: a provider that decoded item bytes here would do it fifty four times a page.
 */
public final class AuctionIcons implements IconProvider {

    public static final String SPEC = "auction:item";

    private static final String FALLBACK_MARK = SPEC + ":";

    public interface HasIcon {

        @Nullable ItemStack icon();
    }

    @Override
    public Optional<ItemStack> icon(String spec, MenuContext ctx) {
        if (!claims(spec)) {
            return Optional.empty();
        }
        Optional<ItemStack> drawn = ctx.entry().flatMap(AuctionIcons::stackOf);
        return drawn.isPresent() ? drawn : fallback(spec);
    }

    public static boolean claims(String spec) {
        return SPEC.equals(spec) || spec.startsWith(FALLBACK_MARK);
    }

    private static Optional<ItemStack> stackOf(Object entry) {
        if (entry instanceof HasIcon carrying) {
            return Optional.ofNullable(carrying.icon());
        }
        if (entry instanceof ItemStack stack) {
            return Optional.of(stack.clone());
        }
        return Optional.empty();
    }

    private static Optional<ItemStack> fallback(String spec) {
        if (!spec.startsWith(FALLBACK_MARK)) {
            return Optional.empty();
        }
        String named = spec.substring(FALLBACK_MARK.length()).strip();
        return Optional.ofNullable(Material.matchMaterial(named.toUpperCase(Locale.ROOT)))
                .filter(Material::isItem)
                .map(ItemStack::new);
    }
}
