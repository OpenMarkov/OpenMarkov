import org.openmarkov.costEffectiveness.localize.CostEffectivenessResourceBundleProvider;

/**
 * The cost-effectiveness analysis tool: the dialog where the user chooses the scope of the analysis, and its
 * results.
 */
open module org.openmarkov.costeffectiveness {
    requires java.desktop;
    requires org.apache.commons.io;
    requires org.jetbrains.annotations;
    requires org.jfree.jfreechart;
    requires org.openmarkov.core;
    requires org.openmarkov.gui;
    requires org.openmarkov.inference;
    requires swing.layout;

    exports org.openmarkov.costEffectiveness.localize;
    exports org.openmarkov.costEffectiveness;

    provides org.openmarkov.core.localize.spi.LocalizeResourcesProvider with CostEffectivenessResourceBundleProvider;
    provides org.openmarkov.gui.toolplugin.ToolPlugin with org.openmarkov.costEffectiveness.CostEffectivenessPlugin;
}
