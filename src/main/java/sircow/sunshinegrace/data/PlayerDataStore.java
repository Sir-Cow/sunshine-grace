package sircow.sunshinegrace.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import sircow.sunshinegrace.Constants;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class PlayerDataStore {
    public static final class Entry {
        public boolean hasJoinedBefore;
        public int graceRemaining;
        public String position;
    }

    private static final String FILE_NAME = "players.json";

    private final Path file;
    private final Map<UUID, Entry> entries = new HashMap<>();

    public PlayerDataStore(Path directory) {
        this.file = directory.resolve(FILE_NAME);
        load();
    }

    public Entry get(UUID id) {
        return entries.get(id);
    }

    public Entry getOrCreate(UUID id) {
        return entries.computeIfAbsent(id, k -> new Entry());
    }

    public void save() {
        JsonObject root = new JsonObject();

        for (Map.Entry<UUID, Entry> data : entries.entrySet()) {
            Entry entry = data.getValue();
            JsonObject object = new JsonObject();

            object.addProperty("hasJoinedBefore", entry.hasJoinedBefore);
            object.addProperty("graceRemaining", entry.graceRemaining);

            if (entry.position != null) object.addProperty("position", entry.position);

            root.add(data.getKey().toString(), object);
        }

        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            Constants.GSON.toJson(root, writer);
        }
        catch (IOException exception) {
            Constants.LOG.log(Level.SEVERE, "Failed to save " + file, exception);
        }
    }

    private void load() {
        if (!Files.exists(file)) return;

        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement element = new JsonParser().parse(reader);

            if (!element.isJsonObject()) return;

            for (Map.Entry<String, JsonElement> rootEntry : element.getAsJsonObject().entrySet()) {
                if (!rootEntry.getValue().isJsonObject()) continue;

                UUID id;

                try {
                    id = UUID.fromString(rootEntry.getKey());
                }
                catch (IllegalArgumentException exception) {
                    continue;
                }

                JsonObject object = rootEntry.getValue().getAsJsonObject();
                Entry entry = new Entry();

                if (object.has("hasJoinedBefore")) entry.hasJoinedBefore = object.get("hasJoinedBefore").getAsBoolean();
                if (object.has("graceRemaining")) entry.graceRemaining = object.get("graceRemaining").getAsInt();
                if (object.has("position")) entry.position = object.get("position").getAsString();

                entries.put(id, entry);
            }
        }
        catch (Exception exception) {
            Constants.LOG.log(Level.SEVERE, "Failed to load " + file + ", starting empty", exception);
            entries.clear();
        }
    }
}
