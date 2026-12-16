package org.openmarkov.io.probmodel.exception;

import org.jdom2.Element;
import org.jdom2.located.LocatedElement;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.treeadd.TreeProblem;
import org.openmarkov.io.probmodel.strings.XMLWords;

import java.util.List;

/**
 * A ProbModelXML file that cannot be read. Each nested class is one cause; its public fields fill in its message.
 */
@SuppressWarnings("serial")
public abstract sealed class PGMXParserException extends ProbNetParserException {
    
    /** The element of the file where the reading failed, or null if it is not known. */
    public final Element element;
    
    public PGMXParserException(Element element) {
        this.element = element;
    }
    
    /** @return the line of the file where {@code element} starts, or 0 if it is not known */
    protected static int lineOf(Element element) {
        return element instanceof LocatedElement located ? located.getLine() : 0;
    }
    
    @Override @Nullable public String getExceptionMessage() {
        String exceptionMessage = super.getExceptionMessage();
        if (element instanceof LocatedElement locatedElement) {
        }
        return super.getExceptionMessage();
    }
    
    
    /** A network without its type. */
    public static final class NoNetworkTypeFound extends PGMXParserException {
        public NoNetworkTypeFound(Element element) {
            super(element);
        }
    }
    
    /** A network whose type is not one that the program knows. */
    public static final class UnknownNetworkType extends PGMXParserException {
        public UnknownNetworkType(String unknownType, Element element) {
            super(element);
            this.unknownType = unknownType;
        }
        
        public final String unknownType;
    }
    
    /** A constraint of the network whose class does not exist or cannot be created. */
    public static final class ConstraintNotFound extends PGMXParserException {
        public ConstraintNotFound(String constraintName, Element element) {
            super(element);
            this.constraintName = constraintName;
        }
        
        public final String constraintName;
    }
    
    /** A chance or decision variable, of finite states or discretized, without its list of states. */
    public static final class VariableHasNoStates extends PGMXParserException {
        public VariableHasNoStates(String variableName, Element element) {
            super(element);
            this.variableName = variableName;
        }
        
        public final String variableName;
    }
    
    /** A file whose root element is not {@code ProbModelXML}. */
    public static final class NotAProbModelXMLFile extends PGMXParserException {
        public NotAProbModelXMLFile(String fileName, Element root) {
            super(root);
            this.fileName = fileName;
            this.rootName = root.getName();
        }
        
        public final String fileName;
        public final String rootName;
    }

    /** A file whose root element does not say which version of ProbModelXML the file follows. */
    public static final class FileWithoutFormatVersion extends PGMXParserException {
        public FileWithoutFormatVersion(String fileName, Element root) {
            super(root);
            this.fileName = fileName;
        }

        public final String fileName;
    }

    /** A file whose elements are in an XML namespace; the elements of ProbModelXML have none. */
    public static final class FileWithNamespace extends PGMXParserException {
        public FileWithNamespace(String fileName, Element root) {
            super(root);
            this.fileName = fileName;
            this.namespace = root.getNamespaceURI();
        }

        public final String fileName;
        public final String namespace;
    }

    /** A file whose root element has no element with the network. */
    public static final class FileWithoutNetwork extends PGMXParserException {
        public FileWithoutNetwork(String fileName, String networkTag, Element root) {
            super(root);
            this.fileName = fileName;
            this.networkTag = networkTag;
        }

        public final String fileName;
        public final String networkTag;
    }
    
    /** A relation whose distribution, with its parametrization, the program does not know. */
    public static final class UnknownDistribution extends PGMXParserException {
        public UnknownDistribution(String variableName, String distributionName, @Nullable String parametrizationName,
                                   Element element) {
            super(element);
            this.variableName = variableName;
            this.distributionName = distributionName;
            this.parametrization = parametrizationName == null ? "without a parametrization"
                    : "with the parametrization " + parametrizationName;
        }
        
        public final String variableName;
        public final String distributionName;
        /** How the file names the parametrization, as the message says it. */
        public final String parametrization;
    }
    
    /** A canonical model whose name the program does not know. */
    public static final class UnknownCanonicalModel extends PGMXParserException {
        public UnknownCanonicalModel(String variableName, String modelName, String knownModels, Element element) {
            super(element);
            this.variableName = variableName;
            this.modelName = modelName;
            this.knownModels = knownModels;
        }
        
        public final String variableName;
        public final String modelName;
        /** The names the program knows, as the message lists them. */
        public final String knownModels;
    }
    
    /** The table of an event or of a transition with uncertain values, which it cannot have. */
    public static final class UncertaintyInAnEventTable extends PGMXParserException {
        public UncertaintyInAnEventTable(String variableName, Element element) {
            super(element);
            this.variableName = variableName;
        }
        
        public final String variableName;
    }
    
    /**
     * A tree of a relation with events that is split on a variable it cannot be split on: a tree with events is
     * split on one of the event parents, and a tree with excluded events on one of the other parents.
     */
    public static final class TreeSplitOnAWrongVariable extends PGMXParserException {
        public TreeSplitOnAWrongVariable(String variableName, String topVariableName, Element element) {
            super(element);
            this.variableName = variableName;
            this.topVariableName = topVariableName;
        }
        
        public final String variableName;
        public final String topVariableName;
    }
    
    /** A time to the event, in the indicator of an event, that is not a finite number not below 0. */
    public static final class TimeToEventOutOfRange extends PGMXParserException {
        public TimeToEventOutOfRange(String variableName, String value, Element element) {
            super(element);
            this.variableName = variableName;
            this.value = value;
        }
        
        public final String variableName;
        /** The value as the file writes it. */
        public final String value;
    }
    
    /** A probability of occurrence, in the indicator of an event, that is not a number between 0 and 1. */
    public static final class ProbabilityOfOccurrenceOutOfRange extends PGMXParserException {
        public ProbabilityOfOccurrenceOutOfRange(String variableName, String value, Element element) {
            super(element);
            this.variableName = variableName;
            this.value = value;
        }
        
        public final String variableName;
        /** The value as the file writes it. */
        public final String value;
    }
    
    /** A value of a life table, given as probabilities, that is not a number between 0 and 1. */
    public static final class LifeTableProbabilityOutOfRange extends PGMXParserException {
        public LifeTableProbabilityOutOfRange(String variableName, String time, String value, Element element) {
            super(element);
            this.variableName = variableName;
            this.time = time;
            this.value = value;
        }

        public final String variableName;
        /** The time where the stretch of the value starts, as the file writes it. */
        public final String time;
        /** The value as the file writes it. */
        public final String value;
    }

    /** A value of a life table, given as rates, that is not a finite number not below 0. */
    public static final class LifeTableRateOutOfRange extends PGMXParserException {
        public LifeTableRateOutOfRange(String variableName, String time, String value, Element element) {
            super(element);
            this.variableName = variableName;
            this.time = time;
            this.value = value;
        }

        public final String variableName;
        /** The time where the stretch of the value starts, as the file writes it. */
        public final String time;
        /** The value as the file writes it. */
        public final String value;
    }

    /** A discount of a criterion that is not a finite number. */
    public static final class DiscountOutOfRange extends PGMXParserException {
        public DiscountOutOfRange(String criterionName, String value, Element element) {
            super(element);
            this.criterionName = criterionName;
            this.value = value;
        }
        
        public final String criterionName;
        /** The value as the file writes it. */
        public final String value;
    }
    
    /** The discount rate of a criterion whose file has no value. */
    public static final class DiscountMissing extends PGMXParserException {
        public DiscountMissing(String criterionName, Element element) {
            super(element);
            this.criterionName = criterionName;
        }
        
        public final String criterionName;
    }
    
    /** An element of the file without one of the data it must have. */
    public static final class DataMissing extends PGMXParserException {
        public DataMissing(String elementName, String dataName, Element element) {
            super(element);
            this.elementName = elementName;
            this.dataName = dataName;
        }
        
        public final String elementName;
        public final String dataName;
    }
    
    /** A part of the file whose reading failed for a cause that no other exception tells. */
    public static final class PartCannotBeRead extends PGMXParserException {
        /**
         * @param part  the element whose reading failed, or null if it is not known
         * @param whose what {@code part} belongs to, such as the name of its node, or null
         */
        public PartCannotBeRead(@Nullable Element part, @Nullable String whose, RuntimeException cause) {
            super(part);
            this.place = placeOf(part, whose);
            this.reason = reasonOf(cause);
            this.initCause(cause);
        }
        
        /** Where the reading failed, ready to follow "The file cannot be read"; empty if it is not known. */
        public final String place;
        /** The cause of the failure, as the message says it. */
        public final String reason;
        
        private static String placeOf(@Nullable Element part, @Nullable String whose) {
            if (part == null) {
                return "";
            }
            String place = part instanceof LocatedElement located ? ", line " + located.getLine() : "";
            place += ", element " + part.getName();
            return whose == null ? place : place + " of " + whose;
        }
        
        private static String reasonOf(RuntimeException cause) {
            return switch (cause) {
                case NumberFormatException badNumber -> "a number is not written as expected. " + badNumber.getMessage();
                case NullPointerException missing -> "a piece of data is missing";
                case IndexOutOfBoundsException missing -> "an item of a list is missing";
                default -> cause.getClass().getSimpleName()
                           + (cause.getMessage() == null ? "" : ". " + cause.getMessage());
            };
        }
    }
    
    /** An element of the file with a value that is not one of those it can have. */
    public static final class DataNotValid extends PGMXParserException {
        public DataNotValid(String elementName, String dataName, String written, Element element) {
            super(element);
            this.elementName = elementName;
            this.dataName = dataName;
            this.written = written;
        }
        
        public final String elementName;
        public final String dataName;
        public final String written;
    }
    
    /** A relation whose file lacks one of its parameters, such as the mean of a Conditional Gaussian. */
    public static final class RelationParameterMissing extends PGMXParserException {
        public RelationParameterMissing(String variableName, String parameterName, Element element) {
            super(element);
            this.variableName = variableName;
            this.parameterName = parameterName;
        }

        public final String variableName;
        public final String parameterName;
    }

    /** An indicator of an event whose file has no time to the event. */
    public static final class TimeToEventMissing extends PGMXParserException {
        public TimeToEventMissing(String variableName, Element element) {
            super(element);
            this.variableName = variableName;
        }
        
        public final String variableName;
    }
    
    /** An indicator of an event whose file has no probability of occurrence. */
    public static final class ProbabilityOfOccurrenceMissing extends PGMXParserException {
        public ProbabilityOfOccurrenceMissing(String variableName, Element element) {
            super(element);
            this.variableName = variableName;
        }
        
        public final String variableName;
    }
    
    /** A number of the relation of a node that is NaN or an infinite. */
    public static final class NumberNotFinite extends PGMXParserException {
        public NumberNotFinite(String nodeName, String value, Element element) {
            super(element);
            this.nodeName = nodeName;
            this.value = value;
        }
        
        public final String nodeName;
        /** The value as the file writes it. */
        public final String value;
    }
    
    /** The precision of a variable that is not a finite number not below 0, the only ones its values can be rounded to. */
    public static final class PrecisionOutOfRange extends PGMXParserException {
        public PrecisionOutOfRange(String variableName, String value, Element element) {
            super(element);
            this.variableName = variableName;
            this.value = value;
        }
        
        public final String variableName;
        /** The value as the file writes it. */
        public final String value;
    }
    
    /** A variable whose agent is not in the list of agents of the network. */
    public static final class UnknownAgent extends PGMXParserException {
        public UnknownAgent(String variableName, String agentName, Element element) {
            super(element);
            this.variableName = variableName;
            this.agentName = agentName;
        }
        
        public final String variableName;
        public final String agentName;
    }
    
    /** An element that names a decision criterion that the network does not have. */
    public static final class UnknownCriterion extends PGMXParserException {
        public UnknownCriterion(String elementName, String criterionName, Element element) {
            super(element);
            this.elementName = elementName;
            this.criterionName = criterionName;
        }
        
        public final String elementName;
        public final String criterionName;
    }
    
    /**
     * A value of the file that cannot be converted to the type it must have, such as the attribute {@code directed} of
     * a link.
     */
    public static final class DataCouldNotBeConverted extends PGMXParserException {
        public DataCouldNotBeConverted(String reason, Element element) {
            super(element);
            this.reason = reason;
        }
        
        public final String reason;
    }
    
    /** A finding of an evidence case of the file that is incompatible with another finding of the same case. */
    public static final class EvidenceIncompatibleInFile extends PGMXParserException {
        public EvidenceIncompatibleInFile(IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther sourceException, Element element) {
            super(element);
            this.sourceException = sourceException;
        }
        
        public final IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther sourceException;
    }
    
    /** A finding or a revelation condition that names a state that its variable does not have. */
    public static final class InvalidState extends PGMXParserException {
        public InvalidState(String variableName, String stateName, Element element) {
            super(element);
            this.variableName = variableName;
            this.stateName = stateName;
        }
        
        public final String variableName;
        public final String stateName;
    }
    
    /** A branch of a tree that has neither a potential nor a reference to the label of another branch. */
    public static final class TreeADDWithoutPotentialOrReference extends PGMXParserException {
        public TreeADDWithoutPotentialOrReference(String variableName, Element xmlBranch) {
            super(xmlBranch);
            this.variableName = variableName;
            this.line = lineOf(xmlBranch);
        }
        
        public final String variableName;
        public final int line;
    }
    
    /** A branch of a tree that has both a potential and a reference. */
    public static final class TreeADDWithPotentialAndReference extends PGMXParserException {
        public TreeADDWithPotentialAndReference(String variableName, Element xmlBranch) {
            super(xmlBranch);
            this.variableName = variableName;
            this.line = lineOf(xmlBranch);
        }
        
        public final String variableName;
        public final int line;
    }
    
    /** A tree with a {@link TreeProblem} that makes it unusable, such as a reference to a label no branch has. */
    public static final class TreeNotWellFormed extends PGMXParserException {
        public TreeNotWellFormed(String variableName, TreeProblem problem, Element element) {
            super(element);
            this.variableName = variableName;
            this.problem = problem.toString();
        }
        
        public final String variableName;
        /** What is wrong with the tree, as the message says it. */
        public final String problem;
    }
    
    /** A branch of a tree on a numeric variable whose interval does not have exactly two thresholds. */
    public static final class TreeADDWithoutTwoThresholds extends PGMXParserException {
        public TreeADDWithoutTwoThresholds(String variableName, List<Element> thresholds, Element xmlBranch) {
            super(xmlBranch);
            this.variableName = variableName;
            this.thresholds = thresholds;
            this.line = lineOf(xmlBranch);
        }
        
        public final String variableName;
        public final List<Element> thresholds;
        public final int line;
    }
    
    /** A branch of a tree, or a delta potential, that names a state that its variable does not have. */
    public static final class FoundUnknownState extends PGMXParserException {
        public FoundUnknownState(Variable variable, String stateName, Element element) {
            super(element);
            this.variable = variable;
            this.stateName = stateName;
        }
        
        public final Variable variable;
        public final String stateName;
    }
    
    /** A relation whose type the reader cannot read. */
    public static final class PotentialTypeNotSupported extends PGMXParserException {
        public PotentialTypeNotSupported(String potentialType, String nodeName, Element element) {
            super(element);
            this.potentialType = potentialType;
            this.nodeName = nodeName;
        }
        
        public final String potentialType;
        public final String nodeName;
    }

    /** A relation without its type. */
    public static final class PotentialWithoutType extends PGMXParserException {
        public PotentialWithoutType(String nodeName, Element element) {
            super(element);
            this.nodeName = nodeName;
        }

        public final String nodeName;
    }
    
    /** A delta potential with neither a state, nor a state index, nor a numeric value. */
    public static final class DeltaPotentialWithoutState extends PGMXParserException {
        public DeltaPotentialWithoutState(PotentialRole role, Element element) {
            super(element);
            this.role = role;
        }
        
        public final PotentialRole role;
    }
    
    /** A binomial potential that lacks its number of cases or its probability theta. */
    public static final class BinomialPotentialMissingCasesAndProbabilities extends PGMXParserException {
        public BinomialPotentialMissingCasesAndProbabilities(PotentialRole role, Element element) {
            super(element);
            this.role = role;
        }
        
        public final PotentialRole role;
    }
    
    /**
     * A potential that only a temporal variable can have, such as {@code SameAsPrevious}, given to a variable that is
     * not temporal.
     */
    public static final class CannotAssignPotentialToStaticVariable extends PGMXParserException {
        public CannotAssignPotentialToStaticVariable(String potentialType, Element element) {
            super(element);
            this.potentialType = potentialType;
        }

        public final String potentialType;
    }

    /** A potential whose role is not one of {@link PotentialRole}; the node is the first variable of the potential. */
    public static final class UnknownPotentialRole extends PGMXParserException {
        public UnknownPotentialRole(String role, String nodeName, Element element) {
            super(element);
            this.role = role;
            this.nodeName = nodeName;
        }

        public final String role;
        public final String nodeName;
    }

    /** A relation without its role. */
    public static final class PotentialWithoutRole extends PGMXParserException {
        public PotentialWithoutRole(Element element) {
            super(element);
        }
    }

    /** A variable whose role is not the name of a node type, such as «chance» or «decision». */
    public static final class UnknownNodeRole extends PGMXParserException {
        public UnknownNodeRole(String role, String nodeName, Element element) {
            super(element);
            this.role = role;
            this.nodeName = nodeName;
        }

        public final String role;
        public final String nodeName;
    }

    /**
     * A variable whose role is that of a supervalue node, «svSum» or «svProduct»: no network type offers those nodes,
     * and the editor cannot draw them.
     */
    public static final class SupervalueNode extends PGMXParserException {
        public SupervalueNode(String role, String nodeName, Element element) {
            super(element);
            this.role = role;
            this.nodeName = nodeName;
        }

        public final String role;
        public final String nodeName;
    }

    /** A variable without the role that gives the type of its node. */
    public static final class NodeWithoutRole extends PGMXParserException {
        public NodeWithoutRole(String nodeName, Element element) {
            super(element);
            this.nodeName = nodeName;
        }

        public final String nodeName;
    }

    /** A variable whose type is not one of the variable types, as a file writes them. */
    public static final class UnknownVariableType extends PGMXParserException {
        public UnknownVariableType(String type, String nodeName, Element element) {
            super(element);
            this.type = type;
            this.nodeName = nodeName;
            List<String> tags = XMLWords.VARIABLE_TYPES.written();
            this.validTypes = String.join(", ", tags.subList(0, tags.size() - 1)) + " or " + tags.getLast();
        }

        public final String type;
        public final String nodeName;
        /** The types a variable can have, as they are written in the file */
        public final String validTypes;
    }

    /** An element that names a variable that the network does not have. */
    public static final class UnknownVariable extends PGMXParserException {
        public UnknownVariable(String place, String variableName, Element element) {
            super(element);
            this.place = place;
            this.variableName = variableName;
        }

        /** Where the file names the variable, as in "a link" or "the relation of X" */
        public final String place;
        public final String variableName;
    }

    /** An element with more or fewer numbers than it must have. */
    public static final class WrongNumberOfValues extends PGMXParserException {
        public WrongNumberOfValues(String place, String elementName, String expected, int found, Element element) {
            super(element);
            this.place = place;
            this.elementName = elementName;
            this.expected = expected;
            this.found = found;
        }

        /** Where the numbers are, as in "the relation of X" or "the variable X" */
        public final String place;
        public final String elementName;
        /** How many numbers are needed, as in "4" or "4 or 9" */
        public final String expected;
        public final int found;
    }

    /** A variable without its type. */
    public static final class NodeWithoutVariableType extends PGMXParserException {
        public NodeWithoutVariableType(String nodeName, Element element) {
            super(element);
            this.nodeName = nodeName;
        }

        public final String nodeName;
    }
}
