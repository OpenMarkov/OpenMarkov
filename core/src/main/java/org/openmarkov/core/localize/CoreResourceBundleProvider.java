package org.openmarkov.core.localize;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.localize.spi.LocalizeResourcesProvider;

/**
 * The {@link LocalizeResourcesProvider} of the {@code core} module, whose localization files are in the resource
 * directory {@code /core/localize}.
 */
public class CoreResourceBundleProvider implements LocalizeResourcesProvider {
    
    @Override
    public @NotNull String getRootOfResources() {
        return "/core";
    }
    
}
