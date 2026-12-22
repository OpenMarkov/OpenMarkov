/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.loader.menu;

import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JMenuBar;

/**
 * MenuNode encapsulates an entry of a menu: its name and its Swing component. An entry
 * whose component is a menu or a menu bar also has the list of its own entries.
 *
 * @author jlgozalo
 * @version 1.0
 */
public class MenuNode {

	/**
	 * name of the node of the menu
	 */
	private String name = "";
	/**
	 * kind of object that is stored in the MenuNode <br>
	 * the object could be: JMenu, JMenuItem, JSeparator, JRadioMenuItem,
	 * JCheckBoxMenuItem
	 */
	private JComponent object = null;
	/**
	 * If object is JMenu, then list will be used to stored the future SubMenu
	 * structure
	 */
	private MenuNodeLinkedList list = null;

	/**
	 * constructor
	 *
	 * @param name   name of the node of the menu
	 * @param object kind of object to store
	 */
	public MenuNode(String name, JComponent object) {

		this.setName(name);
		this.setObject(object);
		if (object instanceof JMenu || object instanceof JMenuBar) {
			this.setList(new MenuNodeLinkedList());
		}
	}

	public String getName() {

		return name;
	}

	public void setName(String name) {

		this.name = name;
	}

	public JComponent getObject() {

		return object;
	}

	public void setObject(JComponent object) {

		this.object = object;
	}

	public MenuNodeLinkedList getList() {

		return list;
	}

	public void setList(MenuNodeLinkedList list) {

		this.list = list;
	}

	public String toString() {
        String out = "[MenuNode → name= " + this.name + " ,object=" + this.getObject().getName();
		if (this.list != null) {
			out += " ,listSize= " + this.getList().getSize() + "\n\t\t" + this.getList().toString();
		} else {
			out += " ,listSize= 0";
		}
		out += " ]";
		return out.toString();
	}
}
