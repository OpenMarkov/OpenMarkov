package org.openmarkov.core.stringformat;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestConfig;

import java.util.Locale;

/**
 * @author Manuel Arias
 */
class LocalizationFormatterTest {

    @Test final void anAbsentStyleGivesTheDefaultFormatter() {
        Assertions.assertSame(LocalizationFormatter.DEFAULT, LocalizationFormatter.of(null));
        Assertions.assertSame(LocalizationFormatter.DEFAULT, LocalizationFormatter.of("  "));
    }

    @Test final void theStyleIsReadWhateverItsCase() {
        Assertions.assertEquals(LocalizationFormatter.LocalizationFormatterLength.SHORT,
                                LocalizationFormatter.of("SHORT").desiredLength);
        Assertions.assertEquals(LocalizationFormatter.ListFormat.DETAIL,
                                LocalizationFormatter.of("Detail").listSeparator);
    }

    /**
     * The style comes from a resource bundle and is matched against the names of the enums, wherever the program runs:
     * in Turkish, an upper case I becomes a dotless ı.
     */
    @Tag(TestConfig.DisabledInParallel)
    @Test final void theStyleIsReadTheSameInATurkishLocale() {
        Locale previousDefault = Locale.getDefault();
        try {
            Locale.setDefault(Locale.of("tr"));

            Assertions.assertEquals(LocalizationFormatter.ListFormat.DETAIL,
                                    LocalizationFormatter.of("detail").listSeparator);
        } finally {
            Locale.setDefault(previousDefault);
        }
    }
}
