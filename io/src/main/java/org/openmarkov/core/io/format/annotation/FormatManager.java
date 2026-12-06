/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io.format.annotation;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.io.elvira.ElviraParser;
import org.openmarkov.io.elvira.ElviraWriter;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_0_2;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;
import org.w3c.dom.Document;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Source;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Keeps the readers and writers of network files, the classes annotated with {@link FormatType}, and chooses the
 * reader of a file by its extension. A new reader or writer is added to {@link #FORMAT_CLASSES}: the program does not
 * search for them, it knows only those in that list. A test fails if an annotated class is missing from it.
 *
 * @author mpalacios
 * @author carmenyago -adapted the manager to different versions of ProbModelXML
 * @see FormatType
 */
public class FormatManager {
    /** The classes of all the readers and writers of network files, each one annotated with {@link FormatType}. */
    public static final List<Class<?>> FORMAT_CLASSES = List.of(
            ElviraParser.class,
            ElviraWriter.class,
            PGMXReader.class,
            PGMXWriter_0_2.class,
            PGMXWriter_1_0.class
    );
    
    
    private static final FormatManager INSTANCE = new FormatManager();
    
    private final List<? extends ProbNetReader> readerInstances;
    private final List<? extends ProbNetWriter> writerInstances;
    
    private final List<Class<? extends ProbNetReader>> readerClassesList;
    private final List<Class<? extends ProbNetWriter>> writerClassesList;
    
    /**
     * Creates an instance of each reader and writer of {@link #FORMAT_CLASSES}.
     */
    private FormatManager() {
        super();
        this.readerClassesList = FormatManager.findAllProbNetReaderPlugins().toList();
        this.writerClassesList = FormatManager.findAllProbNetWriterPlugins().toList();
        this.writerInstances = this.writerClassesList.stream().map(writerClass -> {
            try {
                return writerClass.getDeclaredConstructor().newInstance();
            } catch (InstantiationException | NoSuchMethodException | IllegalAccessException |
                     InvocationTargetException e) {
                throw new UnreachableException("Cannot instantiate writer plugin: " + writerClass.getName(), e);
            }
        }).toList();
        this.readerInstances = this.readerClassesList.stream().map(readerClass -> {
            try {
                return readerClass.getDeclaredConstructor().newInstance();
            } catch (InstantiationException | NoSuchMethodException | IllegalAccessException |
                     InvocationTargetException e) {
                throw new UnreachableException("Cannot instantiate reader plugin: " + readerClass.getName(), e);
            }
        }).toList();
    }
    
    /** Returns the {@link FormatType} annotation of {@code plugin}, or {@code null} if it has none. */
    public static FormatType info(Class<?> plugin) {
        return plugin.getAnnotation(FormatType.class);
    }
    
    public static FormatType info(ProbNetReader reader) {
        return info(reader.getClass());
    }
    
    public static FormatType info(ProbNetWriter writer) {
        return info(writer.getClass());
    }
    
    /**
     * Returns the only instance of the manager.
     */
    public static FormatManager getInstance() {
        return INSTANCE;
    }
    
    private static Stream<Class<? extends ProbNetReader>> findAllProbNetReaderPlugins() {
        return FormatManager.FORMAT_CLASSES.stream().filter(ProbNetReader.class::isAssignableFrom)
                                           .map(readerClass -> readerClass.asSubclass(ProbNetReader.class));
    }
    
    private static Stream<Class<? extends ProbNetWriter>> findAllProbNetWriterPlugins() {
        return FormatManager.FORMAT_CLASSES.stream().filter(ProbNetWriter.class::isAssignableFrom)
                                           .map(writerClass -> writerClass.asSubclass(ProbNetWriter.class));
    }
    
    /**
     * Returns the reader for the extension of the file at {@code url}. A file that is not of Elvira ({@code .elv})
     * is read to find the version of its format, so it must be well-formed XML.
     *
     * @throws NoReaderForFileException                   if no reader takes the extension of the file
     * @throws ProbNetParserException.BadlyStructuredFile if the file is not well-formed XML
     * @throws ProbNetParserException.CannotOpenFile      if the file cannot be opened
     */
    public ProbNetReader getProbNetReader(URL url)
            throws NoReaderForFileException, ProbNetParserException.BadlyStructuredFile, ProbNetParserException.CannotOpenFile {
        //checkVersion(url);
        String fileName = url.getFile();
        String fileExtension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        if (!fileExtension.equals("elv")) {
            checkStructure(url);
        }
        String fileVersion = getFileVersion(url, fileExtension);
        ProbNetReader reader = getProbNetReaderInstanceFor(fileExtension);
        if (reader == null) {
            throw new NoReaderForFileException(fileExtension, fileVersion, url);
        }
        return reader;
    }
    
    private static @NotNull String getFileVersion(URL url, String fileExtension)
            throws ProbNetParserException.BadlyStructuredFile, ProbNetParserException.CannotOpenFile {
        String fileVersion;
        if (fileExtension.equals("elv")) {
            fileVersion = "";
        } else {
            DocumentBuilder docBuilder = XMLParsers.documentBuilder();
            Document doc;
            try {
                doc = docBuilder.parse(url.openStream());
            } catch (SAXParseException e) {
                throw new ProbNetParserException.BadlyStructuredFile(url, e);
            } catch (SAXException e) {
                throw new UnreachableException("Unexpected SAX error reading " + url, e);
            } catch (IOException e) {
                throw new ProbNetParserException.CannotOpenFile(url.getFile(), e);
            }
            fileVersion = doc.getDocumentElement().getAttribute("formatVersion");
            //Removing the last index of the version
            int lastDot = fileVersion.lastIndexOf('.');
            if (lastDot >= 0) {
                fileVersion = fileVersion.substring(0, lastDot);
            }
        }
        return fileVersion;
    }
    
    /**
     * Returns the first reader whose format has {@code extension}, or {@code null} if there is none.
     *
     * @param extension the extension, in lower case and without the dot
     */
    public @Nullable ProbNetReader getProbNetReaderInstanceFor(String extension) {
        return this.readerInstances
                .stream()
                .filter(plugin -> Arrays.asList(FormatManager.info(plugin).extensions()).contains(extension))
                .findFirst().orElse(null);
    }
    
    
    public static Stream<Class<? extends ProbNetReader>> readersClasses() {
        return FormatManager.INSTANCE.readerClassesList.stream();
    }
    
    public static Stream<Class<? extends ProbNetWriter>> writersClasses() {
        return FormatManager.INSTANCE.writerClassesList.stream();
    }
    
    public static Stream<? extends ProbNetReader> readersInstances() {
        return FormatManager.INSTANCE.readerInstances.stream();
    }
    
    public static Stream<? extends ProbNetWriter> writersInstances() {
        return FormatManager.INSTANCE.writerInstances.stream();
    }
    
    /**
     * Checks that the document in {@code input} follows the schema {@code version.xsd}.
     *
     * @throws SAXException if it does not, or if it is not well-formed XML
     */
    public void checkVersion(InputStream input) throws SAXException, IOException, ParserConfigurationException {
        
        InputStream xsd = getClass().getClassLoader().getResourceAsStream("version.xsd");
        
        Document document = XMLParsers.documentBuilder().parse(input);
        
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        
        Source schemaFile = new StreamSource(xsd);
        Schema schema = factory.newSchema(schemaFile);
        
        Validator validator = XMLParsers.validator(schema);
        validator.validate(new DOMSource(document));
    }
    
    /**
     * Checks that the file at {@code url} follows the schema {@code version.xsd}.
     *
     * @throws SAXException if it does not, or if it is not well-formed XML
     */
    public void checkVersion(URL url) throws SAXException, IOException {
        InputStream xsd = getClass().getClassLoader().getResourceAsStream("version.xsd");
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        Source schemaFile = new StreamSource(xsd);
        Schema schema = factory.newSchema(schemaFile);
        Validator validator = XMLParsers.validator(schema);
        Document document = XMLParsers.documentBuilder().parse(url.openStream());
        validator.validate(new DOMSource(document));
    }
    
    
    /**
     * @return one line for each place where the file does not follow the schema of ProbModelXML,
     * with its line number; empty for an Elvira file ({@code .elv})
     */
    public List<String> schemaProblems(URL url) throws IOException {
        if (url.getFile().toLowerCase().endsWith(".elv")) {
            return List.of();
        }
        List<String> problems = new ArrayList<>();
        try (InputStream xsd = getClass().getClassLoader().getResourceAsStream("val_v4.xsd");
             InputStream file = url.openStream()) {
            Validator validator = XMLParsers.validator(SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
                                                                    .newSchema(new StreamSource(xsd)));
            validator.setProperty("http://apache.org/xml/properties/locale", Locale.ROOT); // messages in English
            validator.setErrorHandler(new ErrorHandler() {
                @Override public void warning(SAXParseException exception) {
                }

                @Override public void error(SAXParseException exception) {
                    problems.add(describe(exception));
                }

                @Override public void fatalError(SAXParseException exception) throws SAXParseException {
                    throw exception;
                }
            });
            validator.validate(new StreamSource(file));
        } catch (SAXParseException e) {
            problems.add(describe(e));
        } catch (SAXException e) {
            throw new UnreachableException("Cannot load XML schema val_v4.xsd", e);
        }
        return problems;
    }

    private static String describe(SAXParseException exception) {
        return "Line " + exception.getLineNumber() + ": " + exception.getMessage().replaceFirst("^cvc-[\\w.-]+: ", "");
    }

    /**
     * Checks that the document in {@code inputStream} follows the schema of ProbModelXML.
     *
     * @param name the path of the file, which the exception names
     *
     * @throws ProbNetParserException.BadlyStructuredFile if the document does not follow the schema
     */
    public void checkStructure(String name, InputStream inputStream) throws SAXException, IOException, ProbNetParserException.BadlyStructuredFile {
        InputStream xsd = getClass().getClassLoader().getResourceAsStream("val_v4.xsd");
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        Source schemaFile = new StreamSource(xsd);
        Schema schema = factory.newSchema(schemaFile);
        Validator validator = XMLParsers.validator(schema);
        try {
            validator.validate(new StreamSource(inputStream));
        } catch (SAXParseException e) {
            URL url = new File(name).toURI().toURL();
            throw new ProbNetParserException.BadlyStructuredFile(url, e);
        }
    }
    
    /** Does nothing: its check of the file against the schema of ProbModelXML is commented out. */
    public void checkStructure(URL url) throws ProbNetParserException.BadlyStructuredFile {
        /*
        InputStream xsd = getClass().getClassLoader().getResourceAsStream("val_v4.xsd");
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        Schema schema;
        try {
            schema = factory.newSchema(new StreamSource(xsd));
        } catch (SAXException e) {
            throw new UnreachableException("Cannot load XML schema val_v4.xsd", e);
        }
        try {
            schema.newValidator().validate(new StreamSource(url.openStream()));
        } catch (SAXException e) {
            throw new UnrecoverableException(new ProbNetParserException.CannotParseFile(e, url));
        } catch (IOException e) {
            throw new ProbNetParserException.BadlyStructuredFile(url, e);
        }
        */
    }
    
    /** Returns whether two formats have the same extensions and the same description; their names do not count. */
    public static boolean formatEquals(FormatType format1, FormatType format2) {
        return Arrays.equals(format1.extensions(), format2.extensions())
                && format1.description().equals(format2.description());
    }
}























