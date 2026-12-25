package org.openmarkov.gui.configuration;

import com.google.gson.reflect.TypeToken;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.developmentStaticAnalysis.ToCheck;
import org.openmarkov.gui.configuration.gson.GsonCommon;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.prefs.Preferences;

/**
 * A user preference of type {@code T}, stored as text under a path such as {@code user_interface/ui_scale}. The
 * preferences of OpenMarkov are declared in {@link UserPreferences}.
 * <p>
 * The value is read from storage the first time it is needed, and stored each time it is set. The storage is the
 * first one that works on this machine, in this order: the folder {@code .openmarkov/preferences} in the user's home,
 * the folder {@code openmarkov_preferences} in the working directory, the Java {@link Preferences}, and, when none of
 * them works, memory for the current session only. When nothing is stored, or the stored text does not give a value of
 * type {@code T}, the preference takes its default value.
 * <p>
 * The main operations are:
 * <ul>
 *     <li>{@link UserPreference#get()}: gives the value, reading it from storage or taking the default value.</li>
 *     <li>{@link UserPreference#set(T)}: changes the value and stores it.</li>
 *     <li>{@link UserPreference#save()}: stores the current value.</li>
 *     <li>{@link UserPreference#clear()}: removes the value, from memory and from storage.</li>
 * </ul>
 *
 * @param <T> The type of the Value.
 *
 * @author jrico
 */
public final class UserPreference<T> {
    
    /**
     * When set to true, {@link UserPreference#save()} stores nothing and {@link UserPreference#initialize()} takes the
     * default value instead of reading storage. {@link UserPreference#isSet()} and {@link UserPreference#clear()} still
     * use the storage.
     */
    public static boolean IGNORE_STORAGE = false;
    
    /**
     * The default resolve strategy is that which can put and clear a value two times, and no longer has it.
     */
    private static final UserPreferenceResolveStrategy RESOLVE_STRATEGY = Arrays
            .stream(UserPreferenceResolveStrategy.values())
            .filter(strategy ->
                            strategy.put(List.of("test.test"), "test")
                                    && strategy.clear(List.of("test.test"))
                                    && strategy.put(List.of("test.test"), "test")
                                    && strategy.clear(List.of("test.test"))
                                    && !strategy.isSet(List.of("test.test"))
            )
            .findFirst()
            .orElse(UserPreferenceResolveStrategy.SESSION);
    
    private final @NotNull List<String> preferencePath;
    private final @NotNull Supplier<? extends T> defaultValue;
    private final @NotNull Predicate<Object> verifyIsInstance;
    private final @NotNull Class<T> tClass;
    private final @NotNull Function<String, T> deserializeWith;
    private final @NotNull Function<T, String> serializeWith;
    private final @Nullable BackupInfo backupInfo;
    
    private @Nullable T value;
    private boolean isInitialized;
    private boolean modified;
    
    
    static <T extends Serializable> UserPreference<T> of(@NotNull String preferencePath, @NotNull Supplier<? extends T> defaultValue, BackupInfo backupInfo, @Nullable TypeToken<T> typeToken) {
        return new UserPreference<>(preferencePath, defaultValue, null, null,
                                    (string) -> GsonCommon.GSON.fromJson(string, typeToken),
                                    (value) -> GsonCommon.GSON.toJson(value, typeToken.getType()), backupInfo);
    }
    
    
    UserPreference(@NotNull String preferencePath, @NotNull Supplier<? extends T> defaultValue, @Nullable Class<T> tClass, @Nullable Predicate<Object> verifyIsInstance, Function<String, T> deserializeWith, Function<T, String> serializeWith, @Nullable BackupInfo backupInfo) {
        this.backupInfo = backupInfo;
        deserializeWith = deserializeWith != null ? deserializeWith : JavaSerializationUtils::deserialize;
        serializeWith = serializeWith != null ? serializeWith : JavaSerializationUtils::serialize;
        verifyIsInstance = verifyIsInstance != null ? verifyIsInstance : o -> true;
        tClass = tClass != null ? tClass : (Class<T>) Object.class;
        
        this.preferencePath = List.of(preferencePath.split("/"));
        this.defaultValue = defaultValue;
        this.tClass = tClass;
        this.verifyIsInstance = verifyIsInstance;
        this.deserializeWith = deserializeWith;
        this.serializeWith = serializeWith;
    }
    
    
    /**
     * Gets the value corresponding to the node.
     * <p>
     * If the node is empty (because it was cleared or wasn't ever written) or its value is not of type {@code T}, it
     * will return the calculated result of {@link UserPreference#defaultValue}.
     * <p>
     * This operation is cached, meaning if the value was calculated in a previous call to
     * {@code get()}, it won't re-calculate it again, so the value is only loaded when needed.
     *
     * @return the value corresponding to the node.
     */
    public T get() {
        this.initialize();
        return this.value;
    }
    
    /**
     * Reads the value from storage, unless it has already been read or set. The value is the default one when nothing
     * is stored, when the stored text does not give a value of type {@code T}, or when {@link #IGNORE_STORAGE} is set.
     */
    public void initialize() {
        if (this.isInitialized) return;
        if (UserPreference.IGNORE_STORAGE) {
            this.isInitialized = true;
            this.value = this.defaultValue.get();
            return;
        }
        String nodeValue = UserPreference.RESOLVE_STRATEGY.get(this.preferencePath);
        if (nodeValue == null) {
            this.isInitialized = true;
            this.value = this.defaultValue.get();
            return;
        }
        T value;
        try {
            value = this.deserializeWith.apply(nodeValue);
            boolean isInvalid = !this.verifyIsInstance.test(value) || !this.tClass.isInstance(value);
            if (isInvalid) {
                value = this.defaultValue.get();
            }
        } catch (RuntimeException e) {
            value = this.defaultValue.get();
        }
        this.value = value;
        this.isInitialized = true;
    }
    
    /**
     * Returns whether the value has been set during this session or is present in storage.
     * <p>
     * This does not trigger initialization of the value.
     */
    public boolean isSet() {
        return this.modified || UserPreference.RESOLVE_STRATEGY.isSet(this.preferencePath);
    }
    
    /**
     * Manually sets the {@link UserPreference#value} of this node, which also implies calling to
     * {@link UserPreference#save()} in order to save your changes persistently.
     *
     * @param newValue the new value, it must not be null.
     */
    public void set(@NotNull T newValue) {
        this.value = newValue;
        this.isInitialized = true;
        this.modified = true;
        this.save();
    }
    
    /**
     * Persistently saves the value into the node.
     * <p>
     * If the value hasn't been loaded by a previous call to {@link UserPreference#get()}, the changes won't be saved.
     */
    @ToCheck(reasonKind = ToCheck.ReasonKind.USER_EXPERIENCE,
            reasonDescription = "Many of the exceptions of this class are ignored, as otherwise, the user would be" +
                    "bombarded with exceptions happening if their OS doesn't allow to use Backing Stores. But, do we " +
                    "want them to be logged nevertheless")
    public void save() {
        if (UserPreference.IGNORE_STORAGE || !this.isInitialized) {
            return;
        }
        try {
            UserPreference.RESOLVE_STRATEGY.put(this.preferencePath, getSerialized());
        } catch (RuntimeException ignored) {
            ignored.printStackTrace();
        }
    }
    
    /**
     * Returns the current value as the text it is stored as. It does not read the value from storage: before the
     * value is read or set, it gives the text of {@code null}.
     */
    public String getSerialized() {
        return this.serializeWith.apply(this.value);
    }
    
    /**
     * Sets the value from the text it is stored as, and saves it, as {@link #set} does. Text that gives {@code null} or
     * a value of the wrong type is ignored; text that cannot be decoded makes the decoder throw its exception.
     */
    public void setSerialized(String serialized) {
        T deserializedValue = this.deserializeWith.apply(serialized);
        boolean isInvalid = !this.verifyIsInstance.test(deserializedValue) || !this.tClass.isInstance(deserializedValue);
        if (!isInvalid) {
            this.set(deserializedValue);
        }
    }
    
    /**
     * Removes the value from memory and from storage. The next call to {@link UserPreference#get()} reads the storage
     * again and, with nothing stored, gives the default value.
     */
    public void clear() {
        UserPreference.RESOLVE_STRATEGY.clear(this.preferencePath);
        this.value = null;
        this.isInitialized = false;
        this.modified = false;
    }
    
    /**
     * This is a shortcut method intended to be used for simple operations where you need to get the value, modify it,
     * and save it, all of it consecutively.
     *
     * @param onValue action to trigger over the value.
     */
    public void use(@NotNull Consumer<? super @NotNull T> onValue) {
        onValue.accept(this.get());
        this.save();
    }
    
    public @NotNull List<String> getPreferencePath() {
        return this.preferencePath;
    }
    
    /**
     * This is a shortcut method intended to be used for simple operations where you need to get the value, modify it,
     * and save it, all of it consecutively.
     *
     * @param onValue action to trigger over the value.
     */
    public <V> V use(@NotNull Function<? super @NotNull T, V> onValue) {
        V returnValue = onValue.apply(this.get());
        this.save();
        return returnValue;
    }
    
    public boolean isBackupable() {
        return this.backupInfo != null;
    }
    
    public @Nullable BackupInfo backupInfo() {
        return this.backupInfo;
    }
    
    /**
     * How a preference takes part in the backups of the settings dialog, which writes the chosen preferences to a file
     * and restores them from it.
     *
     * @param backupByDefault       whether its check box starts ticked; when creating a backup, only if the preference
     *                              is set
     * @param preferenceTitle       the text of its check box
     * @param preferenceDescription the help text shown beside its check box
     * @param onBackup              run after the preference is restored from a backup with a different value, or reset
     *                              to its default value
     */
    public record BackupInfo(boolean backupByDefault, @NotNull String preferenceTitle,
                             @NotNull String preferenceDescription, @NotNull Runnable onBackup) {
        
    }
    
}
