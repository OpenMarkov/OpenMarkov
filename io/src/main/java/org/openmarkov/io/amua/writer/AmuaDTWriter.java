package org.openmarkov.io.amua.writer;

import org.jdom2.*;
import org.jdom2.output.*;
import org.openmarkov.io.amua.model.*;
import org.openmarkov.io.amua.strings.AmuaTags;
import org.openmarkov.io.amua.strings.AmuaValues;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;


/**
 * Responsible for writing a decision tree in Amua XML format.
 * This class takes a decision tree already converted to Amua's model, with its dimensions, and writes it to an XML
 * file.
 *
 * @author Hugo Manuel
 * @version 3.0
 */

public class AmuaDTWriter {
    private final AmuaDTNode<?> amuaRootNode;
    private final AmuaDTDimensions amuaDimInfo;
    private final AmuaModel amuaModel;
    private final File outputFile;

    /**
     * Constructs a new Amua Decision Tree Writer.
     *
     * @param amuaRootNode root node of the decision tree in Amua format.
     * @param amuaDimInfo object with information about the tree's dimensions
     * @param amuaModel type of Amua decision tree (COST_EFFECTIVENESS or UNICRITERIA).
     * @param outputFile file to which the XML representation will be written.
     */
    public AmuaDTWriter(AmuaDTNode<?> amuaRootNode, AmuaDTDimensions amuaDimInfo, AmuaModel amuaModel, File outputFile) {
        this.amuaRootNode = amuaRootNode;
        this.amuaDimInfo = amuaDimInfo;
        this.amuaModel = amuaModel;
        this.outputFile = outputFile;
    }


    /**
     * Generates a complete Amua XML document from the decision tree and writes it to the output file.
     *
     * @throws IOException if an error occurs while writing the file.
     */
    public void writeDT() throws IOException {
        // <Model>...</Model>
        Element model = new Element(AmuaTags.MODEL.toString());

        // <name>...</name>
        model.addContent(writeAmuaName());

        // <Metadata>...</Metadata> (empty, required by Amua)
        model.addContent(new Element(AmuaTags.METADATA.toString()));

        // Add the dimension information
        model.addContent(writeAmuaDimInfo());

        // PARAMETER (cannot be included until they are defined separately in OpenMarkov): pending task

        // INFORMATION ABOUT THE SIMULATION: pending task

        // <tree>...</tree>
        model.addContent(writeAmuaTree());

        // build the complete XML
        Document doc = new Document(model);
        XMLOutputter out = new XMLOutputter(Format.getPrettyFormat());
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            out.output(doc, fos);
        }
    }


    /**
     * This method extracts the base name of the file (without extension)
     * and returns it as an XML element with the tag "name".
     *
     * @return the XML element {@code <name>} representing the name
     */
    private Element writeAmuaName() {
        String fileName = outputFile.getName(); // retrieve the file name
        int dot = fileName.lastIndexOf('.'); // locate the last '.'

        // extract the base name (remove extension if present)
        String treeName = (dot > 0) ? fileName.substring(0, dot) : fileName;

        return new Element(AmuaTags.NAME.toString()).setText(treeName);
    }


    /**
     * Writes the Amua representation of DimInfo
     *
     * @return an XML element {@code <DimInfo>} representing the tree's dimension information
     */
    private Element writeAmuaDimInfo() {
        Element dimInfo = new Element(AmuaTags.DIM_INFO.toString());

        List<AmuaDimensionInfo> dimensions = amuaDimInfo.getDimensions();

        for (AmuaDimensionInfo d : dimensions) {
            addElement(dimInfo, AmuaTags.DIM_NAMES, d.getName());
        }
        for (AmuaDimensionInfo d : dimensions) {
            addElement(dimInfo, AmuaTags.DIM_SYMBOLS, d.getSymbols());
        }
        for (AmuaDimensionInfo d : dimensions) {
            addElement(dimInfo, AmuaTags.DECIMALS, d.getDecimals());
        }

        addElement(dimInfo, AmuaTags.ANALYSIS_TYPE, amuaDimInfo.getAnalysisType());
        addElement(dimInfo, AmuaTags.OBJECTIVE, amuaDimInfo.getObjective());
        addElement(dimInfo, AmuaTags.OBJECTIVE_DIM, amuaDimInfo.getObjectiveDim());
        addElement(dimInfo, AmuaTags.COST_DIM, amuaDimInfo.getCostDim());
        addElement(dimInfo, AmuaTags.EFFECT_DIM, amuaDimInfo.getEffectDim());

        if (amuaModel == AmuaModel.COST_EFFECTIVENESS_DT){ // only required by CEA
            addElement(dimInfo, AmuaTags.BASE_SCENARIO, amuaDimInfo.getBaseScenario());
        }

        addElement(dimInfo, AmuaTags.WTP, amuaDimInfo.getWTP());
        addElement(dimInfo, AmuaTags.EXTENDED_DIM, amuaDimInfo.getExtendedDim());

        return dimInfo;
    }


    /**
     * Writes the Amua representation of a tree to an XML element
     *
     * @return an XML element {@code <tree>} containing all nodes of the decision tree.
     */
    private Element writeAmuaTree() {
        Element treeElem = new Element(AmuaTags.TREE.toString());
        // explore the nodes (first call)
        writeAmuaNode(amuaRootNode, treeElem);
        return treeElem;
    }


    /**
     * Recursively writes the Amua representation of a tree node to an XML element.
     *
     * @param amuaNode the decision tree node to be serialized into XML
     * @param treeElem the XML element that contains all nodes
     */
    private void writeAmuaNode(AmuaDTNode<?> amuaNode, Element treeElem) {
        Element nodeElem = new Element(AmuaTags.NODE.toString());

        addElement(nodeElem, AmuaTags.TYPE, amuaNode.getType());
        addElement(nodeElem, AmuaTags.NAME, amuaNode.getName());

        addElement(nodeElem, AmuaTags.X_POS, amuaNode.getXPos());
        addElement(nodeElem, AmuaTags.Y_POS, amuaNode.getYPos());
        addElement(nodeElem, AmuaTags.WIDTH, amuaNode.getWidth());
        addElement(nodeElem, AmuaTags.HEIGHT, amuaNode.getHeight());
        addElement(nodeElem, AmuaTags.PARENT_X, amuaNode.getParentX());
        addElement(nodeElem, AmuaTags.PARENT_Y, amuaNode.getParentY());

        AmuaDTNode<?> parent = amuaNode.getParentNode();
        if (parent != null) {
            addElement(nodeElem, AmuaTags.PARENT_TYPE, parent.getType());
        }

        List<? extends AmuaDTNode<?>> children = amuaNode.getChildNodes();
        if (children != null && !children.isEmpty()) {
            for (AmuaDTNode<?> child : children) {
                addElement(nodeElem, AmuaTags.CHILD_INDICES, child.getIndex());
            }
        }

        addElement(nodeElem, AmuaTags.LEVEL, amuaNode.getLevel());

        addElement(nodeElem, AmuaTags.HAS_COST, amuaNode.isHasCost());
        addElement(nodeElem, AmuaTags.HAS_VAR_UPDATES, amuaNode.isHasVarUpdates());
        addElement(nodeElem, AmuaTags.VISIBLE, amuaNode.isVisible());
        addElement(nodeElem, AmuaTags.COLLAPSED, amuaNode.isCollapsed());

        // Amua needs a probability in every branch of a chance node, and their sum to be exactly one
        if (parent != null && parent.getType() != 0) {
            addElement(nodeElem, AmuaTags.PROB, isComplement(amuaNode) ? AmuaValues.COMPLEMENT.toString() : number(amuaNode.getProbability()));
        }

        // delegates to write the cost and payoff
        writeNodeCost(amuaNode, nodeElem);
        writeNodePayoff(amuaNode, nodeElem);

        treeElem.addContent(nodeElem);

        if (children != null && !children.isEmpty()) {
            for (AmuaDTNode<?> childNode: children) {
                // recursive call
                writeAmuaNode(childNode, treeElem);
            }
        }
    }


    /**
     * Writes the cost information of a node into the corresponding XML element.
     *
     * @param amuaNode the node whose cost information will be exported
     * @param nodeElem the XML element representing the node
     */
    private void writeNodeCost(AmuaDTNode<?> amuaNode, Element nodeElem) {
        if (amuaNode instanceof AmuaDTUnicriteriaNode unicriteriaNode) {
            addElement(nodeElem, AmuaTags.COST, number(unicriteriaNode.getCost()));
        } else if ( amuaNode instanceof AmuaDTCENode ceNode){
            AmuaCEvalue cost = ceNode.getCost();
            if(cost != null){
                addInDimensionOrder(nodeElem, AmuaTags.COST, cost);
            }
        }
    }


    /**
     * Writes the payoff information of a node into the corresponding XML element.
     *
     * @param amuaNode the node whose payoff information will be exported
     * @param nodeElem the XML element representing the node
     */
    private void writeNodePayoff(AmuaDTNode<?> amuaNode, Element nodeElem){
        if (amuaNode instanceof AmuaDTUnicriteriaNode unicriteriaNode) {
            addElement(nodeElem, AmuaTags.PAYOFF, number(unicriteriaNode.getPayoff()));
        } else if ( amuaNode instanceof AmuaDTCENode ceNode){
            AmuaCEvalue payoff = ceNode.getPayoff();
            if (payoff != null) {
                addInDimensionOrder(nodeElem, AmuaTags.PAYOFF, payoff);
            }
        }
    }


    /**
     * Adds an element per dimension, in the order in which the dimensions are declared: the network may declare the
     * effectiveness before the cost.
     *
     * @param parent the parent XML element
     * @param name the tag name of the elements
     * @param value the cost and the effectiveness
     */
    private void addInDimensionOrder(Element parent, AmuaTags name, AmuaCEvalue value) {
        String[] values = new String[2];
        values[amuaDimInfo.getCostDim()] = number(value.getCost());
        values[amuaDimInfo.getEffectDim()] = number(value.getEffectiveness());
        for (String dimensionValue : values) {
            addElement(parent, name, dimensionValue);
        }
    }


    /**
     * Whether the node is the most probable branch of its parent (the first one, if several are): Amua completes its
     * probability so that the branches add up to exactly one. The others then add up to less than one, which Amua
     * also requires.
     */
    private static boolean isComplement(AmuaDTNode<?> amuaNode) {
        AmuaDTNode<?> mostProbable = null;
        for (AmuaDTNode<?> sibling : amuaNode.getParentNode().getChildNodes()) {
            if (mostProbable == null || sibling.getProbability() > mostProbable.getProbability()) {
                mostProbable = sibling;
            }
        }
        return mostProbable == amuaNode;
    }


    /**
     * Returns the text of a number with all its precision, with a decimal point and without an exponent, which Amua
     * reads back as the same number; {@code null} for {@code null}, so that no element is written.
     */
    static String number(Double value) {
        if (value == null) {
            return null;
        }
        if (!Double.isFinite(value)) {
            return String.valueOf(value);
        }
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }


    /**
     * Adds a child XML element to a parent element only if the provided value is not null.
     *
     * @param parent the parent XML element to which the new element will be added
     * @param name the tag name of the child element
     * @param value the value to be set as text content
     */
    private void addElement(Element parent, AmuaTags name, Object value) {
        if (value != null) {
            parent.addContent(new Element(name.toString()).setText(String.valueOf(value)));
        }
    }

}
