package com.uxplima.auction.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;

final class Specs {

    private Specs() {}

    static int listSlots(MenuSpec spec) {
        Objects.requireNonNull(spec, "spec");
        for (MenuItemSpec item : spec.items().values()) {
            if (item.list().isPresent()) {
                return item.slots().slots().size();
            }
        }
        return 45;
    }
}
