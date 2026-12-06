/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.io.database.plugin;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.io.database.CaseDatabaseReader;
import org.openmarkov.core.io.database.CaseDatabaseWriter;
import org.openmarkov.core.io.exception.NoWriterForExtensionException;
import org.openmarkov.core.io.exception.NoReaderForExtension;
import org.openmarkov.io.database.excel.CSVDataBaseIO;
import org.openmarkov.io.database.excel.ExcelDataBaseIO;
import org.openmarkov.io.database.excel.OldExcelDataBaseIO;
import org.openmarkov.io.database.weka.ArffDataBaseIO;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Keeps the readers and writers of case databases, the classes annotated with {@link CaseDatabaseFormat}, and gives a
 * new instance of the one for an extension. A new reader or writer is added to {@link #CASE_DATABASE_CLASSES}: the
 * program does not search for them, it knows only those in that list. A test fails if an annotated class is missing
 * from it.
 *
 * @author ibermejo
 * @see org.openmarkov.core.io.format.annotation.FormatType
 */
public class CaseDatabaseManager {
    /**
     * The classes of all the readers and writers of case databases, each one annotated with
     * {@link CaseDatabaseFormat}.
     */
    public static final List<Class<?>> CASE_DATABASE_CLASSES = List.of(
            ArffDataBaseIO.class,
            CSVDataBaseIO.class,
            ExcelDataBaseIO.class,
            OldExcelDataBaseIO.class
    );
    
    /**
     * The classes of the readers of case databases, by extension in lower case
     */
    private final HashMap<String, Class<? extends CaseDatabaseReader>> readerPlugins;
    /**
     * The classes of the writers of case databases, by extension in lower case
     */
    private final HashMap<String, Class<? extends CaseDatabaseWriter>> writerPlugins;
    
    /** Returns the {@link CaseDatabaseFormat} annotation of {@code readerPlugin}, or {@code null} if it has none. */
    public static CaseDatabaseFormat info(Class<?> readerPlugin) {
        return readerPlugin.getAnnotation(CaseDatabaseFormat.class);
    }
    
    private static CaseDatabaseFormat info(CaseDatabaseWriter readerPlugin) {
        return CaseDatabaseManager.info(readerPlugin.getClass());
    }
    
    private static CaseDatabaseFormat info(CaseDatabaseReader writerPlugin) {
        return CaseDatabaseManager.info(writerPlugin.getClass());
    }
    
    /**
     * Indexes the readers and writers of {@link #CASE_DATABASE_CLASSES} by extension; when two take the same
     * extension, the last one in the list is kept.
     */
    public CaseDatabaseManager() {
        this.readerPlugins = new LinkedHashMap<>();
        this.writerPlugins = new LinkedHashMap<>();
        CaseDatabaseManager.findAllReaderPlugins().forEach(readerPlugin -> {
            CaseDatabaseFormat lAnnotation = readerPlugin.getAnnotation(CaseDatabaseFormat.class);
            readerPlugins.put(lAnnotation.extension().toLowerCase(Locale.ROOT), readerPlugin);
        });
        CaseDatabaseManager.findAllWriterPlugins().forEach(writerPlugin -> {
            CaseDatabaseFormat lAnnotation = writerPlugin.getAnnotation(CaseDatabaseFormat.class);
            writerPlugins.put(lAnnotation.extension().toLowerCase(Locale.ROOT), writerPlugin);
        });
    }
    
    private static @NotNull Stream<Class<? extends CaseDatabaseReader>> findAllReaderPlugins() {
        return CaseDatabaseManager.CASE_DATABASE_CLASSES.stream()
                                                        .filter(CaseDatabaseReader.class::isAssignableFrom)
                                                        .map(reader -> reader.asSubclass(CaseDatabaseReader.class));
    }
    
    private static @NotNull Stream<Class<? extends CaseDatabaseWriter>> findAllWriterPlugins() {
        return CaseDatabaseManager.CASE_DATABASE_CLASSES.stream()
                                                        .filter(CaseDatabaseWriter.class::isAssignableFrom)
                                                        .map(writer -> writer.asSubclass(CaseDatabaseWriter.class));
    }
    
    /**
     * Returns a new instance of the writer for {@code extension}, written without the dot and in any case.
     *
     * @throws NoWriterForExtensionException if no writer takes that extension
     */
    public CaseDatabaseWriter getWriter(String extension) throws NoWriterForExtensionException {
        try {
            Class<? extends CaseDatabaseWriter> writerClass = this.writerPlugins.get(extension.toLowerCase(Locale.ROOT));
            if (writerClass == null) {
                throw new NoWriterForExtensionException(extension);
            }
            return writerClass.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                 InvocationTargetException e) {
            throw new UnreachableException(e);
        }
    }
    
    /**
     * Returns a new instance of the reader for {@code extension}, written without the dot and in any case.
     *
     * @throws NoReaderForExtension if no reader takes that extension
     */
    public CaseDatabaseReader getReader(String extension) throws NoReaderForExtension {
        try {
            Class<? extends CaseDatabaseReader> readerClass = readerPlugins.get(extension.toLowerCase(Locale.ROOT));
            if (readerClass == null) {
                throw new NoReaderForExtension(extension);
            }
            return readerClass.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                 InvocationTargetException e) {
            throw new UnreachableException(e);
        }
    }
    
    /** Returns the name of the format of each reader, by extension in lower case. */
    public HashMap<String, String> getAllReaders() {
        HashMap<String, String> readersInfo = new HashMap<>();
        for (String extension : readerPlugins.keySet()) {
            String description = readerPlugins.get(extension).getAnnotation(CaseDatabaseFormat.class).name();
            readersInfo.put(extension, description);
        }
        return readersInfo;
    }
    
    public static List<Class<? extends CaseDatabaseReader>> listReaders() {
        return CaseDatabaseManager.findAllReaderPlugins().toList();
    }
    
    /** Returns the name of the format of each writer, by extension in lower case. */
    public HashMap<String, String> getAllWriters() {
        HashMap<String, String> writersInfo = new HashMap<>();
        for (String extension : writerPlugins.keySet()) {
            String description = writerPlugins.get(extension).getAnnotation(CaseDatabaseFormat.class).name();
            writersInfo.put(extension, description);
        }
        return writersInfo;
    }
    
    public static List<Class<? extends CaseDatabaseWriter>> listWriters() {
        return CaseDatabaseManager.findAllWriterPlugins().toList();
    }
    
}
