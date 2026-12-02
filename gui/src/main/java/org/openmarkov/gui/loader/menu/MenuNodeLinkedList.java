/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.loader.menu;

import java.util.LinkedList;

/**
 * MenuNodeLinkedList holds the entries of a menu or of a menu bar, as {@link MenuNode}
 * objects.
 *
 * @author jlgozalo
 * @version 1.0 18/11/2008
 */
public class MenuNodeLinkedList {

	private LinkedList<MenuNode> menuList;

	/**
	 * constructor
	 */
	MenuNodeLinkedList() {

		this.menuList = new LinkedList<>();
	}

	/**
	 * Look for the Menunode element in the list and returns the position
	 *
	 * @param menuNode Menunode element
	 * @return the position of the first ocurrence of a MenuNode element equal
	 * to the specified element or -1 if no matching element is found
	 */
	public int indexOf(MenuNode menuNode) {

		return this.menuList.indexOf(menuNode);
	}

	/**
	 * Look for the first element named sName in the list and returns the
	 * position
	 *
	 * @param sName name of the element
	 * @return the position of the first MenuNode element named {@code sName}; when there is
	 * none, the position of the last element, or -1 if the list is empty
	 */
	public int indexOf(String sName) {

		int pos = -1;
		for (MenuNode nodo : menuList) {
			pos++;
			if (nodo.getName().equals(sName)) {
				// found!!!
				return pos;
			}
		}
		return pos;
	}

	public LinkedList<MenuNode> getMenuList() {

		return menuList;
	}

	public void setMenuList(LinkedList<MenuNode> menuList) {

		this.menuList = menuList;
	}

	/**
	 * @return the number of elements, 0 if there is no list
	 */
	public int getSize() {

		if (menuList != null) {
			return menuList.size();
		}
		return 0;

	}

	/**
	 * @return true if the list has no elements or there is no list
	 */
	public boolean isEmpty() {
        
        return (getSize() == 0);
	}

	/**
	 * get the element at the required position
	 */
	public MenuNode getElementAt(int indexPos) {

		return this.menuList.get(indexPos);
	}

	public String toString() {
		String out = "[MenuNodeLinkedList -> size= " + getSize() + " ,elements= [";
		if (!this.isEmpty()) {
			for (MenuNode node : this.menuList) {
				out += "\n\t\t " + node.toString();
			}
		}
		out += " ] ]";
		return out;
	}

}
