package org.openmarkov.gui.license;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A license of OpenMarkov or of a third-party library it uses, as the {@code Help} menu shows it.
 */
public class License {
    
    public final @NotNull String name;
    /** Address of the license on the web. */
    public final @NotNull String URL;
    /** The {@code distribution} element of the license in the list of third-party licenses, or {@code null}. */
    public final @Nullable String distribution;
    /** Path of the classpath resource with the text of the license, or {@code null} if there is none. */
    public final @Nullable String resource;
    /** The {@code comments} element of the license in the list of third-party licenses, or {@code null}. */
    public final @Nullable String comments;
    private LicenseHolder holder;
    
    public License(@NotNull String name, @NotNull String url, @Nullable String distribution, @Nullable String resource, @Nullable String comments) {
        this.name = name;
        this.URL = url;
        this.distribution = distribution;
        this.resource = resource;
        this.comments = comments;
    }
    
    /** Returns a license with the same data and no holder. */
    License copy() {
        return new License(this.name, this.URL, this.distribution, this.resource, this.comments);
    }
    
    public @NotNull String name() {
        return this.name;
    }
    
    /** Returns the library this license belongs to; {@code null} until {@link #setHolder} has been called. */
    public @NotNull LicenseHolder holder() {
        return this.holder;
    }
    
    public void setHolder(@NotNull LicenseHolder holder) {
        this.holder = holder;
    }
    
    @Override
    public String toString() {
        String toString = "";
        if (this.holder != null) {
            toString += this.holder.descriptor() + " - ";
        }
        toString += this.name + " from " + this.URL;
        return toString;
    }
}
