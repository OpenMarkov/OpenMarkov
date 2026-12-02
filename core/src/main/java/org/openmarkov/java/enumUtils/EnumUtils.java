package org.openmarkov.java.enumUtils;

/**
 * Conversions of the name of an enum constant, such as {@code MY_CONSTANT}, into other ways of writing it.
 */
public class EnumUtils {
    
    /**
     * Returns the name of {@code enumConstant} in camel case: {@code MY_CONSTANT} gives {@code myConstant}.
     */
    public static String toCamelCase(Enum<?> enumConstant) {
        var name = enumConstant.name();
        String camelCased = "";
        var shouldCapitalize = false;
        for (var character : name.toCharArray()) {
            if (character == '_') {
                shouldCapitalize = true;
                continue;
            }
            if (shouldCapitalize) {
                camelCased += Character.toUpperCase(character);
                shouldCapitalize = false;
            } else {
                camelCased += (Character.toLowerCase(character));
            }
        }
        return camelCased;
    }
    
    /**
     * Returns the name of {@code enumConstant} in Pascal case: {@code MY_CONSTANT} gives {@code MyConstant}.
     */
    public static String toPascalCase(Enum<?> enumConstant) {
        var name = enumConstant.name();
        String pascalCased = "";
        var shouldCapitalize = true;
        for (var character : name.toCharArray()) {
            if (character == '_') {
                shouldCapitalize = true;
                continue;
            }
            if (shouldCapitalize) {
                pascalCased += Character.toUpperCase(character);
                shouldCapitalize = false;
            } else {
                pascalCased += Character.toLowerCase(character);
            }
        }
        return pascalCased;
    }
    
    /**
     * Returns the name of {@code enumConstant} as a title: {@code MY_CONSTANT} gives {@code My Constant}.
     */
    public static String toTitleCase(Enum<?> enumConstant) {
        var name = enumConstant.name();
        String titleCased = "";
        var shouldCapitalize = true;
        for (var character : name.toCharArray()) {
            if (character == '_') {
                titleCased += " ";
                shouldCapitalize = true;
                continue;
            }
            if (shouldCapitalize) {
                titleCased += Character.toUpperCase(character);
                shouldCapitalize = false;
            } else {
                titleCased += Character.toLowerCase(character);
            }
        }
        return titleCased.toString();
    }
    
}
