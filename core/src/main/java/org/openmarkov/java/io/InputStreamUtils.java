package org.openmarkov.java.io;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/// Helpers for input streams.
public class InputStreamUtils {
    
    /// Reads the whole of an InputStream as UTF-8 text, and closes it. The stream must be open and not null. An I/O
    /// error is thrown as an `UncheckedIOException`.
    public static String read(@NotNull java.io.InputStream inputStream) {
        try {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
    }
}
