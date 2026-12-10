package ru.downtimejournal.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

final class JsonFiles {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (value, type, context) -> new JsonPrimitive(value.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonDeserializer<LocalDateTime>) (json, type, context) -> LocalDateTime.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            .create();
    private JsonFiles() { }

    static <T> T read(Path file, Type type, T fallback) {
        try {
            if (!Files.exists(file)) return fallback;
            String json = Files.readString(file, StandardCharsets.UTF_8);
            T value = GSON.fromJson(json, type);
            return value == null ? fallback : value;
        } catch (Exception ex) { return fallback; }
    }

    static void write(Path file, Object value) {
        Path parent = Objects.requireNonNullElse(file.getParent(), Path.of("."));
        Path temporary = null;
        try {
            Files.createDirectories(parent);
            temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
            Files.writeString(temporary, GSON.toJson(value), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ex) { throw new IllegalStateException("Не удалось записать " + file, ex); }
        finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (Exception ignored) { }
            }
        }
    }

    static Type listType(Class<?> element) { return TypeToken.getParameterized(java.util.List.class, element).getType(); }
}
