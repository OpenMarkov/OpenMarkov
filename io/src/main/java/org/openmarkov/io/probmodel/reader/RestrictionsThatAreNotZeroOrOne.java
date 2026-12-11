/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel.reader;

import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.filter.Filters;
import org.openmarkov.core.io.format.annotation.XMLParsers;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The links whose restriction table, in a ProbModelXML file, has numbers other than 0 (incompatible) and 1
 * (compatible). OpenMarkov writes only those two; the reader opens any other number as the nearer of them (error 510
 * of the pending list).
 *
 * @author Manuel Arias
 */
public final class RestrictionsThatAreNotZeroOrOne {

    private RestrictionsThatAreNotZeroOrOne() {
    }

    /**
     * @return one line for each such link, with its two nodes and how each of those numbers has been opened; empty
     * for another format
     */
    public static List<String> in(URL url) throws IOException {
        Element root;
        try (InputStream file = url.openStream()) {
            root = XMLParsers.saxBuilder().build(file).getRootElement();
        } catch (JDOMException notXML) {
            return List.of();
        }
        List<String> found = new ArrayList<>();
        if (root.getName().equals(XMLTags.PROB_MODEL_XML.toString())) {
            for (Element xmlLinks : root.getDescendants(Filters.element(XMLTags.LINKS.toString()))) {
                for (Element xmlLink : xmlLinks.getChildren(XMLTags.LINK.toString())) {
                    Set<String> others = numbersOtherThanZeroOrOne(xmlLink);
                    if (!others.isEmpty()) {
                        found.add(nodesOf(xmlLink) + ": " + String.join(", ", others));
                    }
                }
            }
        }
        return found;
    }

    /** @return each number of the restriction table of {@code xmlLink} that is not 0 or 1, once, with how it opens */
    private static Set<String> numbersOtherThanZeroOrOne(Element xmlLink) {
        Set<String> others = new LinkedHashSet<>();
        Element xmlPotential = xmlLink.getChild(XMLTags.POTENTIAL.toString());
        Element xmlValues = xmlPotential == null ? null : xmlPotential.getChild(XMLTags.VALUES.toString());
        if (xmlValues == null) {
            return others;
        }
        double[] numbers;
        try {
            numbers = PGMXReader_0_2.parseDoubles(xmlValues.getText());
        } catch (RuntimeException unreadable) {
            return others;   // the reader refuses the file
        }
        for (double number : numbers) {
            if (number != 0 && number != 1) {
                others.add(number + " opened as " + (int) Link.compatibilityValueOf(number));
            }
        }
        return others;
    }

    /** @return the two nodes of {@code xmlLink}, joined by an arrow if the link is directed */
    private static String nodesOf(Element xmlLink) {
        List<Element> variables = xmlLink.getChildren(XMLTags.VARIABLE.toString());
        String from = variables.isEmpty() ? "?" : PGMXReader_0_2.nodeNameOf(variables.getFirst());
        String to = variables.size() < 2 ? "?" : PGMXReader_0_2.nodeNameOf(variables.get(1));
        boolean directed = XMLValues.TRUE.toString().equals(xmlLink.getAttributeValue(XMLAttributes.DIRECTED.toString()));
        return from + (directed ? " -> " : " - ") + to;
    }
}
