package org.openmarkov.io.localize;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.localize.spi.LocalizeResourcesProvider;

/**
 * The {@link LocalizeResourcesProvider} of the {@code io} module, whose localization files are in the resource
 * directory {@code /io/localize}.
 */
//@BindLocalizations(filePath = "io/localize/io_class_localizations_en.xml.xml", fileIsDirectoryChild = true)
public class IOResourceBundleProvider implements LocalizeResourcesProvider {
    
    @Override
    public @NotNull String getRootOfResources() {
        return "/io";
    }
    
}
