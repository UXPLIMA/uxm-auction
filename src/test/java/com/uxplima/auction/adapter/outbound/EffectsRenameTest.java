package com.uxplima.auction.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EffectsRenameTest {

    @TempDir
    Path folder;

    @Test
    void theOperatorsMomentsMoveToEffects() throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "moments {\n  listed = [\"[console] say listed\"]\n}\n");

        boolean changed = PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        HoconConfig config = HoconConfig.load(file);
        assertThat(changed).isTrue();
        assertThat(config.nodeAt("moments").virtual()).isTrue();
        assertThat(config.getList("effects.listed", String.class)).containsExactly("[console] say listed");
        assertThat(config.getList("effects.bought", String.class))
                .as("a moment the old file left out still gets the shipped line")
                .isNotEmpty();
    }

    @Test
    void aFileWithEffectsAlreadyKeepsThem() throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "effects {\n  listed = []\n}\nmoments {\n  listed = [\"[console] say old\"]\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        assertThat(HoconConfig.load(file).getList("effects.listed", String.class))
                .isEmpty();
    }

    @Test
    void theOldServerIdBecomesTheServerName() throws IOException {
        Path file = folder.resolve("config.conf");
        Files.writeString(file, "network {\n  server-id = \"auction-1\"\n}\n");

        PluginSettings.bringUpToDate(file, getClass().getClassLoader());

        HoconConfig config = HoconConfig.load(file);
        assertThat(config.getString("network.server-name", "")).isEqualTo("auction-1");
        assertThat(config.nodeAt("network", "server-id").virtual()).isTrue();
    }
}
