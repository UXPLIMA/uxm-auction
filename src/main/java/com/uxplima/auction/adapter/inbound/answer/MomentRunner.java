package com.uxplima.auction.adapter.inbound.answer;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public interface MomentRunner {

    boolean run(Audience viewer, Answer answer, TagResolver[] values);

    static MomentRunner justTheLine() {
        return (viewer, answer, values) -> false;
    }
}
