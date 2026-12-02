package org.openmarkov.gui.commonComponents;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.Localizable;

/**
 * An option of a combo box that either sets one value for all the items, or lets the user specify the
 * value of each item separately.
 *
 * @param <T> type of the value set for all the items
 */
public class GeneralMode<T extends Localizable> {
    
    private final boolean specifyEach;
    private final String alternateNameInSpecifyEach;
    private final @Nullable T applyOnAll;
    
    private GeneralMode(boolean specifyEach, String alternateNameInSpecifyEach, @Nullable T applyOnAll) {
        this.specifyEach = specifyEach;
        this.alternateNameInSpecifyEach = alternateNameInSpecifyEach;
        this.applyOnAll = applyOnAll;
    }
    
    /**
     * Returns the option that sets {@code applyOnAll} for all the items, shown as "Set all to: " followed
     * by that value.
     */
    public static <T extends Localizable> GeneralMode<T> asSetAllTo(T applyOnAll) {
        return new GeneralMode<>(false, null, applyOnAll);
    }
    
    /**
     * Returns the option of specifying each item separately, shown as {@code nameInSpecifyEach}, or as
     * "Specify each" when it is null.
     */
    public static <T extends Localizable> GeneralMode<T> manuallySpecifyingEach(String nameInSpecifyEach) {
        return new GeneralMode<>(true, nameInSpecifyEach,  null);
    }
    
    public boolean isSpecifyEach() {
        return specifyEach;
    }
    
    /**
     * Returns the value to set for all the items, or null for the option of specifying each.
     */
    public @Nullable T commonValueToSet() {
        return this.applyOnAll;
    }
    
    @Override public @NotNull String toString() {
        if (this.specifyEach) {
            if(this.alternateNameInSpecifyEach!=null){
                return this.alternateNameInSpecifyEach;
            }
            return "Specify each";
        }
        return "Set all to: " + applyOnAll.localize();
    }
    
}
