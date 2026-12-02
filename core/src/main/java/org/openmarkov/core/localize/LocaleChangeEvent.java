/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.localize;

import java.util.EventObject;
import java.util.Locale;

/**
 * Event for Locale Changes in the OPENMARKOV project
 *
 * @author jlgozalo
 * @version 1.0 26 Jun 2009
 */
public class LocaleChangeEvent extends EventObject {

	/**
	 * internal serial id
	 */
	private static final long serialVersionUID = 1L;
	/**
	 * the language of the locale
	 */
    private final String language;
	/**
	 * the locale
	 */
    private final Locale locale;

	/**
	 * default LocaleChangeEvent constructor when the language is set. In this
	 * case, the locale for the LocaleChangeEvent is internally set.
	 */
	public LocaleChangeEvent(Object source, final String language) {

		super(source);
		this.language = language;
		// One single mapping language -> locale, the same one StringDatabase uses.
		locale = Locale.of(language);
	}

	/**
	 * default LocaleChangeEvent constructor when the locale is set. In this
	 * case, the language for the LocaleChangeEvent is internally set: {@code "es"}
	 * for the locale {@code es}, and {@code "en"} for any other one.
	 */
	public LocaleChangeEvent(Object source, final Locale locale) {

		super(source);
		this.locale = locale;
		if (locale.equals(Locale.ENGLISH)) {
			language = "en";
		} else if (locale.toString().equals("es")) {
			language = "es";
		} else {
			language = "en";
		}

	}

	/**
	 * get the language of the LocaleChangeEvent
	 */
	public String getLanguage() {

		return language;
	}

	public Locale getLocale() {

		return locale;
	}
}