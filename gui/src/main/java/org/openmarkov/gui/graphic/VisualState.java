/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.graphic;

import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.configuration.GUIFonts;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * This class implements the graphic representation of each state that a node
 * has.
 *
 * @author asaez
 * @version 1.0
 */
public final class VisualState extends VisualElement {
    /**
     * Number of decimals
     */
    public static final int NUMBER_OF_DECIMALS = 4;
    /**
     * Font of the states: the font of {@link GUIFonts}, plain, size 11.
     */
    protected static final Font STATES_FONT = GUIFonts.of(Font.PLAIN, 11);
    
    /** How a value is written in the box: a fixed number of decimals, with a point. */
    private static final DecimalFormat VALUE_FORMAT = new DecimalFormat("0." + "0".repeat(NUMBER_OF_DECIMALS),
                                                                        new DecimalFormatSymbols(Locale.US));
    
    /**
     * Space under the last bar of a state that still belongs to its row.
     */
    private static final double ROW_MARGIN_UNDER_THE_BARS = 4;
    
    /**
     * The VisualNode this State is associated to.
     */
    private VisualNode visualNode;
    /**
     * The order number assigned to this State. Determines in which position
     * will be painted this state.
     */
    private int stateIndex;
    /**
     * The name assigned to this State.
     */
    private String stateName;
    /**
     * Array of values assigned to the state. There is one value for each
     * evidence case in memory.
     */
    private final List<Double> stateValues;
    /**
     * This variable indicates which is the position of the arrayList currently
     * selected (corresponding with the current evidence case).
     */
    private int currentStateValue;
    /**
     * Array of booleans that determine whether the state has evidence or not
     */
    private final List<Boolean> evidence;
    
    /**
     * Creates a new State.
     *
     * @param visualNode visualNode to which this State is associated.
     * @param number     order number to be assigned to this State inside the inner
     *                   box.
     * @param name       name of this state.
     * @param numValues  Number of values that has to have each visual state: one per evidence case.
     */
    public VisualState(VisualNode visualNode, int number, String name, int numValues) {
        this.visualNode = visualNode;
        this.stateIndex = number;
        this.stateName = name;
        this.stateValues = new ArrayList<Double>(numValues);
        this.evidence = new ArrayList<>(numValues);
        for (int i = 0; i < numValues; i++) {
            createNewStateValue();
        }
        this.currentStateValue = 0;
    }
    
    /**
     * Writes a value the way the box shows it.
     */
    static String formatValue(double value) {
        return VALUE_FORMAT.format(value);
    }
    
    /**
     * Creates a new State.
     *
     * @param visualNode visualNode to which this State is associated.
     * @param number     order number to be assigned to this State inside the inner
     *                   box.
     * @param name       name of this state.
     */
    public VisualState(VisualNode visualNode, int number, String name) {
        this(visualNode, number, name, 1);
    }
    
    /**
     * Returns the visualNode to which this sate is associated.
     *
     * @return visualNode to which this sate is associated.
     */
    public VisualNode getVisualNode() {
        return this.visualNode;
    }
    
    /**
     * Sets the visualNode to which this sate is associated.
     *
     * @param visualNode the visualNode to which this sate is associated.
     */
    public void setVisualNode(VisualNode visualNode) {
        this.visualNode = visualNode;
    }
    
    /**
     * Returns the order number assigned to this state.
     *
     * @return order number assigned to this state.
     */
    public int getStateIndex() {
        return this.stateIndex;
    }
    
    /**
     * Sets the order number of this state.
     *
     * @param stateIndex the order number of this state.
     */
    public void setStateIndex(int stateIndex) {
        this.stateIndex = stateIndex;
    }
    
    /**
     * Returns the name assigned to this state.
     *
     * @return name assigned to this state.
     */
    public String getStateName() {
        return this.stateName;
    }
    
    /**
     * Sets the name of this state.
     *
     * @param stateName the name of this state.
     */
    public void setStateName(String stateName) {
        this.stateName = stateName;
    }
    
    /**
     * Sets which is the position of the array of values that is selected.
     *
     * @param currentStateValue the position of the array of values to be set.
     */
    public void setCurrentStateValue(int currentStateValue) {
        this.currentStateValue = currentStateValue;
    }
    
    /**
     * Creates a new position in the array of values of the visual state It is
     * initially assigned 0.0 to this new position
     */
    public void createNewStateValue() {
        this.stateValues.add(0.0);
        this.evidence.add(false);
    }
    
    /**
     * Clears all the positions in the array of values of the visual state and
     * creates again the initial position assigning 0.0 to it
     */
    public void clearAllStateValues() {
        this.stateValues.clear();
        this.stateValues.add(0, 0.0);
        this.evidence.clear();
        this.evidence.add(false);
    }
    
    /**
     * Sets the value of this state for the given position of the array (this
     * position matches the evidence case number).
     *
     * @param caseNumber the position in the array to be established
     * @param value      the value to be set
     */
    public void setStateValue(int caseNumber, double value) {
        this.stateValues.set(caseNumber, value);
    }
    
    /**
     * Returns the value of this state for the given evidence case.
     *
     * @param caseNumber the position in the array, which matches the evidence case number
     *
     * @return the value of this state in that case
     */
    public double getStateValue(int caseNumber) {
        return this.stateValues.get(caseNumber);
    }
    
    /**
     * Returns the number of positions in the array. This number is the same
     * that the number of evidence cases in memory and the same that the number
     * of bars that should be painted
     *
     * @return the number of bars to be painted for that state.
     */
    public int getNumberOfValues() {
        return this.stateValues.size();
    }
    
    /**
     * Calculates the row, counted from 1 at the top, that this state occupies inside the
     * inner box. In a {@link FSVariableBox} the states are drawn in reverse order of their
     * index; any other inner box has a single row.
     *
     * @return the position that this state occupies inside the inner box
     */
    private int getStatePosition() {
        InnerBox innerBox = this.visualNode.getInnerBox();
        if (innerBox instanceof FSVariableBox) {
            return (innerBox.getNumStates() - this.stateIndex);
        }
        return 1;
    }
    
    /**
     * Sets the color in which to paint depending on which is the associated
     * evidence case
     *
     * @param caseNumber number of the evidence case
     * @param g          graphics object where paint the node.
     */
    private static void setColorCaseDependent(int caseNumber, Graphics2D g) {
        g.setPaint(GUIColors.Inference.EVIDENCE_CASES_COLORS.get(caseNumber % GUIColors.Inference.EVIDENCE_CASES_COLORS.size())
                                                            .background()
                                                            .getColor());
    }
    
    /**
     * Paints the bar of a state that has no value to show: a dashed line along it.
     *
     * @param x             x coordinate reference for painting
     * @param y             y coordinate reference for painting
     * @param barFullLength length of a full bar
     * @param g             graphics object where paint the node.
     */
    private static void paintNotCompiled(Double x, Double y, double barFullLength, Graphics2D g) {
        Double aux1 = x;
        int aux2 = Double.valueOf(barFullLength / 20).intValue();
        while (aux1 < (x + barFullLength)) {
            g.drawLine(aux1.intValue() + (aux2 / 2), Double.valueOf(y + InnerBox.BAR_HEIGHT / 2).intValue(),
                       aux1.intValue() + aux2 + (aux2 / 2), Double.valueOf(y + InnerBox.BAR_HEIGHT / 2).intValue());
            aux1 += (aux2 * 2);
        }
    }
    
    /**
     * Returns the number of bars of the state: one for each evidence case while the propagation is
     * active, and a single one otherwise.
     */
    private int getNumberOfBars() {
        return this.visualNode.getVisualNetwork().isPropagationActive() ? this.stateValues.size() : 1;
    }
    
    /**
     * Returns the height that each state takes in the inner box: the line of its name and the bars after
     * the first one.
     */
    private double getRowHeight() {
        return InnerBox.STATES_VERTICAL_SEPARATION + (getNumberOfBars() - 1) * InnerBox.BAR_HEIGHT;
    }
    
    /**
     * Returns the vertical position of the first bar of the state at {@code position}, measured from the
     * top border of the inner box.
     */
    private double getFirstBarY(int position) {
        return getRowHeight() * (position - 1) + InnerBox.STATES_VERTICAL_SEPARATION - InnerBox.BAR_HEIGHT - 1;
    }
    
    /**
     * Returns where the row of the state at {@code position} ends, measured from the top border of the
     * inner box.
     */
    private double getRowBottom(int position) {
        return getFirstBarY(position) + getNumberOfBars() * InnerBox.BAR_HEIGHT + ROW_MARGIN_UNDER_THE_BARS;
    }
    
    /**
     * Returns the row of the state across its inner box, measured from the top left corner of the box.
     * The rows of the states of a box cover it without gaps.
     */
    @Override public Shape getShape(Graphics2D g) {
        InnerBox innerBox = this.visualNode.getInnerBox();
        int position = getStatePosition();
        double top = position == 1 ? 0 : getRowBottom(position - 1);
        double bottom = position == innerBox.getNumStates() ? innerBox.getInnerBoxHeight(g) : getRowBottom(position);
        return new Rectangle2D.Double(0, top, InnerBox.BOX_WIDTH, bottom - top);
    }
    
    /**
     * Determines if the point is in the row of the state.
     *
     * @param point point to check, in the coordinates of the network.
     * @param g     graphics where the state is painted.
     */
    @Override public boolean pointIsInsideShape(Point2D.Double point, Graphics2D g) {
        InnerBox innerBox = this.visualNode.getInnerBox();
        Rectangle2D row = getShape(g).getBounds2D();
        double y = point.getY() - this.visualNode.getInnerBoxBounds(g).getY();
        boolean isLastRow = getStatePosition() == innerBox.getNumStates();
        return innerBox.pointIsInsideShape(point, g) && row.getMinY() <= y && (y < row.getMaxY() || isLastRow);
    }
    
    /**
     * Paints the three parts of the visual representation of a state: - The
     * state's name. - Horizontal bars which lengths are proportional to the
     * values assigned to the state for each of the evidence cases in memory. -
     * The value assigned to the state for the current evidence case.
     *
     * @param g graphics object where paint the node.
     */
    @Override public void paint(Graphics2D g) {
        InnerBox innerBox = this.visualNode.getInnerBox();
        double xName = InnerBox.STATES_INDENT;
        double xBar = innerBox.getBarX();
        double xValue = innerBox.getValueX();
        double barFullLength = innerBox.getBarFullLength();
        boolean isNumeric = this.visualNode.getNode().getVariable().getVariableType() == VariableType.NUMERIC;
        double yFirstBar = getFirstBarY(getStatePosition());
        double yText = getRowHeight() * (getStatePosition() - 1) + InnerBox.STATES_VERTICAL_SEPARATION
                + (getNumberOfBars() - 1) * InnerBox.BAR_HEIGHT / 2;
        
        g.setColor(GUIColors.Inference.BOX_TEXT.getColor());
        g.setFont(STATES_FONT);
        // Shortened only to be drawn (error 168)
        g.drawString(adjustText(this.stateName, innerBox.getLabelColumnWidth(), 2, STATES_FONT, g), (int) xName,
                     (int) yText);
        if (getVisualNode().getVisualNetwork().isPropagationActive()) {
            for (int i = 0; i < this.stateValues.size(); i++) {
                g.setPaint(GUIColors.Inference.STATE_BAR_BORDER.getColor());
                g.drawLine(Double.valueOf(xBar - 1).intValue(),
                           Double.valueOf(yFirstBar + (i * InnerBox.BAR_HEIGHT) - 1).intValue(),
                           Double.valueOf(xBar - 1).intValue(),
                           Double.valueOf(yFirstBar + (i * InnerBox.BAR_HEIGHT) + InnerBox.BAR_HEIGHT).intValue());
                g.drawLine(Double.valueOf(xBar + barFullLength).intValue(),
                           Double.valueOf(yFirstBar + (i * InnerBox.BAR_HEIGHT) - 1).intValue(),
                           Double.valueOf(xBar + barFullLength).intValue(),
                           Double.valueOf(yFirstBar + (i * InnerBox.BAR_HEIGHT) + InnerBox.BAR_HEIGHT).intValue());
                setColorCaseDependent(i, g);
                double barLength;
                if (isNumeric) {
                    barLength = ((NumericVariableBox) innerBox).barLength(this.stateValues.get(i), barFullLength);
                } else {
                    barLength = Double.isNaN(this.stateValues.get(i)) ? 0 : this.stateValues.get(i) * barFullLength;
                }
                g.fill(new Rectangle2D.Double(xBar, yFirstBar + (i * InnerBox.BAR_HEIGHT), barLength,
                                              InnerBox.BAR_HEIGHT));
                setColorCaseDependent(this.currentStateValue, g);
                
                if (!Double.isNaN(this.stateValues.get(this.currentStateValue))) {
                    g.drawString(formatValue(this.stateValues.get(this.currentStateValue)), ((int) xValue), (int) yText);
                } else if (!isNumeric) {
                    // The variable does not exist: its first row says so and none has a value
                    g.drawString("-", ((int) xValue), (int) yText);
                    if (this.stateIndex == innerBox.getNumStates() - 1) {
                        g.drawString(StringDatabase.getUniqueInstance().getString("InferenceMode.VariableDoesNotExist"),
                                     (int) xBar + 2, (int) yText);
                    }
                }
            }
        } else {
            g.setPaint(GUIColors.Inference.STATE_BAR_BORDER.getColor());
            g.drawLine(Double.valueOf(xBar - 1).intValue(), Double.valueOf(yFirstBar - 1).intValue(),
                       Double.valueOf(xBar - 1).intValue(), Double.valueOf(yFirstBar + InnerBox.BAR_HEIGHT).intValue());
            g.drawLine(Double.valueOf(xBar + barFullLength).intValue(), Double.valueOf(yFirstBar - 1)
                                                                              .intValue(),
                       Double.valueOf(xBar + barFullLength).intValue(),
                       Double.valueOf(yFirstBar + InnerBox.BAR_HEIGHT).intValue());
            if (getVisualNode().hasAnyFinding()) {
                if (this.evidence.get(this.currentStateValue)) {
                    setColorCaseDependent(this.currentStateValue, g);
                    g.fill(new Rectangle2D.Double(xBar, yFirstBar, barFullLength, InnerBox.BAR_HEIGHT));
                    g.setPaint(GUIColors.Inference.STATE_BAR_BORDER.getColor());
                } else {
                    paintNotCompiled(xBar, yFirstBar, barFullLength, g);
                }
            } else {
                paintNotCompiled(xBar, yFirstBar, barFullLength, g);
            }
        }
        g.setPaint(GUIColors.Inference.BOX_TEXT.getColor());
    }
    
    /**
     * Marks this state as not being the finding of its node in the current evidence case.
     */
    public void removeFinding() {
        this.evidence.set(this.currentStateValue, false);
    }
    
    /**
     * Marks this state as the finding of its node in the current evidence case.
     */
    public void addFinding() {
        this.evidence.set(this.currentStateValue, true);
    }
}
