package org.openmarkov.io.probmodel.reader;

/**
 * The versions of ProbModelXML that have a reader. {@link #toString()} returns the version as a file writes it, such
 * as {@code "0.2"}.
 */
public enum Version {
    V02,
    V10;
    
    public String toString() {
        return switch (this) {
            case V02 -> "0.2";
            case V10 -> "1.0";
        };
	}
}