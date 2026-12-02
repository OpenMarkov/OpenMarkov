package org.openmarkov.gui.configuration.gson;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;

/**
 * Gson adapters for types that the user preferences store and that Gson does not handle as needed by itself.
 */
public class GsonAdapters {
    
    /** Writes a file as its path, and reads it back from that path; {@code null} is written as JSON null. */
    public static final class FileAdapter extends TypeAdapter<File> {
        
        @Override public void write(JsonWriter out, File value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value.getPath());
            }
        }
        
        @Override public @Nullable File read(JsonReader in) throws IOException {
            if (in.peek() == com.google.gson.stream.JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            return new File(in.nextString());
        }
    }
    
    /**
     * Writes a class as its fully qualified name, and reads it back by loading the class of that name. Reading throws
     * {@link IOException} when there is no class of that name.
     */
    public static class ClassTypeAdapter extends TypeAdapter<Class<?>> {
        @Override
        public void write(JsonWriter out, Class<?> value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value.getName());
            }
        }
        
        @Override
        public Class<?> read(JsonReader in) throws IOException {
            try {
                return Class.forName(in.nextString());
            } catch (ClassNotFoundException e) {
                throw new IOException(e);
            }
        }
    }
    
}
