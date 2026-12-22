package org.openmarkov.io.probmodel.strings;

/**
 * The versions of ProbModelXML that have a reader; all but 0.5 have also a writer: the version that a file of each one writes in its
 * root element, and the start of it, by which the version of a file is recognised.
 */
public enum Version {
    V02("0.2", "0.2.0"),
    V05("0.5", "0.5.0"),
    V10("1.0", "1.0.0");
    
    private final String start;
    private final String written;
    
    Version(String start, String written) {
        this.start = start;
        this.written = written;
    }
    
    /** @return the start of the version of the files of this version, such as {@code "0.2"} */
    public String start() {
        return this.start;
    }
    
    /** @return the version that a file of this version writes, such as {@code "0.2.0"} */
    public String written() {
        return this.written;
    }
}
