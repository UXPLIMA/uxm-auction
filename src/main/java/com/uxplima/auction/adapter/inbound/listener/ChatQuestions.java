package com.uxplima.auction.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.auction.adapter.inbound.answer.Answer;
import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.inbound.gui.HouseMenus;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ChatQuestions implements Listener, HouseMenus.Asking {

    private final Questions questions;
    private final Scheduler scheduler;
    private final Duration waitFor;
    private final Answers answers;
    private final Reports reports;

    public ChatQuestions(Questions questions, Scheduler scheduler, Duration waitFor, Answers answers, Reports reports) {
        this.questions = Objects.requireNonNull(questions, "questions");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.waitFor = Objects.requireNonNull(waitFor, "waitFor");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    @Override
    public void ask(Player viewer, Answer question, Consumer<String> answer) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(question, "question");
        Objects.requireNonNull(answer, "answer");
        questions.ask(viewer.getUniqueId(), answer, scheduler.asyncLater(waitFor, () -> tooLate(viewer)));
        reports.send(viewer, question);
    }

    @Override
    public String stopWord() {
        return questions.stopWord();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent typing) {
        Player viewer = typing.getPlayer();
        if (!questions.waitingFor(viewer.getUniqueId())) {
            return;
        }
        String written = PlainTextComponentSerializer.plainText()
                .serialize(typing.message())
                .trim();
        questions.take(viewer.getUniqueId()).ifPresent(answer -> {
            typing.setCancelled(true);
            if (written.isBlank() || questions.stops(written)) {
                onThePlayer(viewer, () -> reports.send(viewer, answers.forStoppedAsking()));
                return;
            }
            onThePlayer(viewer, () -> answer.accept(written));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent leaving) {
        questions.forget(leaving.getPlayer().getUniqueId());
    }

    private void tooLate(Player viewer) {
        if (questions.forget(viewer.getUniqueId())) {
            onThePlayer(viewer, () -> reports.send(viewer, answers.forWaitedTooLong()));
        }
    }

    private void onThePlayer(Player viewer, Runnable work) {
        scheduler.entity(viewer, () -> {
            if (viewer.isOnline()) {
                work.run();
            }
        });
    }
}
