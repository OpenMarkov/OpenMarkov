package org.openmarkov.integrationTests.localize;

import org.jetbrains.annotations.NotNull;
//import org.openmarkov.annotation_processing.localization_bindings.BindLocalizations;
import org.openmarkov.core.localize.spi.LocalizeResourcesProvider;

//@BindLocalizations(filePath = "integrationTests/localize/IntegrationTestsExceptions_en.xml", fileIsDirectoryChild = true)
/**
 * Provider that makes the XML localization files of the integrationTests module, under
 * {@code /integrationTests/localize}, available to {@link org.openmarkov.core.localize.StringDatabase}.
 */
public class IntegrationTestResourceBundleProvider implements LocalizeResourcesProvider {
    
    @Override
    public @NotNull String getRootOfResources() {
        return "/integrationTests";
    }
    
}
