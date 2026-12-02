package org.openmarkov.gui.configuration.gson;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.Strictness;
import org.openmarkov.gui.bindings.Input;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.io.File;
import java.time.Instant;

public class GsonCommon {
    
    public static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .setStrictness(Strictness.STRICT)
            .serializeNulls()
            .registerTypeAdapterFactory(new MandatoryFieldFactory())
            .registerTypeAdapter(File.class, new GsonAdapters.FileAdapter())
            .registerTypeHierarchyAdapter(Class.class, new GsonAdapters.ClassTypeAdapter())
            .registerTypeAdapter(Instant.class,
                                 (JsonSerializer<Instant>) (src, type, ctx) -> new JsonPrimitive(src.toString()))
            .registerTypeAdapter(Instant.class,
                                 (JsonDeserializer<Instant>) (json, type, ctx) -> Instant.parse(json.getAsString()))
            .registerTypeAdapterFactory(new SealedTypeAdapterFactory(Input.class, "type")
                                                .registerSubtype(Input.Key.class, "key")
                                                .registerSubtype(Input.Click.class, "click")
                                                .registerSubtype(Input.MouseWheel.class, "mouse_wheel"))
            .registerTypeAdapterFactory(new SealedTypeAdapterFactory(NetworkEditorPanel.NetworkSource.class, "type")
                                                .registerSubtype(NetworkEditorPanel.NetworkSource.SourceFile.class, "file")
                                                .registerSubtype(NetworkEditorPanel.NetworkSource.SourceURL.class, "url")
                                                .registerSubtype(NetworkEditorPanel.NetworkSource.NoSource.class, "unsourced")
            )
            .enableComplexMapKeySerialization()
            .create();
}
