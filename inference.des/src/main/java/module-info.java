/**
 * Support for discrete-event simulation: the simulation data of each node, the random numbers it uses and the
 * errors of networks that cannot be simulated.
 */
open module inference.DES {
    requires org.openmarkov.core;
    requires ssj;
    requires org.jetbrains.annotations;
    
    exports org.openmarkov.inference.DES;
    exports org.openmarkov.inference.DES.exception;

    provides org.openmarkov.core.localize.spi.LocalizeResourcesProvider with org.openmarkov.inference.DES.localize.InferenceDESResourceBundleProvider;
}
