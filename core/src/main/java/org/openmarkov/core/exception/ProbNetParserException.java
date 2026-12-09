/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.exception;


import org.jdom2.JDOMException;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.java.exceptionUtils.ThrowableUtils;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * A network file that cannot be read. When the file name is set, the message adds it and the line number.
 */
@SuppressWarnings("NonFinalFieldOfException")
//TODO: Not all, but many of the uses of this exceptions just show a dialog and then ignore the exception.
public abstract class ProbNetParserException extends UserInputException {
    
    protected ProbNetParserException() {
    }
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
    private @Nullable String filename;
    private int lineNumber;
    
    public @Nullable String getFilename() {
        return filename;
    }
    
    public void setFilename(@Nullable String filename) {
        this.filename = filename;
    }
    
    public int getLineNumber() {
        return lineNumber;
    }
    
    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }
    
    @Override @Nullable public String getExceptionMessage() {
        String exceptionMessage = super.getExceptionMessage();
        if (filename != null) {
            exceptionMessage += " in file " + filename + " at line nº " + lineNumber;
        }
        return exceptionMessage;
    }
    
    /** A potential of the file refers to a relation that the file does not define. */
    public static final class MissingPotential extends ProbNetParserException {
        public MissingPotential(String potential) {
            this.potential = potential;
        }
        
        public final String potential;
    }
    
    /** The type of the network, which says its constraints, cannot be read from the file. */
    public static final class CannotReadConstraint extends ProbNetParserException {
    }
    
    /** The file does not give the type of the network where it should. */
    public static final class ProbabilisticNetworkTypeMissing extends ProbNetParserException {
    }
    
    /** The file gives a type of network that is not known. */
    public static final class ProbabilisticNetworkTypeNotRecognized extends ProbNetParserException {
        public ProbabilisticNetworkTypeNotRecognized(String networkType) {
            this.networkType = networkType;
        }
        
        public final String networkType;
    }
    
    /** A variable of the file lists a number of states other than the one it declares. */
    public static final class WrongNumberOfStates extends ProbNetParserException {
        public WrongNumberOfStates(String variableName, int expectedLength, int actualLength) {
            this.variableName = variableName;
            this.expectedLength = expectedLength;
            this.actualLength = actualLength;
        }
        
        public final String variableName;
        public final int expectedLength;
        public final int actualLength;
    }
    
    /** A continuous variable of the file lacks some of the properties it needs. */
    public static final class MissingPropertiesOfContinuousVariable extends ProbNetParserException {
        public MissingPropertiesOfContinuousVariable(String variableName, ArrayList<String> missingProperties) {
            this.variableName = variableName;
            this.missingProperties = missingProperties;
        }
        
        public final String variableName;
        public final ArrayList<String> missingProperties;
    }
    
    /** The file refers to a variable that it does not declare. */
    public static final class MissingVariable extends ProbNetParserException {
        public MissingVariable(String variableName) {
            this.variableName = variableName;
        }
        
        public final String variableName;
    }
    
    /** Some relations of the file are not used by any of its models of independence of causal influence. */
    public static final class SomeSubpotentialsAreNotLinkedToAnICIPotential extends ProbNetParserException {
        public SomeSubpotentialsAreNotLinkedToAnICIPotential(HashMap<String, TablePotential> subPotentials) {
            this.subPotentials = subPotentials;
        }
        
        public final HashMap<String, TablePotential> subPotentials;
    }
    
    /** A word that the file must have at some place is missing. */
    public static final class MissingToken extends ProbNetParserException {
        public MissingToken(String token) {
            this.token = token;
        }
        
        public final String token;
    }
    
    /**
     * A file ends before the sign that closes a list, as a file cut short does (error 447 of the pending list).
     */
    public static final class ListNotClosed extends ProbNetParserException {
        public ListNotClosed(String closing, int startLine) {
            this.closing = closing;
            this.startLine = startLine;
        }

        public final String closing;
        public final int startLine;
    }

    /** The file has a word or sign other than the one expected at some place. */
    public static final class MismatchedToken extends ProbNetParserException {
        public MismatchedToken(int expected, int found) {
            this.expected = expected + "";
            this.found = found + "";
        }
        
        public MismatchedToken(String expected, String found) {
            this.expected = expected;
            this.found = found;
        }
        
        public final String expected;
        public final String found;
    }
    
    /** The information read from a file has no network. */
    public static final class MissingProbabilisticNetworkInformation extends ProbNetParserException {
    }
    
    /** A ProbModelXML file whose version or structure does not pass the checks of its format. */
    public static final class PGMXInvalid extends ProbNetParserException {
        /**
         * @param message why the file does not pass the checks; a period at its end is left out, because the sentence
         *                that shows it puts its own
         */
        public PGMXInvalid(String message) {
            this.message = message != null && message.endsWith(".") ? message.substring(0, message.length() - 1)
                                                                     : message;
        }

        /** Why the file does not pass the checks, without a period at its end */
        public final String message;
    }
    
    /** A ProbModelXML file that the XML parser cannot read. */
    public static final class XMLInvalid extends ProbNetParserException {
        public XMLInvalid(String netName, JDOMException originException) {
            this.netName = netName;
            this.originException = originException;
        }
        
        public final String netName;
        public final JDOMException originException;
    }
    
    /** A network file that cannot be opened. */
    public static final class CannotOpenFile extends ProbNetParserException {
        public CannotOpenFile(String filename, IOException ioException) {
            initCause(ioException);
            this.filename = filename;
            this.ioException = ioException;
        }
        
        public final String filename;
        public final IOException ioException;
    }
    
    /** A ProbModelXML file of a version that is not supported. */
    public static final class WrongVersion extends ProbNetParserException {
        public WrongVersion(String version) {
            this.version = version;
        }
        
        public final String version;
    }
    
    /** A network file that is not well-formed XML. */
    public static final class BadlyStructuredFile extends ProbNetParserException {

        public BadlyStructuredFile(URL url, SAXParseException saxParseException) {
            ThrowableUtils.transferStackTrace(saxParseException, this);
            this.url = url;
            this.saxParseException = saxParseException;
        }

        public final URL url;
        public final SAXParseException saxParseException;
    }
    
    /** An unexpected error while checking a network file against its XML schema. */
    public static final class CannotParseFile extends ProbNetParserException {
        public CannotParseFile(SAXException originException, URL url) {
            initCause(originException);
            this.originException = originException;
            this.url = url;
        }
        
        public final SAXException originException;
        public final URL url;
    }
}
