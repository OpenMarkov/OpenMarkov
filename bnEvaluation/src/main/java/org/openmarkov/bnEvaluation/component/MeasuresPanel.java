package org.openmarkov.bnEvaluation.component;

import org.jdesktop.swingx.VerticalLayout;
import org.openmarkov.bnEvaluation.Coherence;
import org.openmarkov.bnEvaluation.measures.MeasureMatrix;
import org.openmarkov.bnEvaluation.measures.MeasureType;
import org.openmarkov.bnEvaluation.measures.MeasureValue;
import org.openmarkov.bnEvaluation.measures.MeasuresSet;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.Component;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Stream;

/**
 * Panel, titled "Measures", where the user selects the evaluation measures: the predictive capacity
 * (confusion matrix) on a chosen classification variable, optionally with the probabilities of each
 * case. It also has checkboxes for the log-likelihood and the score metrics, which are hidden and
 * ticked, so those measures are always included.
 */
public class MeasuresPanel extends JPanel {
    
    private JCheckBox CMMeasuresCheck;
    private JLabel clasVariableLabel;
    private JCheckBox showIndProbCheckBox;
    private JComboBox<String> existingVariablesComboBox;
    private JCheckBox logLikelihoodMeasureCheck;
    private JCheckBox scoreMeasuresCheck;
    
    private JCheckBox BayesianMetricCheck;
    private JCheckBox AicMetricCheck;
    private JCheckBox EntropyMetricCheck;
    private JCheckBox BdeMetricCheck;
    private JCheckBox K2MetricCheck;
    private JCheckBox MDLMetricCheck;
    
    private JPanel variablesPanel;
    private JScrollPane variablesScrollPanel;
    
    public MeasuresPanel() {
        initialize();
    }
    
    /**
     * Creates the checkboxes, the classification-variable combo box and the layout of this panel, and
     * returns this panel.
     */
    private JPanel initialize() {
        this.setBorder(BorderFactory.createTitledBorder("Measures"));
        
        // create components
        CMMeasuresCheck = new JCheckBox("Predictive capacity");
        clasVariableLabel = new JLabel("Classification variable");
        showIndProbCheckBox = new JCheckBox("Show individual probabilities");
        existingVariablesComboBox = new JComboBox<>();
        existingVariablesComboBox.addItem("select variable");
        logLikelihoodMeasureCheck = new JCheckBox("Goodness of fit Log-Likelihood measures");
        scoreMeasuresCheck = new JCheckBox("Score measures:");
        BayesianMetricCheck = new JCheckBox("Bayesian");
        AicMetricCheck = new JCheckBox("AIC");
        EntropyMetricCheck = new JCheckBox("Entropy");
        BdeMetricCheck = new JCheckBox("BDe");
        K2MetricCheck = new JCheckBox("K2");
        MDLMetricCheck = new JCheckBox("MDL");
        logLikelihoodMeasureCheck.setSelected(true);
        scoreMeasuresCheck.setSelected(true);
        BayesianMetricCheck.setSelected(true);
        AicMetricCheck.setSelected(true);
        EntropyMetricCheck.setSelected(true);
        BdeMetricCheck.setSelected(true);
        K2MetricCheck.setSelected(true);
        MDLMetricCheck.setSelected(true);
        logLikelihoodMeasureCheck.setVisible(false);
        scoreMeasuresCheck.setVisible(false);
        BayesianMetricCheck.setVisible(false);
        AicMetricCheck.setVisible(false);
        EntropyMetricCheck.setVisible(false);
        BdeMetricCheck.setVisible(false);
        K2MetricCheck.setVisible(false);
        MDLMetricCheck.setVisible(false);
        
        variablesPanel = new JPanel();
        variablesPanel.setLayout(new VerticalLayout());
        variablesPanel.setBorder(BorderFactory.createTitledBorder("Show individual probabilities for"));
        variablesScrollPanel = new JScrollPane(variablesPanel);
        
        CMMeasuresCheck.addActionListener(e -> CMMeasuresCheckActionPerformed());
        CMMeasuresCheckActionPerformed();
        scoreMeasuresCheck.addActionListener(e -> this.metricsCheckboxes().forEach(metricCheckboxes -> {
            metricCheckboxes.setSelected(scoreMeasuresCheck.isSelected());
        }));
        this.metricsCheckboxes().forEach(metricCheckboxes -> {
            metricCheckboxes.addChangeListener(e -> {
                if (this.metricsCheckboxes().allMatch(AbstractButton::isSelected)) {
                    scoreMeasuresCheck.setSelected(true);
                }
                if (this.metricsCheckboxes().noneMatch(AbstractButton::isSelected)) {
                    scoreMeasuresCheck.setSelected(false);
                }
            });
        });
        
        // add components to measuresPanel with a GroupLayout
        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        
        layout.setHorizontalGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        // 1. Existing layout wrapped in a sequential group with margins
                                        .addGroup(layout.createSequentialGroup()
                                                        .addGap(10)
                                                        .addGroup(layout.createParallelGroup()
                                                                        .addComponent(CMMeasuresCheck)
                                                                        .addGroup(layout.createSequentialGroup()
                                                                                        .addGap(20)
                                                                                        .addComponent(clasVariableLabel))
                                                                        .addComponent(logLikelihoodMeasureCheck)
                                                                        .addComponent(scoreMeasuresCheck)
                                                                        .addGroup(layout.createSequentialGroup()
                                                                                        .addGap(20)
                                                                                        .addComponent(EntropyMetricCheck))
                                                                        .addGroup(layout.createSequentialGroup()
                                                                                        .addGap(20)
                                                                                        .addComponent(AicMetricCheck))
                                                                        .addGroup(layout.createSequentialGroup()
                                                                                        .addGap(20)
                                                                                        .addComponent(BayesianMetricCheck))
                                                        )
                                                        .addGroup(layout.createParallelGroup()
                                                                        .addComponent(existingVariablesComboBox, 250, 250, 250)
                                                                        .addComponent(BdeMetricCheck)
                                                                        .addComponent(K2MetricCheck)
                                                                        .addComponent(MDLMetricCheck))
                                                        .addGap(20)
                                                        .addGroup(layout.createParallelGroup()
                                                                        .addGap(20)
                                                                        .addComponent(showIndProbCheckBox))
                                                        .addGap(20)
                                        )
                                        // 2. Scroll panel spanning the maximum width (matching margins)
                                        .addGroup(layout.createSequentialGroup()
                                                        .addGap(10)
                                                        .addComponent(variablesScrollPanel, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addGap(20)
                                        )
        );
        
        layout.setVerticalGroup(layout.createSequentialGroup()
                                      .addComponent(CMMeasuresCheck)
                                      .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                      .addComponent(clasVariableLabel)
                                                      .addComponent(existingVariablesComboBox, 20, 20, 20)
                                                      .addComponent(showIndProbCheckBox))
                                      .addGap(5)
                                      .addComponent(logLikelihoodMeasureCheck)
                                      .addGap(5)
                                      .addComponent(scoreMeasuresCheck)
                                      .addGroup(layout.createParallelGroup()
                                                      .addComponent(BayesianMetricCheck)
                                                      .addComponent(BdeMetricCheck))
                                      .addGroup(layout.createParallelGroup()
                                                      .addComponent(EntropyMetricCheck)
                                                      .addComponent(K2MetricCheck))
                                      .addGroup(layout.createParallelGroup()
                                                      .addComponent(AicMetricCheck)
                                                      .addComponent(MDLMetricCheck))
                                      .addGap(15) // Spacing before the panel
                                      .addComponent(variablesScrollPanel, 200, GroupLayout.DEFAULT_SIZE, 200) // Height bounds & vertical stretch
        );
        showIndProbCheckBox.addChangeListener(e -> {
            recheckCheckboxes();
        });
        existingVariablesComboBox.addItemListener(new ItemListener() {
            @Override public void itemStateChanged(ItemEvent e) {
                recheckCheckboxes();
            }
        });
        return this;
    }
    
    private void recheckCheckboxes() {
        var selected = existingVariablesComboBox.getSelectedItem();
        Arrays.stream(variablesPanel.getComponents())
              .map(JCheckBox.class::cast)
              .forEach(checkbox -> {
                  boolean equals = checkbox.getText().equals(selected);
                  checkbox.setEnabled(!equals && showIndProbCheckBox.isSelected() && isEnabled());
                  if (equals) {
                      checkbox.setSelected(true);
                  }
              });
        variablesPanel.setEnabled(isEnabled() && showIndProbCheckBox.isSelected());
    }
    
    /** Returns the names of the variables ticked in the "Show individual probabilities for" list. */
    public Collection<String> getSelectedVariables() {
        return Arrays.stream(this.variablesPanel.getComponents())
                     .map(JCheckBox.class::cast)
                     .filter(JCheckBox::isSelected)
                     .map(JCheckBox::getText)
                     .toList();
    }
    
    /**
     * Enables the classification-variable label and combo box and the "Show individual probabilities"
     * checkbox only when the predictive-capacity checkbox is ticked.
     */
    private void CMMeasuresCheckActionPerformed() {
        clasVariableLabel.setEnabled(CMMeasuresCheck.isSelected());
        existingVariablesComboBox.setEnabled(CMMeasuresCheck.isSelected());
        showIndProbCheckBox.setEnabled(CMMeasuresCheck.isSelected());
    }
    
    /**
     * Returns a stream of the individual score metric checkboxes.
     *
     * @return stream of score metric checkboxes
     */
    public Stream<JCheckBox> metricsCheckboxes() {
        return Stream.of(BayesianMetricCheck, AicMetricCheck, EntropyMetricCheck, BdeMetricCheck, K2MetricCheck, MDLMetricCheck);
    }
    
    /**
     * Returns a stream of all measure-related checkboxes (confusion matrix, log-likelihood, and all scores).
     *
     * @return stream of all measure checkboxes
     */
    public Stream<JCheckBox> allMeasureRelatedCheckboxes() {
        return Stream.of(CMMeasuresCheck,
                         logLikelihoodMeasureCheck,
                         scoreMeasuresCheck,
                         BayesianMetricCheck, AicMetricCheck, EntropyMetricCheck, BdeMetricCheck, K2MetricCheck, MDLMetricCheck);
    }
    
    /**
     * Fills the classification variable combo box and the "Show individual probabilities for" list
     * with the given variable names, replacing the previous ones.
     *
     * @param variables the variable names to show
     */
    public void changeVariables(Collection<String> variables) {
        existingVariablesComboBox.removeAllItems();
        variables.forEach(existingVariablesComboBox::addItem);
        variablesPanel.removeAll();
        variables.stream().sorted().forEach(var -> variablesPanel.add(new JCheckBox(var)));
        recheckCheckboxes();
    }
    
    /**
     * Returns a user-facing error message if the current selection cannot be evaluated against
     * {@code netdatabase}, or {@code null} if it is valid. When the predictive-capacity (confusion
     * matrix) measure is selected it needs a classification variable that exists in the database;
     * the combo box may be empty (see {@link #changeVariables}), in which case there is nothing to
     * select and evaluating would fail later with a null reference.
     *
     * @param netdatabase the database whose variables back the classification combo box
     *
     * @return an error message to show the user, or {@code null} if the selection is valid
     */
    public String validateSelection(CaseDatabase netdatabase) {
        if (CMMeasuresCheck.isSelected()) {
            Object selected = existingVariablesComboBox.getSelectedItem();
            if (selected == null || netdatabase.getVariable(selected.toString()) == null) {
                return "Select a classification variable for the predictive-capacity measure.";
            }
        }
        return null;
    }
    
    /**
     * Builds a {@link MeasuresSet} based on the currently selected checkboxes and options.
     * Call {@link #validateSelection(CaseDatabase)} first: this method assumes the selection is
     * valid (e.g. a classification variable is selected when the predictive-capacity measure is on).
     *
     * @param title       descriptive title for the evaluation
     * @param coherence   the coherence level between network and database
     * @param netdatabase the case database aligned to the network variables
     *
     * @return a configured {@link MeasuresSet} ready for evaluation
     */
    public MeasuresSet measuresSet(String title, Coherence coherence, CaseDatabase netdatabase) {
        MeasuresSet measuresSet = new MeasuresSet(title);
        if (coherence == Coherence.WEAK) {
            measuresSet.setNotAllVariablesAreUsed();
        }
        if (CMMeasuresCheck.isSelected()) {
            // the variables in netdatabase are the same variables of probNet
            String selectedVariableName = existingVariablesComboBox.getSelectedItem().toString();
            Variable var = netdatabase.getVariable(selectedVariableName);
            State[] states = var.getStates();
            String[] statesNames = new String[states.length];
            for (int i = 0; i < states.length; i++) {
                statesNames[i] = states[i].toString();
            }
            MeasureMatrix measureCM = new MeasureMatrix(MeasureType.CONFUSIONMATRIX,
                                                        statesNames, var.getName());
            if (showIndProbCheckBox.isSelected()) {
                var variablesForProbabilities = this.getSelectedVariables();
                measureCM.setShowIndividualProb();
            }
            measuresSet.addMeasureMatrix(measureCM);
        }
        if (logLikelihoodMeasureCheck.isSelected()) {
            MeasureValue measure = new MeasureValue(MeasureType.LOGLIKELIHOOD);
            measuresSet.addMeasureValue(measure);
        }
        if (BayesianMetricCheck.isSelected()) {
            measuresSet.addMeasureValue(new MeasureValue(MeasureType.BAYES));
        }
        if (AicMetricCheck.isSelected()) {
            measuresSet.addMeasureValue(new MeasureValue(MeasureType.AIC));
        }
        if (EntropyMetricCheck.isSelected()) {
            measuresSet.addMeasureValue(new MeasureValue(MeasureType.ENTROPY));
        }
        if (BdeMetricCheck.isSelected()) {
            measuresSet.addMeasureValue(new MeasureValue(MeasureType.BDE));
        }
        if (K2MetricCheck.isSelected()) {
            measuresSet.addMeasureValue(new MeasureValue(MeasureType.K2));
        }
        if (MDLMetricCheck.isSelected()) {
            measuresSet.addMeasureValue(new MeasureValue(MeasureType.MDL));
        }
        return measuresSet;
    }
    
    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        recheckCheckboxes();
        if (enabled) {
            this.allMeasureRelatedCheckboxes().forEach(checkbox -> checkbox.setEnabled(true));
            CMMeasuresCheckActionPerformed();
        } else {
            for (Component component : this.getComponents()) {
                component.setEnabled(false);
            }
        }
    }
    
    
}
