package org.openmarkov.gui.dialog.common;

/**
 * Sets of options for an {@link OptionDialog}. Each option shows its name with only the first letter in upper case.
 */
public class CommonOptions {
    
    /**
     * The options Yes and No.
     */
    public enum YesNo implements OptionDialog.ToOptionsDialog {
        YES,
        NO;
        
        @Override public String toString() {
            String lowerCase = super.toString().toLowerCase();
            return lowerCase.substring(0, 1).toUpperCase() + lowerCase.substring(1);
        }
    }
    
    /**
     * The options Yes, No and Cancel.
     */
    public enum YesNoCancel implements OptionDialog.ToOptionsDialog {
        YES,
        NO,
        CANCEL;
        
        @Override public String toString() {
            String lowerCase = super.toString().toLowerCase();
            return lowerCase.substring(0, 1).toUpperCase() + lowerCase.substring(1);
        }
    }
    
    
}