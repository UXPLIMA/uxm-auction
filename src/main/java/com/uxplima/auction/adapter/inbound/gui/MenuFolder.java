package com.uxplima.auction.adapter.inbound.gui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecLoader;
import org.jspecify.annotations.Nullable;

public final class MenuFolder {

    @FunctionalInterface
    public interface Shipped {

        @Nullable InputStream open(String resource);
    }

    @FunctionalInterface
    public interface Complaint {
        void about(String menu, Exception why);
    }

    public interface Sink {

        void put(String name, MenuSpec spec);

        void drop(String name);
    }

    private final Sink sink;
    private final MenuSpecLoader loader = new MenuSpecLoader();
    private final Set<String> registered = new LinkedHashSet<>();

    public MenuFolder(Sink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public List<String> read(Path folder, Shipped shipped, Complaint complaint) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(shipped, "shipped");
        Objects.requireNonNull(complaint, "complaint");

        List<String> names = namesIn(folder, complaint);
        List<String> read = new ArrayList<>();
        for (String name : names) {
            MenuSpec spec = one(folder.resolve(name + ".conf"), name, shipped, complaint);
            if (spec != null) {
                sink.put(name, spec);
                read.add(name);
            }
        }
        for (String gone : registered) {
            if (!read.contains(gone)) {
                sink.drop(gone);
            }
        }
        registered.clear();
        registered.addAll(read);
        return List.copyOf(read);
    }

    public List<String> names() {
        return List.copyOf(registered);
    }

    private List<String> namesIn(Path folder, Complaint complaint) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().endsWith(".conf"))
                    .sorted()
                    .map(file -> nameOf(folder, file))
                    .toList();
        } catch (IOException unreadableFolder) {
            complaint.about(folder.toString(), unreadableFolder);
            return List.of();
        }
    }

    private @Nullable MenuSpec one(Path file, String name, Shipped shipped, Complaint complaint) {
        try {
            return loader.load(file);
        } catch (RuntimeException unreadable) {
            complaint.about(name, unreadable);
            return fallback(name, shipped, complaint);
        }
    }

    private @Nullable MenuSpec fallback(String name, Shipped shipped, Complaint complaint) {
        try (InputStream stream = shipped.open("menus/" + name + ".conf")) {
            if (stream == null) {
                return null;
            }
            return loader.parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException unreadableShipped) {
            complaint.about(name, unreadableShipped);
            return null;
        }
    }

    private static String nameOf(Path folder, Path file) {
        String relative = folder.relativize(file).toString().replace('\\', '/');
        return relative.substring(0, relative.length() - ".conf".length());
    }
}
