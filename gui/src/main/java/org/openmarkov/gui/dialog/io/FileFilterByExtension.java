/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.io;

import org.openmarkov.core.localize.StringDatabase;

import javax.swing.filechooser.FileFilter;
import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

/**
 * File filter that accepts the directories and the files with one of a list of extensions. It also carries
 * information about the format it stands for, such as the class of its reader or writer.
 *
 * @author jmendoza
 * @version 1.0
 */
public class FileFilterByExtension<T> extends FileFilter {

	/**
	 * Extensions of the files that match this filter, in lower case and without the dot.
	 */
	private final List<String> formatExtensions;

	/**
	 * Name of the format, used to look up the text shown for this filter and to select the filter by name.
	 */
	private String fileDescription;

	private final T formatInfo;
	
	public T getFormatInfo() {
		return this.formatInfo;
	}
	
	/**
	 * Creates a filter for the files whose extension is one of {@code extension}.
	 *
	 * @param formatInfo  information about the format, returned by {@link #getFormatInfo()}
	 * @param extension   extensions in lower case and without the dot; the first one is added to file names typed
	 *                    without any of them
	 * @param description name of the format; the text shown is the string {@code FileExtension.<name>.Description}
	 */
	public FileFilterByExtension(T formatInfo, List<String> extension, String description) {
		this.formatInfo = formatInfo;
		formatExtensions = extension;
		fileDescription = description;
	}

	/**
	 * Accepts the directories and the files whose extension, in lower case, is one of the extensions of this filter.
	 */
	@Override public boolean accept(File file) {
		if (file.isDirectory()) {
			return true;
		}
		String fileExtension = FileFilterByExtension.getExtension(file);
		return formatExtensions.stream().anyMatch(formatExtensions -> formatExtensions.equals(fileExtension));
	}

	/**
	 * Returns the text of the format, looked up from its name, followed by its extensions in parentheses.
	 */
	@Override public String getDescription() {
		return StringDatabase.getUniqueInstance().getString("FileExtension." + getFileDescription() + ".Description")
				+ " (" + formatExtensions.stream()
				                         .map(extension -> "." + extension)
				                         .collect(Collectors.joining(", ")) + ")";

	}
	//CMI

	public String getFileDescription() {
		return fileDescription;
	}

	public void setFileDescription(String fileDescription) {
		this.fileDescription = fileDescription;
	}
	
	/**
	 * Returns the extension of the name of {@code file}, in lower case and without the dot, or an empty string if the
	 * name has none.
	 */
	protected static String getExtension(File file) {
		String name = file.getName();
		int i = name.lastIndexOf('.');
		if ((i > 0) && (i < (name.length() - 1))) {
			return name.substring(i + 1).toLowerCase();
		}
		return "";
	}
	
	public List<String> getExtensions() {
		return this.formatExtensions;
	}
}
