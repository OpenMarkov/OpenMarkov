/* Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.exception.OtherPropertyAlreadyExistsException;
import org.openmarkov.gui.exception.OtherPropertyNameIsUsedByTheProgramException;
import org.openmarkov.io.probmodel.strings.NodePropertiesOfTheProgram;
import org.openmarkov.java.collectionsUtils.arrayUtils.ArrayUtils;
import org.openmarkov.java.collectionsUtils.arrayUtils.MapUtils;

import java.util.AbstractMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Edit that adds, removes, renames or moves up or down one of the additional properties of a node or of a network,
 * supporting undo.
 *
 * @author agoni
 * @version 1.1 jrico. Simplified edit and corrected a bug where the "Rename", "Up" and "Down" operations would throw
 * exceptions.
 */

public class OtherPropertyEdit extends PNEdit {
    
    /** The last properties before the edition */
    private final Map<String, String> oldProperties;
    /** The properties after the edition */
    private Map<String, String> newProperties;
    /** The name and the value of the new property, for ADD and RENAME */
    private final String[] newProperty;
    /** The action to carry out */
    private final String otherPropertyAction;
    /** the index (in the table) associated to the property to edit */
    private final int propertyIndex;
    /** The node that the property belongs to */
    private final @Nullable Node node;
    
    /**
     * Creates a new {@code OtherPropertyEdit} to carry out the specified
     * action on the specified property.
     *
     * @param node                the node that will be edited.
     * @param otherPropertyAction the action to carry out: "ADD", "REMOVE", "RENAME", "UP" or "DOWN"
     * @param propertyIndex       the index (in the table) associated to the property to edit
     * @param newData             the name ({@code newData[0]}) and the value ({@code newData[1]}) of the property, if
     *                            the action is ADD or RENAME
     */
    public OtherPropertyEdit(Node node, String otherPropertyAction, int propertyIndex, String[] newData) {
        super(node.getProbNet());
        this.node = node;
        this.oldProperties = new LinkedHashMap<>(node.getAdditionalProperties());
        this.propertyIndex = propertyIndex;
        this.newProperty = newData;
        this.otherPropertyAction = otherPropertyAction;
    }
    
    /**
     * Creates a new {@code OtherPropertyEdit} to carry out the specified
     * action on the specified property.
     *
     * @param probNet             the network whose additional properties will be edited
     * @param otherPropertyAction the action to carry out: "ADD", "REMOVE", "RENAME", "UP" or "DOWN"
     * @param propertyIndex       the index (in the table) associated to the property to edit
     * @param newData             the name ({@code newData[0]}) and the value ({@code newData[1]}) of the property, if
     *                            the action is ADD or RENAME
     */
    public OtherPropertyEdit(ProbNet probNet, String otherPropertyAction, int propertyIndex, String[] newData) {
        super(probNet);
        this.node = null;
        this.oldProperties = new LinkedHashMap<>(probNet.getAdditionalProperties());
        this.propertyIndex = propertyIndex;
        this.newProperty = newData;
        this.otherPropertyAction = otherPropertyAction;
    }
    
    /**
     * Applies the action. ADD with the name of an existing property replaces its value.
     *
     * @throws OtherPropertyAlreadyExistsException          if RENAME gives the property the name of another one
     * @throws OtherPropertyNameIsUsedByTheProgramException if, on a node, ADD or RENAME uses a name under which the
     *                                                      files keep data of the program
     */
    @Override protected void doEdit()
            throws OtherPropertyAlreadyExistsException, OtherPropertyNameIsUsedByTheProgramException {
        switch (this.otherPropertyAction) {
            case "ADD" -> {
                this.checkTheProgramDoesNotUseTheName(this.newProperty[0]);
                this.newProperties = new LinkedHashMap<>(this.oldProperties);
                this.newProperties.put(this.newProperty[0], this.newProperty[1]);
            }
            case "REMOVE" -> {
                this.newProperties = new LinkedHashMap<>(this.oldProperties);
                String key = this.oldProperties.keySet().toArray()[this.propertyIndex].toString();
                this.newProperties.remove(key);
            }
            case "RENAME" -> {
                var newPropertiesArray = MapUtils.mapToArray(this.oldProperties);
                String key = this.newProperty[0];
                if (!key.equals(newPropertiesArray[this.propertyIndex].getKey())) {
                    this.checkTheProgramDoesNotUseTheName(key);
                }
                var indexOfRepeatedKey = IntStream.range(0, newPropertiesArray.length)
                                                  .filter(i -> Objects.equals(newPropertiesArray[i].getKey(), key))
                                                  .findFirst();
                if (indexOfRepeatedKey.isPresent() && indexOfRepeatedKey.getAsInt() != this.propertyIndex) {
                    throw new OtherPropertyAlreadyExistsException(key, this);
                }
                newPropertiesArray[this.propertyIndex] = new AbstractMap.SimpleEntry<>(key, this.newProperty[1]);
                this.newProperties = ArrayUtils.arrayToLinkedMap(newPropertiesArray);
            }
            case "DOWN" -> {
                var newPropertiesArray = MapUtils.mapToArray(this.oldProperties);
                ArrayUtils.swapElements(newPropertiesArray, this.propertyIndex, this.propertyIndex + 1);
                this.newProperties = ArrayUtils.arrayToLinkedMap(newPropertiesArray);
            }
            case "UP" -> {
                var newPropertiesArray = MapUtils.mapToArray(this.oldProperties);
                ArrayUtils.swapElements(newPropertiesArray, this.propertyIndex, this.propertyIndex - 1);
                this.newProperties = ArrayUtils.arrayToLinkedMap(newPropertiesArray);
            }
        }
        this.setProperties(this.newProperties);
    }
    
    /** A property of a node cannot have a name under which the files keep data of the program. */
    private void checkTheProgramDoesNotUseTheName(String name) throws OtherPropertyNameIsUsedByTheProgramException {
        if (this.node != null && NodePropertiesOfTheProgram.NAMES.contains(name)) {
            throw new OtherPropertyNameIsUsedByTheProgramException(name, this);
        }
    }
    
    @Override public void redo() {
        this.setProperties(this.newProperties);
    }
    
    @Override public void undo() {
        this.setProperties(this.oldProperties);
    }
    
    private void setProperties(Map<String, String> newProperties) {
        if (this.node != null) {
            this.node.setAdditionalProperties(newProperties);
        } else if (this.probNet != null) {
            this.probNet.setAdditionalProperties(newProperties);
        }
    }
    
}
