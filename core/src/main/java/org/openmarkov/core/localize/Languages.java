/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.localize;

import org.openmarkov.core.developmentStaticAnalysis.ToCheck;

import java.util.Arrays;
import java.util.List;
import java.util.MissingResourceException;

/**
 * The languages offered to the user, by internal names such as {@code Languages.English}, with their names in the
 * current language. {@link StringDatabase#setLanguage(String)} refuses the ones it does not serve.
 *
 * @author jlgozalo
 * @version 1.0
 */
public class Languages {
    
    /**
     * Internal names of the different languages
     */
    private static final List<String> LIST = Arrays.asList("Languages.English", "Languages.Spanish");
    
    /**
     * Returns the long name of a language in the current language. A language whose name is not in the bundles gives
     * its key between {@code >>>} and {@code <<<}; an empty {@code element} gives the empty string.
     *
     * @param element internal name of the language, such as {@code Languages.English}
     */
    @ToCheck(reasonKind = ToCheck.ReasonKind.CODE_QUALITY,
            reasonDescription = "The return value of the try catch block seems suspicious")
    public static String getString(String element) {
        if (element.isEmpty()) {
            return element;
        }
        try {
            return StringDatabase.getUniqueInstance().getString(element + ".LongName.Text");
        } catch (MissingResourceException e) {
            return element;
        }
    }
    
    /**
     * Returns the long names of all the languages, in the current language and in the order of the list.
     */
    public static String[] getStringList() {
        int i;
        int l = LIST.size();
        String[] strings = new String[l];
        for (i = 0; i < l; i++) {
            strings[i] = getString(LIST.get(i));
        }
        return strings;
    }
    
    /**
     * Returns the internal name of the language at {@code index} in the list.
     *
     * @throws IndexOutOfBoundsException if {@code index} is out of range.
     */
    public static String getByIndex(int index) {
        return LIST.get(index);
    }
    
    /**
     * This method returns the index in the list of the language passed as
     * parameter. If the parameter doesn't match any element of the list, then
     * the last index is returned.
     *
     * @param element name of the language to search.
     *
     * @return the index in the list of the language.
     */
    public static int getIndex(String element) {
        int index = LIST.indexOf(element);
        if (index == -1) {
            index = LIST.size() - 1;
        }
        return index;
    }
    
    /**
     * Returns the short name of a language, such as {@code en}. A language whose short name is not in the bundles
     * gives its key between {@code >>>} and {@code <<<}; an empty {@code element} gives the empty string.
     *
     * @param element internal name of the language, such as {@code Languages.English}
     */
    public static String getShortString(String element) {
        if (element.isEmpty()) {
            return element;
        }
        try {
            return StringDatabase.getUniqueInstance().getString(element + ".ShortName.Text");
        } catch (MissingResourceException e) {
            return element;
        }
    }
    
    /**
     * Returns the short name of the language at {@code index} in the list, such as {@code en}.
     *
     * @throws IndexOutOfBoundsException if {@code index} is out of range.
     */
    public static String getShortNameByIndex(int index) {
        return StringDatabase.getUniqueInstance().getString(LIST.get(index) + ".ShortName.Text");
    }
    
    public String toString() {
        int i;
        int l = LIST.size();
        String strings = "Languages = ";
        for (i = 0; i < l; i++) {
            strings = strings + "\n" + getString(LIST.get(i));
        }
        return strings + "\n";
    }
}