package com.uxplima.auction.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OperatorListsTest {

    @Test
    void aBidStepTheOperatorRemovedStaysRemoved(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "house {\n  bidding {\n    step {\n      gems = \"5\"\n    }\n  }\n}\n");

        assertThat(PluginSettings.bringUpToDate(file, getClass().getClassLoader()))
                .isTrue();

        HoconConfig merged = HoconConfig.load(file);
        assertThat(merged.nodeAt("house", "bidding", "step").childrenMap().keySet())
                .as("the shipped entries the operator removed are not put back")
                .containsExactly("gems");
        assertThat(merged.nodeAt("house", "max-listings-per-seller").virtual())
                .as("a key the operator never had is still added")
                .isFalse();
    }

    @Test
    void aFileWithoutTheSectionGetsTheShippedEntries(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "history {\n  enabled = true\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        assertThat(HoconConfig.load(file).nodeAt("house", "bidding", "step").childrenMap())
                .containsKey("coins");
    }
}
