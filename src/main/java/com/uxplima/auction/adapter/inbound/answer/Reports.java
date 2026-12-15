package com.uxplima.auction.adapter.inbound.answer;

import java.util.Map;
import java.util.Objects;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class Reports {

    private final Messages messages;
    private final MomentRunner moments;

    public Reports(Messages messages, MomentRunner moments) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.moments = Objects.requireNonNull(moments, "moments");
    }

    public void send(Audience viewer, Answer answer) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(answer, "answer");

        TagResolver[] values = valuesOf(viewer, answer);
        if (moments.run(viewer, answer, values)) {
            return;
        }
        messages.send(viewer, answer.key(), values);
    }

    private TagResolver[] valuesOf(Audience viewer, Answer answer) {
        TagResolver[] values = new TagResolver[answer.values().size()];
        int at = 0;
        for (Map.Entry<String, String> value : answer.values().entrySet()) {
            values[at++] = Text.placeholder(value.getKey(), MoneyWords.expand(messages, viewer, value.getValue()));
        }
        return values;
    }
}
