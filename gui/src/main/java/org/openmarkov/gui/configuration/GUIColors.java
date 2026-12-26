package org.openmarkov.gui.configuration;


import org.openmarkov.gui.component.ValuesTableCellRenderer;

import java.awt.Color;
import java.util.List;

/**
 * The colors of the interface, grouped by the part of the interface that uses them. Each color can take a different
 * value in each theme.
 */
public class GUIColors {
    
    private GUIColors() {
    }
    
    /** Colors used across the interface. */
    public static final class General {
        public static final GUIColor CORRECT = new GUIColor(new Color(0, 255, 0));
        public static final GUIColor WRONG = new GUIColor(new Color(255, 0, 0));
        public static final GUIColor TEXT = new GUIColor(new Color(0, 0, 0));
        
        
        public static final GUIColor ATTENTION_BG = new GUIColor(new Color(212, 56, 56));
        public static final GUIColor ATTENTION_FG = new GUIColor(new Color(255, 255, 255));
        /** Text that asks for attention, such as the name of a tab with unsaved changes. */
        public static final GUIColor ATTENTION_TEXT = new GUIColor(new Color(200, 48, 48))
                .inDark(new Color(255, 143, 143));
        public static final GUIColor TRANSPARENT = new GUIColor(new Color(0, 0, 0, 0));
    }
    
    /** Colors of the network drawn in the editor. */
    public static final class Network {
        
        /** Colors of the links. */
        public static final class Link{
            
            /** Black on the light canvas; lightened on the dark one, so that it stands out against it. */
            public static final GUIColor FOREGOUND = new GUIColor(new Color(0, 0, 0))
                    .inDark(new Color(227, 227, 227));
            
            /** Colors of the line drawn while the user creates a link. */
            public static final class Creation{
                // The line that follows the pointer while a link is being drawn. Each colour keeps its
                // meaning in both themes: grey for nothing under the pointer, red for a target that
                // cannot take the link, blue for one that can.
                public static final GUIColor FOREGROUND_ON_SELECTS_NOTHING = new GUIColor(new Color(148, 148, 148))
                        .inDark(new Color(178, 178, 178));
                public static final GUIColor FOREGROUND_ON_SELECTS_FAILURE = new GUIColor(new Color(255, 0, 0))
                        .inDark(new Color(255, 143, 143));
                public static final GUIColor FOREGROUND_ON_SELECTS_SUCCESS = new GUIColor(new Color(0, 25, 209))
                        .inDark(new Color(178, 188, 255));
            }
            
            /** Colors of the cells of the tables that show the restrictions of a link. */
            public static final class LinkRestriction {
                public static final GUIColor INCOMPATIBILITY_BACKGROUND = new GUIColor(new Color(255, 88, 88));
                public static final GUIColor COMPATIBILITY_BACKGROUND = new GUIColor(new Color(174, 255, 174));
                
                public static final GUIColor INCOMPATIBILITY_FOREGROUND = new GUIColor(new Color(255, 255, 255));
                public static final GUIColor COMPATIBILITY_FOREGROUND = new GUIColor(new Color(0, 0, 0));
            }
        }
        
        public static final GUIColor BACKGROUND = new GUIColor(new Color(255, 255, 255))
                .inDark(new Color(69, 72, 74));
        public static final GUIColor SELECTION_RECTANGLE = new GUIColor(new Color(0, 0, 0))
                .inDark(new Color(227, 227, 227));
        /** Color of a link that has revealing conditions. */
        public static final GUIColor REVELATION_ARC_VARIABLE = new GUIColor(new Color(128, 0, 0))
                .inDark(new Color(217, 141, 141));
        
        /** Outline of a node that is always observed. */
        public static final GUIColor ALWAYS_OBSERVED = new GUIColor(new Color(128, 0, 0))
                .inDark(new Color(217, 141, 141));
        
        /*
         * The nodes are the same colour in both themes, on purpose: a chance node is yellow wherever it
         * is drawn. What changes with the theme is what is drawn on the canvas around them - the links -
         * because the canvas itself changes.
         *
         * Each type has one outline, and it is the hue of its own fill at 30% lightness and 70%
         * saturation. That keeps the outline saying which type the node is while clearing 3:1 against
         * both the canvas and the lighter fills of its type.
         *
         * The text is black on every fill. On a light fill black is the highest contrast there is, and
         * every fill here is light enough that it beats white by a wide margin.
         */
        /** Colors of the chance nodes. */
        public static final class ChanceNode {
            public static final GUIColor BACKGROUND = new GUIColor(new Color(251, 242, 153));
            public static final GUIColor FOREGROUND = new GUIColor(new Color(130, 120, 23));
            public static final GUIColor TEXT = new GUIColor(new Color(0, 0, 0));
            
            public static final GUIColor BACKGROUND_ON_PRE_RESOLUTION_FINDING = new GUIColor(new Color(197, 146, 95));
            public static final GUIColor BACKGROUND_ON_POST_RESOLUTION_FINDING = new GUIColor(new Color(225, 198, 143));
        }
        
        /** Colors of the decision nodes. */
        public static final class DecisionNode {
            public static final GUIColor BACKGROUND = new GUIColor(new Color(205, 222, 249));
            public static final GUIColor FOREGROUND = new GUIColor(new Color(23, 64, 130));
            public static final GUIColor TEXT = new GUIColor(new Color(0, 0, 0));
            
            public static final GUIColor BACKGROUND_ON_POLICY = new GUIColor(new Color(89, 151, 253));
            // The blue of the decision node, at the same two steps the chance node takes.
            public static final GUIColor BACKGROUND_ON_PRE_RESOLUTION_FINDING = new GUIColor(new Color(95, 134, 197));
            public static final GUIColor BACKGROUND_ON_POST_RESOLUTION_FINDING = new GUIColor(new Color(143, 175, 225));
            
        }
        
        /** Colors of the utility nodes. */
        public static final class UtilityNode {
            public static final GUIColor BACKGROUND = new GUIColor(new Color(208, 230, 178));
            /** Background of a utility node that has an event node among its parents. */
            public static final GUIColor BACKGROUND_WITH_EVENT = new GUIColor(new Color(91, 177, 43));
            public static final GUIColor FOREGROUND = new GUIColor(new Color(85, 130, 23));
            public static final GUIColor TEXT = new GUIColor(new Color(0, 0, 0));
        }
        
        /** Colors of the event nodes. */
        public static final class EventNode {
            public static final GUIColor BACKGROUND = new GUIColor(new Color(255, 184, 97));
            public static final GUIColor BACKGROUND_TERMINAL = new GUIColor(new Color(230, 126, 0));
            public static final GUIColor BACKGROUND_INITIAL = new GUIColor(new Color(230, 126, 0));
            
            public static final GUIColor FOREGROUND = new GUIColor(new Color(130, 82, 23));
            public static final GUIColor FOREGROUND_TERMINAL = new GUIColor(new Color(130, 82, 23));
            public static final GUIColor FOREGROUND_INITIAL = new GUIColor(new Color(130, 82, 23));
            public static final GUIColor TEXT = new GUIColor(new Color(0, 0, 0));
        }
        
    }
    
    /** Colors of the decision tree window. */
    public static final class DecisionTree {
        public static final GUIColor BACKGROUND = Network.BACKGROUND;
        public static final GUIColor WINDOW = new GUIColor(new Color(0, 0, 255));
        /** Laid over a node that can still be expanded, to darken it while its name stays legible. */
        public static final GUIColor EXPANDABLE_NODE_SHADE = new GUIColor(new Color(0, 0, 0, 45));
    }
    
    /** Colors of the tables of the interface. */
    public static final class Tables {
        
        public static final List<GUIColor> HEADER_FOREGROUND_COLORS = List.of(
                new GUIColor(new Color(124, 107, 33)),
                new GUIColor(new Color(128, 0, 64)),
                new GUIColor(new Color(10, 51, 188)),
                new GUIColor(new Color(107, 169, 52))
        );
        
        public static final GUIColor HEADER_BACKGROUND = new GUIColor(new Color(220, 220, 220));
        public static final GUIColor FROZEN_CELL_BACKGROUND = new GUIColor(new Color(192, 192, 192));
        public static final GUIColor FROZEN_CELL_FOREGROUND = new GUIColor(new Color(0, 0, 0));
        
        public static final GUIColor EDITING_BACKGROUND = new GUIColor(new Color(54, 54, 54));
        public static final GUIColor EDITING_FOREGROUND = new GUIColor(new Color(255, 255, 255));
        
        public static final ValuesTableCellRenderer.EditableCellColor EDITABLE_CELL_COLOR = (isSelected, rowIndex, columnIndex) -> {
            ValuesTableCellRenderer.CellColor cellColor = new ValuesTableCellRenderer.CellColor();
            switch (rowIndex % 2) {
                case 0 -> {
                    cellColor.foreground=new GUIColor(new Color(0, 0, 0))
                            .inDark(new Color(255, 255, 255));
                    cellColor.background=new GUIColor(new Color(255, 255, 255))
                            .inDark(new Color(100, 100, 100));
                }
                default -> {
                    cellColor.foreground=new GUIColor(new Color(0, 0, 0))
                            .inDark(new Color(255, 255, 255));
                    cellColor.background=new GUIColor(new Color(238, 242, 255))
                            .inDark(new Color(115, 115, 115));
                }
            };
            if (isSelected) {
                cellColor.foreground=new GUIColor(new Color(255, 255, 255))
                        .inDark(new Color(255, 255, 255));
                cellColor.background=new GUIColor(new Color(82, 82, 82))
                        .inDark(new Color(0, 0, 0));
            }
            return cellColor;
        };
        
        
        /** Colors of the tables built on {@code KeyTable}. */
        public static final class KeyTable {
            public static final GUIColor GRID_COLOR = new GUIColor(new Color(64, 64, 64)).negativizeInDark();
            public static final GUIColor SELECTION_BACKGROUND_COLOR = new GUIColor(new Color(211, 211, 211)).negativizeInDark();
            public static final GUIColor SELECTION_FOREGROUND_COLOR = new GUIColor(new Color(0, 0, 0)).negativizeInDark();
            public static final GUIColor BACKGROUND_COLOR = new GUIColor(new Color(230, 230, 250))
                    .inDark(new Color(61, 61, 68));
            
        }
        
        /** Colors of the tables of values of the potentials. */
        public static final class ValuesTable {
            public static final GUIColor GRID_COLOR = new GUIColor(new Color(128, 128, 128));
            public static final GUIColor UNCERTAINTY_BACKGROUND = new GUIColor(new Color(255, 255, 255));
            public static final GUIColor UNCERTAINTY_FOREGROUND = new GUIColor(new Color(0, 0, 0));
            public static final GUIColor OPTIMAL_POLICY = new GUIColor(new Color(80, 220, 95));
        }
    }
    
    /** Colors of the results of cost-effectiveness analysis. */
    public static final class CostEffectiveness {
        public static final GUIColor WTP_SLOPE = new GUIColor(new Color(0, 0, 0));
        public static final GUIColor BACKGROUND = new GUIColor(new Color(255, 255, 255));
    }
    
    /** Colors of the tools for the developers of OpenMarkov. */
    public static final class DevelopmentTools {
        /** Colors of the tool that shows the history of edits. */
        public static final class EditHistory {
            public static final GUIColor EDIT_TO_REDO_BACKGROUND = General.CORRECT;
            public static final GUIColor EDIT_TO_UNDO_BACKGROUND = General.WRONG;
        }
    }
    
    /** Default colors of the boxes drawn on the canvas, such as the messages of the editor. */
    public static final class Graphics {
        public static final GUIColor DEFAULT_BACKGROUND_COLOR = new GUIColor(new Color(192, 192, 192)).inDark(new Color(64, 64, 64));
        public static final GUIColor DEFAULT_BOX_BORDER_COLOR = new GUIColor(new Color(0, 0, 0)).inDark(new Color(255, 255, 255));
    }
    
    /** Colors of the splash screen shown while OpenMarkov starts. */
    public static final class SplashScreen {
        
        public static final GUIColor PROGRESS_BAR_FOREGROUND = new GUIColor(new Color(23, 64, 130))
                .inDark(new Color(250, 203, 141));
        public static final GUIColor PROGRESS_BAR_BACKGROUND = new GUIColor(new Color(211, 219, 231))
                .inDark(new Color(80, 70, 50));
        public static final GUIColor MESSAGE_FOREGROUND = new GUIColor(new Color(60, 74, 94))
                .inDark(new Color(186, 182, 182));
    }
    
    /** Colors of the temporal evolution of variables. */
    public static final class TemporalEvoluation {
        public static final GUIColor BACKGROUND = new GUIColor(new Color(255, 255, 255));
        public static final GUIColor DOMAIN = new GUIColor(new Color(64, 64, 64));
    }
    
    /** Colors of the network in inference mode. */
    public static final class Inference {
        public static final GUIColor BOX_BACKGROUND = new GUIColor(new Color(255, 255, 255));
        public static final GUIColor BOX_FOREGROUND = new GUIColor(new Color(0, 0, 0));
        public static final GUIColor BOX_TEXT = new GUIColor(new Color(0, 0, 0));
        public static final GUIColor STATE_BAR_BORDER = new GUIColor(new Color(0, 0, 0));
        
        /** The colors with which the results of one evidence case are drawn. */
        public record EvidenceCaseColor(GUIColor background, GUIColor foreground) {
        }
        
        public static final List<EvidenceCaseColor> EVIDENCE_CASES_COLORS = List.of(
                new EvidenceCaseColor(new GUIColor(new Color(255, 0, 0)), new GUIColor(new Color(255, 255, 255))),
                new EvidenceCaseColor(new GUIColor(new Color(0, 0, 255)), new GUIColor(new Color(255, 255, 255))),
                new EvidenceCaseColor(new GUIColor(new Color(0, 190, 0)), new GUIColor(new Color(255, 255, 255))),
                new EvidenceCaseColor(new GUIColor(new Color(255, 0, 255)), new GUIColor(new Color(0, 0, 0))),
                new EvidenceCaseColor(new GUIColor(new Color(255, 153, 51)), new GUIColor(new Color(0, 0, 0)))
        );
        
    }
    
    /** Colors of the sensitivity analysis charts. */
    public static final class SensitivityAnalysis {
        public static final GUIColor TEXT = new GUIColor(new Color(0, 0, 0));
        public static final GUIColor POINT_PER_PARAMETER_BACKGROUND = new GUIColor(new Color(255, 255, 255));
        public static final GUIColor PLOT_BACKGROUND = new GUIColor(new Color(0, 0, 255));
        public static final GUIColor CHART_BACKGROUND = new GUIColor(new Color(255, 255, 255));
        
        public static final List<GUIColor> BAR_COLORS = List.of(new GUIColor(new Color(255, 0, 0)),
                                                                new GUIColor(new Color(0, 0, 255)),
                                                                new GUIColor(new Color(0, 255, 0)),
                                                                new GUIColor(new Color(255, 255, 0)),
                                                                new GUIColor(new Color(255, 0, 255)),
                                                                new GUIColor(new Color(0, 255, 255)),
                                                                new GUIColor(new Color(255, 200, 0)),
                                                                new GUIColor(new Color(255, 175, 175)),
                                                                new GUIColor(new Color(128, 128, 128)),
                                                                new GUIColor(new Color(192, 192, 192)),
                                                                new GUIColor(new Color(64, 64, 64)));
        
    }
    
    /** Colors of the fast menu, which shows the options of a contextual menu as buttons around a circle. */
    public static final class FastMenu {
        
        public static final GUIColor OPTION_BACKGROUND = new GUIColor(new Color(255, 255, 255));
        
        /** Colors of the circle drawn behind the buttons. */
        public static final class Radial {
            public static final GUIColor CIRCLE_BACKGROUND = new GUIColor(new Color(200, 219, 220, 50));
            public static final GUIColor CIRCLE_OUTLINE = new GUIColor(new Color(130, 178, 180, 140));
            public static final GUIColor CIRCLE_CENTER = new GUIColor(new Color(130, 176, 180, 160));
        }
    }
    
    /** Colors of the panel where the user assigns keys and mouse actions. */
    public static final class Bindings {
        public static final GUIColor BOUND = new GUIColor(new Color(103, 190, 114, 102));
        public static final GUIColor UNBOUND = new GUIColor(new Color(134, 134, 134, 255));
        public static final GUIColor MODIFYING = new GUIColor(new Color(17, 64, 255));
        public static final GUIColor HOVER = new GUIColor(new Color(79, 176, 255));
        public static final GUIColor INVALID = new GUIColor(new Color(217, 70, 70));
    }
    
    /** Colors of the split of a dataset into training and testing sets, in the evaluation of Bayesian networks. */
    public static final class SplitSet {
        /** Colors of the dialog that shows the split. */
        public static final class Dialog {
            public static final GUIColor VARIABLE_SEPARATOR = new GUIColor(new Color(97, 97, 97))
                    .inDark(new Color(186, 186, 186));
        }
    }
    
    /** Colors of the evaluation of Bayesian networks. */
    public static final class BayesianNetworkEvaluation {
        /** Colors of the spreadsheet in which the results of the evaluation are written. */
        public static final class ResultingExcel {
            public static final GUIColor HEADER = new GUIColor(new Color(0, 111, 255));
            public static final GUIColor LIGHT_HEADER = new GUIColor(new Color(100, 169, 255));
            public static final GUIColor MARKED = new GUIColor(new Color(255, 192, 132));
        }
    }
    
    public static final class Learning {
        public static final class EditTable {
            public static final GUIColor SELECTED_FOREGROUND = new GUIColor(new Color(0, 0, 0));
            
            public static final GUIColor SELECTED_BACKGROUND = new GUIColor(new Color(255, 153, 51))
                    .inDark(() -> new Color(253, 213, 171));
            
            public static final GUIColor HEADER_FOREGROUND = new GUIColor(new Color(255, 255, 255))
                    .inTheme(Theme.LIGHT, () -> new Color(255, 255, 255))
                    .inDark(() -> new Color(0, 0, 0));
            
            public static final GUIColor HEADER_BACKGROUND = new GUIColor(new Color(255, 255, 255))
                    .inTheme(Theme.LIGHT, () -> new Color(0, 93, 255))
                    .inDark(() -> new Color(89, 151, 253));
            
            
        }
    }
}
