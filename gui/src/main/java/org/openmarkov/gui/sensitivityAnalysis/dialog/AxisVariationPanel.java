/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.sensitivityAnalysis.dialog;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.DeterministicAxisVariationType;
import org.openmarkov.sensitivityanalysis.model.SensitivityAnalysisConfiguration;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.FlowLayout;

/**
 * Panel with all controls needed to select axis variation of one or two uncertain parameters
 *
 * @author jperez-martin
 */
public class AxisVariationPanel extends JPanel {
    
    private StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    
    /**
     * Sensitivity analysis controller
     */
    private SensitivityAnalysisController controller;
    
    // First axis elements
    /**
     * Panel with the variation of X axis parameter
     */
    private JPanel horizontalVariationPanel;
    
    /**
     * Variation type of X axis
     */
    private DeterministicAxisVariationType typeSelectedX;
    
    /**
     * Selector of variation type on X axis
     */
    private JComboBox<String> variationTypesComboBoxX;
    
    /**
     * Panel with the parameters
     */
    private JPanel variationTypeParametersPanelX;
    
    /**
     * Copies into the variation of X axis what is written in its controls, since a text field passes it on only with
     * Enter; null if the axis has no controls
     */
    private Runnable writtenValuesReaderX;
    
    /**
     * Variation of X axis
     */
    private AxisVariation variationXAxis;
    
    // Second axis elements (same as above but for second axis)
    private JPanel verticalVariationPanel;
    private DeterministicAxisVariationType typeSelectedY;
    private JComboBox<String> variationTypesComboBoxY;
    private JPanel variationTypeParametersPanelY;
    private Runnable writtenValuesReaderY;
    private AxisVariation variationYAxis;
    
    /**
     * Builds the controls of both axes and passes their initial variations to the model. All of them are disabled when
     * the analysis is not deterministic, and those of the vertical axis when the analysis has only one axis.
     *
     * @param controller Controller with the model
     */
    public AxisVariationPanel(SensitivityAnalysisController controller) {
        super();
        this.controller = controller;
        this.setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
        variationXAxis = new AxisVariation();
        variationYAxis = new AxisVariation();
        this.add(getHorizontalVariationPanel());
        this.add(getVerticalVariationPanel());
        
        // Group of flags for the gui
        SensitivityAnalysisConfiguration configuration = controller.getConfiguration();
        
        // Configuration for the first analysis type of deterministic and probabilistic cases
        if (!configuration.isDeterministic()) {
            for (Component component : horizontalVariationPanel.getComponents()) {
                component.setEnabled(false);
            }
            variationTypesComboBoxX.setEnabled(false);
            variationTypeParametersPanelX.setEnabled(false);
            for (Component component : variationTypeParametersPanelX.getComponents()) {
                component.setEnabled(false);
            }
            
            for (Component component : verticalVariationPanel.getComponents()) {
                component.setEnabled(false);
            }
            variationTypesComboBoxY.setEnabled(false);
            variationTypeParametersPanelY.setEnabled(false);
            for (Component component : variationTypeParametersPanelY.getComponents()) {
                component.setEnabled(false);
            }
        } else {
            if (!configuration.isBiaxial()) {
                for (Component component : verticalVariationPanel.getComponents()) {
                    component.setEnabled(false);
                }
                variationTypesComboBoxY.setEnabled(false);
                variationTypeParametersPanelY.setEnabled(false);
                for (Component component : variationTypeParametersPanelY.getComponents()) {
                    component.setEnabled(false);
                }
            }
        }
        
    }
    
    /**
     * Builds the panel for horizontal variation (X axis)
     */
    public JPanel getHorizontalVariationPanel() {
        boolean isXAxis = true;
        horizontalVariationPanel = new JPanel();
        horizontalVariationPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        
        JLabel horizontalVariationLabel = new JLabel(stringDatabase.getString("SensitivityAnalysis.Axis.Horizontal"));
        horizontalVariationPanel.add(horizontalVariationLabel);
        
        horizontalVariationPanel.add(getAxisTypes(isXAxis));
        
        horizontalVariationPanel.add(getVariationTypeParametersPanel(isXAxis));
        return horizontalVariationPanel;
    }
    
    /**
     * Builds the panel for vertical variation (Y axis)
     */
    public JPanel getVerticalVariationPanel() {
        boolean isXAxis = false;
        verticalVariationPanel = new JPanel();
        verticalVariationPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        
        JLabel verticalVariationLabel = new JLabel(stringDatabase.getString("SensitivityAnalysis.Axis.Vertical"));
        verticalVariationPanel.add(verticalVariationLabel);
        
        verticalVariationPanel.add(getAxisTypes(isXAxis));
        
        verticalVariationPanel.add(getVariationTypeParametersPanel(isXAxis));
        
        return verticalVariationPanel;
    }
    
    /**
     * Builds the selector of the variation type of the X or Y axis, with the first type selected; only the Y axis
     * offers the type {@code PREV}, the same variation as the X axis
     *
     * @param isXAxis true if X axis, false if Y axis
     */
    public JComboBox<String> getAxisTypes(boolean isXAxis) {
        JComboBox<String> jComboBox = new JComboBox<>();
        
        for (DeterministicAxisVariationType type : DeterministicAxisVariationType.values()) {
            jComboBox.addItem(stringDatabase.getString(type.toString()));
        }
        
        if (isXAxis) {
            variationTypesComboBoxX = jComboBox;
            variationTypesComboBoxX
                    .removeItem(stringDatabase.getString(DeterministicAxisVariationType.PREV.toString()));
        } else {
            variationTypesComboBoxY = jComboBox;
        }
        
        if (isXAxis) {
            jComboBox.addActionListener(e -> {
                boolean isXaxis = true;
                setVariationTypeParameters(isXaxis);
            });
        } else {
            jComboBox.addActionListener(e -> {
                boolean isXaxis = false;
                setVariationTypeParameters(isXaxis);
            });
        }
        
        jComboBox.setSelectedIndex(0);
        setVariationTypeParameters(isXAxis);
        return jComboBox;
    }
    
    /**
     * Updates the selected variation type of an axis, passes the variation to the model and rebuilds the controls of
     * its value
     *
     * @param isXAxis true if X axis, false if Y axis
     */
    private void setVariationTypeParameters(boolean isXAxis) {
        String selectedItem;
        if (isXAxis) {
            selectedItem = variationTypesComboBoxX.getSelectedItem().toString();
            if (typeSelectedX == null || !selectedItem.equals(stringDatabase.getString(typeSelectedX.toString()))) {
                if (selectedItem.equals(stringDatabase.getString(DeterministicAxisVariationType.PORV.toString()))) {
                    typeSelectedX = DeterministicAxisVariationType.PORV;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.RORV.toString()))) {
                    typeSelectedX = DeterministicAxisVariationType.RORV;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.POPP.toString()))) {
                    typeSelectedX = DeterministicAxisVariationType.POPP;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.UDIN.toString()))) {
                    typeSelectedX = DeterministicAxisVariationType.UDIN;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.PREV.toString()))) {
                    typeSelectedX = DeterministicAxisVariationType.PREV;
                }
                variationXAxis.setVariationType(typeSelectedX);
            }
        } else {
            selectedItem = variationTypesComboBoxY.getSelectedItem().toString();
            if (typeSelectedY == null || !selectedItem.equals(stringDatabase.getString(typeSelectedY.toString()))) {
                if (selectedItem.equals(stringDatabase.getString(DeterministicAxisVariationType.PORV.toString()))) {
                    typeSelectedY = DeterministicAxisVariationType.PORV;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.RORV.toString()))) {
                    typeSelectedY = DeterministicAxisVariationType.RORV;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.POPP.toString()))) {
                    typeSelectedY = DeterministicAxisVariationType.POPP;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.UDIN.toString()))) {
                    typeSelectedY = DeterministicAxisVariationType.UDIN;
                } else if (selectedItem
                        .equals(stringDatabase.getString(DeterministicAxisVariationType.PREV.toString()))) {
                    typeSelectedY = DeterministicAxisVariationType.PREV;
                }
                variationYAxis.setVariationType(typeSelectedY);
            }
        }
        updateController(isXAxis);
        setMainPanel(isXAxis);
        
    }
    
    /**
     * Builds the controls for the value of the selected variation type of an axis, with predefined values, and sets
     * the initial value in the variation of that axis. The panel is empty for {@code PREV}
     *
     * @param isXAxis true if X axis, false if Y axis
     */
    public JPanel getVariationTypeParametersPanel(boolean isXAxis) {
        JPanel panel = new JPanel();
        DeterministicAxisVariationType type;
        if (isXAxis) {
            variationTypeParametersPanelX = panel;
            type = typeSelectedX;
        } else {
            variationTypeParametersPanelY = panel;
            type = typeSelectedY;
        }
        Runnable writtenValuesReader = null;
        
        // Set the predefined percentages and create the action listener to update model for each variation type
        if (type == DeterministicAxisVariationType.PORV) {
            JComboBox<Double> percentage = new JComboBox<>();
            percentage.addItem(10.0);
            percentage.addItem(20.0);
            percentage.addItem(25.0);
            percentage.setEditable(true);
            
            if (isXAxis) {
                percentage.addActionListener(e -> {
                    double percetangeOverReferenceValueX = numberOf(((JComboBox<?>) e.getSource()).getSelectedItem());
                    setVariationAxisValue(percetangeOverReferenceValueX, true);
                });
            } else {
                percentage.addActionListener(e -> {
                    double percetangeOverReferenceValueY = numberOf(((JComboBox<?>) e.getSource()).getSelectedItem());
                    setVariationAxisValue(percetangeOverReferenceValueY, false);
                });
            }
            percentage.setSelectedItem(25.0);
            setVariationAxisValue(25.0, isXAxis);
            writtenValuesReader = () -> setVariationAxisValue(numberOf(percentage.getEditor().getItem()), isXAxis);
            
            panel.add(percentage);
            panel.add(new JLabel("%"));
            
        } else if (type == DeterministicAxisVariationType.RORV) {
            JComboBox<Double> ratio = new JComboBox<>();
            ratio.addItem(1.10);
            ratio.addItem(1.25);
            ratio.addItem(1.50);
            ratio.addItem(2.00);
            ratio.setEditable(true);
            if (isXAxis) {
                ratio.addActionListener(e -> {
                    double ratioOverReferenceValueX = numberOf(((JComboBox<?>) e.getSource()).getSelectedItem());
                    setVariationAxisValue(ratioOverReferenceValueX, true);
                });
            } else {
                ratio.addActionListener(e -> {
                    double ratioOverReferenceValueY = numberOf(((JComboBox<?>) e.getSource()).getSelectedItem());
                    setVariationAxisValue(ratioOverReferenceValueY, false);
                });
            }
            setVariationAxisValue(1.10, isXAxis);
            writtenValuesReader = () -> setVariationAxisValue(numberOf(ratio.getEditor().getItem()), isXAxis);
            
            panel.add(ratio);
            
        } else if (type == DeterministicAxisVariationType.POPP) {
            JComboBox<Double> percentaje = new JComboBox<>();
            percentaje.addItem(80.0);
            percentaje.addItem(90.0);
            percentaje.addItem(95.0);
            percentaje.addItem(100.0);
            percentaje.setEditable(true);
            if (isXAxis) {
                percentaje.addActionListener(e -> {
                    double percetangeOfParameterProbabilityX = numberOf(
                            ((JComboBox<?>) e.getSource()).getSelectedItem());
                    setVariationAxisValue(percetangeOfParameterProbabilityX, true);
                });
            } else {
                percentaje.addActionListener(e -> {
                    double percetangeOfParameterProbabilityY = numberOf(
                            ((JComboBox<?>) e.getSource()).getSelectedItem());
                    setVariationAxisValue(percetangeOfParameterProbabilityY, false);
                });
            }
            setVariationAxisValue(80.0, isXAxis);
            writtenValuesReader = () -> setVariationAxisValue(numberOf(percentaje.getEditor().getItem()), isXAxis);
            panel.add(percentaje);
            panel.add(new JLabel("%"));
            
        } else if (type == DeterministicAxisVariationType.UDIN) {
            panel.add(new JLabel(stringDatabase.getString("SensitivityAnalysis.General.From")));
            JTextField lowerBoundTextField = new JTextField(5);
            lowerBoundTextField.setText("0.000");
            setBoundValue(0, true, isXAxis);
            if (isXAxis) {
                lowerBoundTextField.addActionListener(e -> {
                    String lowerBoundString = ((JTextField) e.getSource()).getText();
                    double lowerBound = numberOf(lowerBoundString);
                    setBoundValue(lowerBound, true, true);
                });
            } else {
                lowerBoundTextField.addActionListener(e -> {
                    String lowerBoundString = ((JTextField) e.getSource()).getText();
                    double lowerBound = numberOf(lowerBoundString);
                    setBoundValue(lowerBound, true, false);
                });
            }
            
            panel.add(lowerBoundTextField);
            
            panel.add(new JLabel(stringDatabase.getString("SensitivityAnalysis.General.To")));
            JTextField upperBoundTextField = new JTextField(5);
            upperBoundTextField.setText("1.000");
            setBoundValue(1, false, isXAxis);
            
            if (isXAxis) {
                upperBoundTextField.addActionListener(e -> {
                    String upperBoundString = ((JTextField) e.getSource()).getText();
                    double upperBound = numberOf(upperBoundString);
                    setBoundValue(upperBound, false, true);
                    
                });
            } else {
                upperBoundTextField.addActionListener(e -> {
                    String upperBoundString = ((JTextField) e.getSource()).getText();
                    double upperBound = numberOf(upperBoundString);
                    setBoundValue(upperBound, false, false);
                });
            }
            
            panel.add(upperBoundTextField);
            writtenValuesReader = () -> {
                setBoundValue(numberOf(lowerBoundTextField.getText()), true, isXAxis);
                setBoundValue(numberOf(upperBoundTextField.getText()), false, isXAxis);
            };
        }
        if (isXAxis) {
            writtenValuesReaderX = writtenValuesReader;
        } else {
            writtenValuesReaderY = writtenValuesReader;
        }
        
        return panel;
    }
    
    /**
     * Rebuilds the controls of the value of one axis, once the panels of both axes exist
     *
     * @param isXAxis true if X axis, false if Y axis
     */
    private void setMainPanel(boolean isXAxis) {
        if (variationTypeParametersPanelX != null && variationTypeParametersPanelY != null) {
            if (isXAxis) {
                horizontalVariationPanel.setVisible(false);
                horizontalVariationPanel.remove(variationTypeParametersPanelX);
                variationTypeParametersPanelX = null;
                horizontalVariationPanel.add(getVariationTypeParametersPanel(isXAxis));
                horizontalVariationPanel.setVisible(true);
            } else {
                verticalVariationPanel.setVisible(false);
                verticalVariationPanel.remove(variationTypeParametersPanelY);
                variationTypeParametersPanelY = null;
                verticalVariationPanel.add(getVariationTypeParametersPanel(isXAxis));
                verticalVariationPanel.setVisible(true);
            }
        }
    }
    
    /**
     * Set bounds for user defined intervals
     *
     * @param value        selected value
     * @param isLowerBound true if lower bound, false if upperbound
     * @param isXAxis      true if X axis, false if Y axis
     */
    public void setBoundValue(double value, boolean isLowerBound, boolean isXAxis) {
        if (isXAxis) {
            if (isLowerBound) {
                variationXAxis.getVariationBounds()[0] = value;
            } else {
                variationXAxis.getVariationBounds()[1] = value;
            }
            
        } else {
            if (isLowerBound) {
                variationYAxis.getVariationBounds()[0] = value;
            } else {
                variationYAxis.getVariationBounds()[1] = value;
            }
        }
        updateController(isXAxis);
        
    }
    
    /**
     * Update variation axis value
     *
     * @param value   Selected value
     * @param isXAxis true if X axis, false if Y axis
     */
    public void setVariationAxisValue(double value, boolean isXAxis) {
        if (isXAxis) {
            variationXAxis.setVariationValue(value);
        } else {
            variationYAxis.setVariationValue(value);
        }
        
        updateController(isXAxis);
    }
    
    /**
     * Passes the variation of an axis to the model; with {@code PREV}, the vertical axis gets the variation of the
     * horizontal one
     *
     * @param isXAxis true if X axis, false if Y axis
     */
    private void updateController(boolean isXAxis) {
        if (isXAxis) {
            controller.getSensitivityAnalysisModel().setHorizontalAxisVariation(variationXAxis);
        } else {
            // If the variation type is "Same as previous" we need to select the same variation as the X axis.
            if (typeSelectedY == DeterministicAxisVariationType.PREV) {
                controller.getSensitivityAnalysisModel().setVerticalAxisVariation(variationXAxis);
            } else {
                controller.getSensitivityAnalysisModel().setVerticalAxisVariation(variationYAxis);
            }
            
        }
    }
    
    /**
     * Copies into the variation of each axis in use what is written in its controls, and checks that each variation
     * spans an interval: without width, the plots cannot draw their axes (error 256).
     *
     * @return the text that says what is wrong, or null if the analysis can be run
     */
    public @Nullable String problemWithTheVariations() {
        SensitivityAnalysisConfiguration configuration = controller.getConfiguration();
        if (!configuration.isDeterministic()) {
            return null;
        }
        String problem = problemWith(variationXAxis, writtenValuesReaderX);
        if (!configuration.isBiaxial()) {
            return problem == null ? null : stringDatabase.getString(problem);
        }
        if (problem != null) {
            return stringDatabase.getFormattedString("SensitivityAnalysis.Axis.Invalid.Horizontal",
                                                     stringDatabase.getString(problem));
        }
        if (typeSelectedY != DeterministicAxisVariationType.PREV) {
            problem = problemWith(variationYAxis, writtenValuesReaderY);
        }
        return problem == null ? null : stringDatabase.getFormattedString("SensitivityAnalysis.Axis.Invalid.Vertical",
                                                                          stringDatabase.getString(problem));
    }
    
    private static @Nullable String problemWith(AxisVariation variation, @Nullable Runnable writtenValuesReader) {
        if (writtenValuesReader != null) {
            writtenValuesReader.run();
        }
        return problemWith(variation);
    }
    
    /**
     * @param variation variation of one axis
     *
     * @return the key of the text that says why {@code variation} does not span an interval, or null if it does
     */
    public static @Nullable String problemWith(AxisVariation variation) {
        double value = variation.getVariationValue();
        double[] bounds = variation.getVariationBounds();
        boolean spansAnInterval = switch (variation.getVariationType()) {
            case PORV -> value > 0 && value < Double.POSITIVE_INFINITY;
            // A ratio of 1 leaves each parameter at its reference value, and below 1 the interval is reversed
            case RORV -> value > 1 && value < Double.POSITIVE_INFINITY;
            // Above 100 % no interval of a distribution has that probability
            case POPP -> value > 0 && value <= 100;
            case UDIN -> bounds[0] < bounds[1] && Double.isFinite(bounds[0]) && Double.isFinite(bounds[1]);
            case PREV -> true;
        };
        return spansAnInterval ? null : "SensitivityAnalysis.Axis.Invalid." + variation.getVariationType().name();
    }
    
    /**
     * @param item an item of a combo box or the text of a text field
     *
     * @return {@code item} as a number, or NaN if it is not one
     */
    static double numberOf(@Nullable Object item) {
        if (item instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(item));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
    
}
