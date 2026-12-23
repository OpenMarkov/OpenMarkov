/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.core.SetPotentialEdit;
import org.openmarkov.core.action.core.SetPotentialVariablesEdit;
import org.openmarkov.core.developmentStaticAnalysis.ToCheck;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.logging.OpenMarkovLogger;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.potential.CycleLengthShift;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.potential.operation.LinkRestrictionPotentialOperations;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.gui.action.AugmentedPotentialValueEdit;
import org.openmarkov.gui.commonComponents.JComboBoxFunctionRender;
import org.openmarkov.gui.component.WrapFlowLayout;
import org.openmarkov.gui.dialog.common.CommentHTMLScrollPane;
import org.openmarkov.gui.dialog.common.DistributionTexts;
import org.openmarkov.gui.dialog.common.ICIPotentialsTablePanel;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.common.PolicyTypePanel;
import org.openmarkov.gui.dialog.common.PotentialPanel;
import org.openmarkov.gui.dialog.common.PotentialPanelManager;
import org.openmarkov.gui.dialog.common.ProbabilityTablePanel;
import org.openmarkov.gui.dialog.common.TablePotentialPanel;
import org.openmarkov.gui.dialog.common.UnivariateDistrPotentialPanel;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;
import org.openmarkov.java.classUtils.ClassUtils;
import org.openmarkov.java.reflectionUtils.ReflectionEquality;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Panel to edit the potential of a node: a selector of the type of relation, the
 * selectors of distribution and parametrization for a univariate distribution, a
 * button to reorder the variables, the editing panel registered for the class of
 * the potential, and a comment. While it is open, the changes are made on the
 * node; {@link #commitChanges()} turns them into a single edit and
 * {@link #uncommitChanges()} puts the original potential back.
 *
 * @author mpalacios
 * @author jmendoza
 * @author ibermejo
 * @version 1.3
 */
public class PotentialEditPanel extends JPanel {
    
    private static final long serialVersionUID = -7344555059488539825L;
    /**
     * The JComboBox object that shows all the potentials types
     */
    private JComboBox<Class<? extends Potential>> potentialTypeComboBox;
    /**
     * The node edited
     */
    private final Node node;
    /**
     * The panel that contains all the common option to potentials
     */
    private JPanel potentialTypePanel;
    
    private PolicyTypePanel pnlPolicyType;
    /**
     * Label for relation type
     */
    private JLabel lblPotentialType;
    /**
     * Panel of the graphic editor
     */
    private PotentialPanel potentialPanel;
    
    
    /**
     * If true, values inside the dialog will not be editable
     */
    private final boolean readOnly;
    
    private JButton reorderVariablesButton;
    
    //For Univariate
    /**
     * The JComboBox object that shows the univariate distributions
     */
    
    private JComboBox<String> univariateDistrComboBox;
    /**
     * Label for distribution type
     */
    private JLabel lblUnivariateDistrComboBox;
    
    private JComboBox<String> univariateDistrParametrizationComboBox;
    
    private JLabel lblParametrizationComboBox;
    
    private String previouslySelectedDistributionName = "Exact";
    
    
    private CommentHTMLScrollPane commentPane;
    
    private final @Nullable Potential originalPotential;
    
    /** The relations of the node other than the one shown, which a network read from a file may bring. */
    private final List<Potential> relationsNotShown;
    
    private ArrayList<Runnable> onPotentialTypeChanges;
    
    
    /**
     * Creates the panel for the first potential of the node. Unless {@code readOnly}, it keeps a copy of that
     * potential and opens a sub-history of edits in the network, which {@link #commitChanges()} or
     * {@link #uncommitChanges()} closes.
     *
     * @param readOnly                          if true, values inside the panel will not be editable
     * @param potentialInitializesOnEditHistory whether {@link #initializePotential()} runs inside the new sub-history
     *                                          ({@code true}) or before it is opened
     */
    public PotentialEditPanel(Node node, boolean readOnly, boolean potentialInitializesOnEditHistory) throws ThereIsNoPotentialInNodeException {
        this.readOnly = readOnly;
        this.node = node;
        this.onPotentialTypeChanges = new ArrayList<>();
        Potential lastPotential = this.node.getPotential();
        List<Potential> relations = this.node.getPotentials();
        this.relationsNotShown = relations.size() > 1 ? relations.subList(1, relations.size()) : List.of();
        if (!readOnly && lastPotential != null) {
            this.originalPotential = this.node.getPotential().deepCopy(this.node.getProbNet());
        } else {
            this.originalPotential = null;
        }
        if (!potentialInitializesOnEditHistory) {
            this.initializePotential();
        }
        if (!this.readOnly) {
            this.node.getProbNet().getPNESupport().setWithUndo(true);
            this.node.getProbNet().getPNESupport().openNewSubEditHistory();
        }
        try {
            if (potentialInitializesOnEditHistory) {
                this.initializePotential();
            }
            List<Potential> potentials = this.node.getPotentials();
            if (!potentials.isEmpty() && potentials.getFirst() != null && potentials.getFirst().getComment() != null && !potentials.getFirst().getComment()
                                                                                                  .isEmpty()) {
                this.getCommentPane().setCommentHTMLTextPaneText(potentials.getFirst().getComment());
            }
            this.configureComponentsPanel();
            this.updatePotentialPanel();
        } catch (ThereIsNoPotentialInNodeException | RuntimeException e) {
            // A panel that is not built is never closed: without this, undo would stay in its empty sub-history
            if (!this.readOnly) {
                this.node.getProbNet().getPNESupport().cancelLastSubEditHistory();
            }
            throw e;
        }
    }
    
    /**
     * Prepares the potential of the node while the panel is created, before its components are built; it does nothing
     * here.
     */
    protected void initializePotential() {
    }
    
    /**
     * Lays out the selectors and the reorder button at the top, the editing panel in the centre and the comment at
     * the bottom.
     */
    private void configureComponentsPanel() throws ThereIsNoPotentialInNodeException {
        this.setLayout(new BorderLayout(5, 5));
        // getComponentsPanel().setSize(294, 29);
        this.setMaximumSize(new Dimension(180, 40));
        this.add(this.getPotentialTypePanel(), BorderLayout.PAGE_START);
        this.add(this.getPotentialPanel(), BorderLayout.CENTER);
        
        // For univariate
        if (this.showUnivariateDistrComboBox()) {
            this.getUnivariateDistrJCombobox().setVisible(true);
            this.getUnivariateDistrJCombobox().setEnabled(true);
            this.getUnivariateDistrParametrizationJCombobox().setVisible(true);
            this.getUnivariateDistrParametrizationJCombobox().setEnabled(true);
        } else {
            this.getUnivariateDistrJCombobox().setVisible(false);
            this.getUnivariateDistrJCombobox().setEnabled(false);
            this.getUnivariateDistrParametrizationJCombobox().setVisible(false);
            this.getUnivariateDistrParametrizationJCombobox().setEnabled(false);
            
        }
        
        if (this.enableReorderVariableButton()) {
            this.getReorderVariablesButton().setVisible(true);
            this.getReorderVariablesButton().setEnabled(true);
        } else {
            this.getReorderVariablesButton().setVisible(false);
            this.getReorderVariablesButton().setEnabled(false);
        }
        this.add(this.getCommentPane(), BorderLayout.PAGE_END);
        
    }
    
    /**
     * @return label for the type of relations or policy
     */
    private JLabel getPotentialTypeJLabel() {
        if (this.lblPotentialType == null) {
            this.lblPotentialType = new JLabel();
            this.lblPotentialType.setName("jLabelRelationType");
            this.lblPotentialType.setText("a Label");
            this.lblPotentialType.setText(StringDatabase.getUniqueInstance()
                                                        .getString("NodeProbsValuesTablePanel.jLabelRelationType.Text"));
        }
        return this.lblPotentialType;
    }
    
    /**
     * Returns the selector of the type of relation, creating it on the first call. If the node has no potential, a
     * default one is set in the node first.
     *
     * @return ComboBox with the types of families of relation to be used
     */
    private JComboBox<Class<? extends Potential>> getPotentialTypeJCombobox() throws ThereIsNoPotentialInNodeException {
        if (this.potentialTypeComboBox == null) {
            if (node.getPotential() == null){
                setPotentialInNode(PotentialUtils.generateDefaultPotential(node));
            }
            Class<? extends Potential> potentialClass = relationTypeOf(this.node.getPotential().getClass());
            List<Class<? extends Potential>> filteredPotentialNames = new ArrayList<>(PotentialUtils.getFilteredPotentialClasses(this.node));
            // A type without an editing panel is not offered; a node that already has one still shows it
            filteredPotentialNames.removeIf(availablePotentialClass -> !ClassUtils.isConcrete(availablePotentialClass)
                    || PotentialPanelManager.getInstance().getPotentialPanelClassOf(availablePotentialClass) == null);
            if (!filteredPotentialNames.contains(potentialClass)) {
                filteredPotentialNames.add(potentialClass);
            }
            filteredPotentialNames.sort(Comparator.comparing(relationType -> relationTypeName(relationType, this.node)));
            this.potentialTypeComboBox = new JComboBox<Class<? extends Potential>>(filteredPotentialNames.toArray(new Class[0]));
            this.potentialTypeComboBox.setRenderer(new JComboBoxFunctionRender<Class<? extends Potential>>(
                    relationType -> relationTypeName(relationType, this.node)));
            this.potentialTypeComboBox.setSelectedItem(potentialClass);
            this.potentialTypeComboBox.setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
            this.potentialTypeComboBox.setName("jComboBoxRelationType");
            this.potentialTypeComboBox.addActionListener(evt -> {
                try {
                    this.potentialTypeChanged();
                } catch (ThereIsNoPotentialInNodeException e) {
                    throw new UnrecoverableException(e);
                }
            });
            this.potentialTypeComboBox.setEnabled(!this.readOnly);
        }
        return this.potentialTypeComboBox;
    }
    
    /**
     * The name the selector of the type of relation shows for {@code relationType} in {@code node}: its text in the
     * block {@code relationType} of the selectables, the one for utility nodes if {@code node} is one and there is one.
     */
    public static String relationTypeName(Class<? extends Potential> relationType, Node node) {
        String block = "relationType." + relationTypeOf(relationType).getSimpleName() + ".";
        StringDatabase strings = StringDatabase.getUniqueInstance();
        String name = node.getNodeType() == NodeType.UTILITY ? strings.getNullableString(block + "UtilityNode") : null;
        return name != null ? name : strings.getString(block + "Text");
    }
    
    /**
     * The type of relation that {@code potentialClass} is for the user: itself or, when it has no name of its own, as a
     * table with uncertainty, the nearest superclass that has one.
     */
    private static Class<? extends Potential> relationTypeOf(Class<? extends Potential> potentialClass) {
        Class<? extends Potential> named = potentialClass;
        while (PotentialUtils.getNames(named).isEmpty() && named != Potential.class) {
            named = named.getSuperclass().asSubclass(Potential.class);
        }
        return named;
    }
    
    /**
     * Enables or disables the potential type combo box
     *
     * @param enable To indicate if the Potential Type combobox should be enabled
     */
    public void setEnabledPotentialTypeCombobox(boolean enable) throws ThereIsNoPotentialInNodeException {
        this.getPotentialTypeJCombobox().setEnabled(enable);
    }
    
    /** Hides the selector of the type of relation, for a node whose relation can only be of the type it has. */
    void hidePotentialType() throws ThereIsNoPotentialInNodeException {
        this.getPotentialTypeJLabel().setVisible(false);
        this.getPotentialTypeJCombobox().setVisible(false);
    }
    
    /**
     * Gets the panel that matches the type of potential to be edited
     *
     * @return the potential panel matching the potential edited.
     */
    private PotentialPanel getPotentialPanel() {
        if (this.potentialPanel == null) {
            this.potentialPanel = PotentialPanelManager.getInstance().createPotentialPanel(this.node, this);
            this.potentialPanel.setReadOnly(this.readOnly);
        }
        return this.potentialPanel;
    }
    
    /**
     * @return the panel at the top, with the selectors of the type of relation, distribution and parametrization,
     * and the button to reorder the variables
     */
    private JPanel getPotentialTypePanel() throws ThereIsNoPotentialInNodeException {
        if (this.potentialTypePanel == null) {
            this.potentialTypePanel = new JPanel();
            this.potentialTypePanel.setLayout(new WrapFlowLayout());
            this.potentialTypePanel.setName("potentialTypePanel");
            this.potentialTypePanel.add(this.getPotentialTypeJLabel());
            this.potentialTypePanel.add(this.getPotentialTypeJCombobox());
            //For Univariate
            this.potentialTypePanel.add(this.getUnivariateDistrTypeJLabel());
            this.potentialTypePanel.add(this.getUnivariateDistrJCombobox());
            this.potentialTypePanel.add(this.getParametrizationComboBoxJLabel());
            this.potentialTypePanel.add(this.getUnivariateDistrParametrizationJCombobox());
            this.potentialTypePanel.add(this.getReorderVariablesButton());
            // potentialTypePanel.add( getPoliticyTypePanel() );
            // /getPoliticyTypePanel().setVisible(false);
            // getPotentialPanel().setEnabled(false);
        }
        return this.potentialTypePanel;
    }
    
    //For Univariate
    
    /**
     * @return label for the selector of the distribution
     */
    private JLabel getUnivariateDistrTypeJLabel() {
        if (this.lblUnivariateDistrComboBox == null) {
            this.lblUnivariateDistrComboBox = new JLabel();
            this.lblUnivariateDistrComboBox.setName("jLabelDistrType");
            this.lblUnivariateDistrComboBox.setText("Distribution");
            //TODO
            //lblDistrType.setText (stringDatabase.getValuesInAString ("NodeProbsValuesTablePanel.jLabelRelationType.Text"));
        }
        return this.lblUnivariateDistrComboBox;
    }
    
    /**
     * Returns whether the editing panel is for a univariate distribution; if it is, fills the selector of
     * distributions and selects that of the potential.
     */
    private boolean showUnivariateDistrComboBox() {
        if (!(this.getPotentialPanel() instanceof UnivariateDistrPotentialPanel)) {
            return false;
        }
        ProbDensFunctionManager probDensFunctionManager = ProbDensFunctionManager.getUniqueInstance();
        String univariateName = ((UnivariateDistrPotential) (this.node.getPotentials().getFirst()))
                .getProbDensFunctionUnivariateName();
        List<String> distributionUnivariateNames = probDensFunctionManager.getDistributions();
        // Only the distributions for a number are offered, and the one the node already has
        List<String> functionsForANumber = probDensFunctionManager.getValidProbDensFunctionsAsString(false);
        distributionUnivariateNames.removeIf(distribution -> !distribution.equals(univariateName)
                && probDensFunctionManager.getParametrizations(distribution).stream().noneMatch(
                        parametrization -> functionsForANumber.contains(parametrization[1])));
        distributionUnivariateNames.sort(Comparator.comparing(DistributionTexts::ofDistribution));
        this.univariateDistrComboBox
                .setModel(new DefaultComboBoxModel<String>(distributionUnivariateNames.toArray(new String[0])));
        this.univariateDistrComboBox.setSelectedItem(univariateName);
        return true;
    }
    
    private JComboBox<String> getUnivariateDistrJCombobox() {
        
        if (this.univariateDistrComboBox == null) {
            
            this.univariateDistrComboBox = new JComboBox<>();
            this.univariateDistrComboBox.setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
            this.univariateDistrComboBox.setName("jComboBoxDistr");
            this.univariateDistrComboBox.setRenderer(new JComboBoxFunctionRender<String>(DistributionTexts::ofDistribution));
            this.univariateDistrComboBox.addActionListener(evt -> {
                String univariateName = (String) PotentialEditPanel.this.univariateDistrComboBox.getSelectedItem();
                PotentialEditPanel.this.showUnivariateDistrParametrizationComboBox(univariateName);
            });
            this.univariateDistrComboBox.setEnabled(!this.readOnly);
        }
        return this.univariateDistrComboBox;
        
    }
    
    /**
     * Returns the selector of the parametrization, creating it on the first call. Choosing a parametrization that
     * gives another distribution sets that distribution in the potential of the node, through an edit.
     */
    private JComboBox<String> getUnivariateDistrParametrizationJCombobox() {
        
        if (this.univariateDistrParametrizationComboBox == null) {
            
            this.univariateDistrParametrizationComboBox = new JComboBox<>();
            this.univariateDistrParametrizationComboBox
                    .setBorder(new LineBorder(UIManager.getColor("List.dropLineColor"), 1, false));
            this.univariateDistrParametrizationComboBox.setName("jComboBoxParametrization");
            this.univariateDistrParametrizationComboBox.addActionListener(evt -> {
                try {
                    this.distributionChanged();
                } catch (DoEditException e) {
                    throw new UnrecoverableException(e);
                }
            });
            this.univariateDistrParametrizationComboBox.setEnabled(!this.readOnly);
        }
        return this.univariateDistrParametrizationComboBox;
        
    }
    
    private void distributionChanged() throws DoEditException {
        String distributionUnivariateName = (String) this.univariateDistrComboBox.getSelectedItem();
        String distributionParameters = (String) this.univariateDistrParametrizationComboBox.getSelectedItem();
        //When we are changing the distribution the first value should be selected
        
        String distributionName = ProbDensFunctionManager.getUniqueInstance()
                                                         .getDistributionName(distributionUnivariateName, distributionParameters);
        if (!this.previouslySelectedDistributionName.equals(distributionName)) {
            new AugmentedPotentialValueEdit(this.node, distributionName).executeEdit();
            this.updatePotentialPanel();
            this.previouslySelectedDistributionName = distributionName;
            
        }
    }
    
    private JLabel getParametrizationComboBoxJLabel() {
        if (this.lblParametrizationComboBox == null) {
            this.lblParametrizationComboBox = new JLabel();
            this.lblParametrizationComboBox.setName("jLabelDistrType");
            this.lblParametrizationComboBox.setText("Parametrization");
            //TODO
            //lblParametrizationComboBox.setText (stringDatabase.getValuesInAString ("NodeProbsValuesTablePanel.jLabelRelationType.Text"));
        }
        return this.lblParametrizationComboBox;
    }
    
    /**
     * Fills the selector of the parametrization with those of {@code univariateName} and selects that of the
     * potential, or the first one when the potential has another distribution.
     *
     * @return always {@code true}
     */
    @ToCheck(reasonKind = ToCheck.ReasonKind.PROBABLE_BUG, reasonDescription = "This always returns true")
    private boolean showUnivariateDistrParametrizationComboBox(String univariateName) {
        // We retrieve the necessary data from the node
        //UNCLEAR this if is Necessary??
        ProbDensFunctionManager probDensFunctionManager = ProbDensFunctionManager.getUniqueInstance();
        List<String[]> parametrizationDataList = probDensFunctionManager.getParametrizations(univariateName);
        List<String> parametrizationNames = parametrizationDataList
                .stream().map(parametrizationData -> parametrizationData[0])
                .sorted(Comparator.comparing(parametrization -> DistributionTexts.ofParametrization(univariateName,
                                                                                                    parametrization)))
                .toList();
        this.univariateDistrParametrizationComboBox
                .setModel(new DefaultComboBoxModel<>(parametrizationNames.toArray(new String[0])));
        this.univariateDistrParametrizationComboBox.setRenderer(new JComboBoxFunctionRender<String>(
                parametrization -> DistributionTexts.ofParametrization(univariateName, parametrization)));
        String parametrizationName;
        if (!univariateName
                .equals(((UnivariateDistrPotential) this.node.getPotentials()
                                                             .getFirst()).getProbDensFunctionUnivariateName())) {
            parametrizationName = parametrizationNames.getFirst();
        } else {
            parametrizationName = ((UnivariateDistrPotential) this.node.getPotentials().getFirst())
                    .getProbDensFunctionParametrizationName();
        }
        
        this.univariateDistrParametrizationComboBox.setSelectedItem(parametrizationName);
        return true;
    }
    
    
    /**
     * @return the button that opens the dialog to reorder the variables of the potential
     */
    private JButton getReorderVariablesButton() {
        if (this.reorderVariablesButton == null) {
            this.reorderVariablesButton = new JButton(StringDatabase.getUniqueInstance()
                                                                    .getString("PotentialEditDialog.ReorderVariables.Text"));
            this.reorderVariablesButton.setName("reorderVariablesButton");
            // reorderVariablesButton.setVisible(false);
            this.reorderVariablesButton.addActionListener(e -> {
                try {
                    this.actionPerformedReorderVariables();
                } catch (DoEditException ex) {
                    throw new UnrecoverableException(ex);
                }
            });
        }
        return this.reorderVariablesButton;
    }
    
    /**
     * This method initializes getCommentPane
     *
     * @return a new comment HTML scroll pane.
     */
    private CommentHTMLScrollPane getCommentPane() {
        
        if (this.commentPane == null) {
            this.commentPane = new CommentHTMLScrollPane();
            this.commentPane.setName("commentPane");
            this.commentPane.setPreferredSize(new Dimension(10, 30));
        }
        return this.commentPane;
    }
    
    /**
     * @return always {@code null}: the panel of policy types is not created
     */
    private PolicyTypePanel getPoliticyTypePanel() {
        //TODO
        /*
        if (this.pnlPolicyType == null) {
            this.pnlPolicyType = new PolicyTypePanel(this, this.node);
        }
         */
        return this.pnlPolicyType;
    }
    
    private void potentialTypeChanged() throws ThereIsNoPotentialInNodeException {
        Class<? extends Potential> potentialType = (Class<? extends Potential>) this.potentialTypeComboBox.getSelectedItem();
        Potential newPotential = null;
        var currentPotential = this.node.getPotential();
        if (currentPotential != null && potentialType == relationTypeOf(currentPotential.getClass())) {
            return;
        }
        if (potentialType == TablePotential.class && (currentPotential instanceof TablePotential || currentPotential instanceof UniformPotential)) {
            var variables = this.node.getParents()
                                     .stream()
                                     .map(Node::getVariable)
                                     .collect(Collectors.toCollection(ArrayList::new));
            variables.addFirst(this.node.getVariable());
            newPotential = this.instanciatePotential(potentialType, variables);
        }
        if (newPotential == null && potentialType == TablePotential.class
                && !(currentPotential instanceof CycleLengthShift)) {
            try {
                newPotential = this.node.getPotential()
                                        .tableProject(new EvidenceCase(), new InferenceOptions());
            } catch (NonProjectablePotentialException e) {
            }
        }
        if (newPotential == null && potentialType == TablePotential.class) {
            try {
                newPotential = this.instanciatePotential(potentialType, currentPotential.getVariables())
                                   .tableProject(null, null);
            } catch (NonProjectablePotentialException e) {
            }
        }
        if (newPotential == null) {
            newPotential = this.instanciatePotential(potentialType, currentPotential.getVariables());
        }
        this.setPotentialInNode(newPotential);
        reloadPotentialPanel();
        for (var action : this.onPotentialTypeChanges) {
            action.run();
        }
    }
    
    public void reloadPotentialPanel() {
        this.updatePotentialPanel();
        this.add(this.getPotentialPanel(), BorderLayout.CENTER);
        this.updateUI();
        this.repaint();
        this.repaint();
    }
    
    /**
     * Registers an action to run each time the user chooses another type of relation.
     */
    void onPotentialTypeChanges(Runnable action) {
        this.onPotentialTypeChanges.add(action);
    }
    
    
    /**
     * Saves what the editing panel holds and closes the sub-history opened by the constructor, replacing its edits by
     * a single edit from the original potential to the current one. That edit is executed only if the potential
     * changed or the node had other relations, which it removes.
     *
     * @return {@code false} if the panel is read-only, in which case nothing is done; {@code true} otherwise
     */
    public boolean commitChanges() throws BinomialPotentialWrongValueException.ThetaValueIsWrong, BinomialPotentialWrongValueException.NValuesIsWrong, DoEditException, ThereIsNoPotentialInNodeException {
        if (this.readOnly) {
            return false;
        }
        this.stopCellEditing();
        this.getPotentialPanel().saveChanges();
        if (this.commentPane.isChanged()) {
            // check if the comment is empty
            String comment = this.commentPane.isEmpty() ? "" : this.commentPane.getCommentText();
            this.node.getPotentials().getFirst().setComment(comment);
        }
        boolean potentialHasChanged = potentialHasChanged();
        PNEdit setPotentialEdit = this.generateSetPotentialEdit(this.originalPotential, this.node.getPotential());
        if (potentialHasChanged || !this.relationsNotShown.isEmpty()) {
            this.node.getProbNet().getPNESupport().closeSubEditHistoryWith(setPotentialEdit);
        } else {
            this.node.getProbNet().getPNESupport().cancelLastSubEditHistory();
        }
        return true;
    }
    
    /** Puts in the potential of the node what the user is writing in a cell of its table, if it has one. */
    void stopCellEditing() {
        switch (this.getPotentialPanel()) {
            case ICIPotentialsTablePanel iciPotentialsTablePanel ->
                    iciPotentialsTablePanel.getICIValuesTable().stopCellEditing();
            case TablePotentialPanel tablePotentialPanel -> tablePotentialPanel.getValuesTable().stopCellEditing();
            default -> {
            }
        }
    }
    
    /**
     * Returns whether the potential of the node differs, by content, from the copy kept by the constructor; a
     * read-only panel keeps none, so the comparison is with {@code null}.
     */
    boolean potentialHasChanged() throws ThereIsNoPotentialInNodeException {
        Potential newPotential = this.node.getPotential();
        boolean potentialsAreDifferent = !ReflectionEquality.areEquals(this.originalPotential, newPotential);
        OpenMarkovLogger.LOGGER.trace("Potentials are different " + potentialsAreDifferent);
        return potentialsAreDifferent;
    }
    
    /**
     * Closes the editing panel and cancels the sub-history opened by the constructor, which leaves the node with
     * the relations it had. Does nothing if the panel is read-only.
     */
    public void uncommitChanges() {
        if (this.readOnly) {
            return;
        }
        this.getPotentialPanel().close();
        this.node.getProbNet().getPNESupport().cancelLastSubEditHistory();
    }
    
    /**
     * Update potential panel
     */
    private void updatePotentialPanel() {
        this.remove(this.getPotentialPanel());
        this.potentialPanel.close();
        this.potentialPanel = null;
        // For Univariate
        if (this.showUnivariateDistrComboBox()) {
            this.getUnivariateDistrTypeJLabel().setVisible(true);
            this.getUnivariateDistrJCombobox().setVisible(true);
            this.getUnivariateDistrJCombobox().setEnabled(true);
            this.getParametrizationComboBoxJLabel().setVisible(true);
            this.getUnivariateDistrParametrizationJCombobox().setVisible(true);
            this.getUnivariateDistrParametrizationJCombobox().setEnabled(true);
        } else {
            this.getUnivariateDistrTypeJLabel().setVisible(false);
            this.getUnivariateDistrJCombobox().setVisible(false);
            this.getUnivariateDistrJCombobox().setEnabled(false);
            
            this.getParametrizationComboBoxJLabel().setVisible(false);
            this.getUnivariateDistrParametrizationJCombobox().setVisible(false);
            this.getUnivariateDistrParametrizationJCombobox().setEnabled(false);
        }
        if (this.enableReorderVariableButton()) {
            this.getReorderVariablesButton().setVisible(true);
            this.getReorderVariablesButton().setEnabled(true);
        } else {
            this.getReorderVariablesButton().setVisible(false);
            this.getReorderVariablesButton().setEnabled(false);
        }
        this.add(this.getPotentialPanel(), BorderLayout.CENTER);
        this.updateUI();
        this.repaint();
    }
    
    /**
     * Adapts the selector of the type of relation to the policy type of the decision: it is disabled for an optimal
     * or deterministic policy; for a probabilistic one, the class of a table or uniform potential is selected.
     */
    void setEnabledDecisionOptions() throws ThereIsNoPotentialInNodeException {
        switch (this.node.getPolicyType()) {
            case OPTIMAL, DETERMINISTIC -> this.getPotentialTypeJCombobox().setEnabled(false);
            case PROBABILISTIC -> {
                Potential potential = this.node.getPotentials().getFirst();
                // TODO definir el comportamiento para los demás tipos de potenciales
                if (potential instanceof UniformPotential || potential instanceof TablePotential) {
                    this.getPotentialTypeJCombobox().setSelectedItem(relationTypeOf(potential.getClass()));
                }
            }
        }
        //this.getPoliticyTypePanel().setEnabledDecisionOptions(true);
    }
    
    private void actionPerformedReorderVariables() throws DoEditException {
        ReorderVariablesDialog reorderVariablesDialog = new ReorderVariablesDialog(SwingUtilities.getWindowAncestor(this), this.node);
        if (reorderVariablesDialog.requestValues() != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        PotentialPanel potentialPanelForAction = this.getPotentialPanel();
        if (!(potentialPanelForAction instanceof ICIPotentialsTablePanel || potentialPanelForAction instanceof TablePotentialPanel)) {
            return;
        }
        List<Variable> newVariables = reorderVariablesDialog.getReorderVariablesPanel().getVariables();
        PNEdit edit = switch (potentialPanelForAction) {
            case TablePotentialPanel tp -> new SetPotentialVariablesEdit(this.node, newVariables);
            case ICIPotentialsTablePanel icip -> new SetPotentialVariablesEdit(this.node, newVariables);
            case null, default -> throw new IllegalStateException("Unexpected value: " + potentialPanelForAction);
        };
        edit.executeEdit();
        this.updatePotentialPanel();
    }
    
    /**
     * This method computes if reorderVariableButton should be enabled
     *
     * @return true if the ReorderVariableButton should be enabled
     */
    private boolean enableReorderVariableButton() {
        // We retrieve the necessary data from the node
        if (node.getProbNet().getNetworkType() instanceof DESNetworkType){
            return false;
        }
        
        Potential potential = this.node.getPotential();

        int numPotentialVariables = (potential == null) ? 0 : potential.getNumVariables();
        
        return (numPotentialVariables > 2) && this.getPotentialPanel() instanceof ProbabilityTablePanel;
    }
    
    protected Node getNode() {
        return this.node;
    }
    
    private Potential instanciatePotential(Class<? extends Potential> potentialType, List<Variable> variables) {
        Potential currentPotential = this.node.getPotential();
        assert potentialType != null;
        if (potentialType == CycleLengthShift.class) {
            return PotentialUtils.instanciateSafely(potentialType, variables, currentPotential.getPotentialRole(),
                                                    this.node.getProbNet().getCycleLength());
        }
        return PotentialUtils.instanciateSafely(potentialType, variables, currentPotential.getPotentialRole());
    }
    
    
    //These methods are overrideable to allow ImposePolicyPanel
    
    /**
     * Specifies how the potential is set on the {@link Node}.
     */
    protected void setPotentialInNode(@NotNull Potential newPotential) {
        LinkRestrictionPotentialOperations.setPotentialWithRestrictions(this.node, newPotential);
    }
    
    /**
     * Specifies how to create the Edit that serves to go back to the previous potential, and forward to the current
     * one. In potential edition this is a {@link SetPotentialEdit} that has both the previous and the current
     * potentials, and in imposing policy this is done with {@link org.openmarkov.gui.action.ImposePolicyEdit}.
     */
    protected @NotNull PNEdit generateSetPotentialEdit(@Nullable Potential originalPotential, @NotNull Potential newPotential) {
        return new SetPotentialEdit(this.node, originalPotential, newPotential);
    }
    
}
