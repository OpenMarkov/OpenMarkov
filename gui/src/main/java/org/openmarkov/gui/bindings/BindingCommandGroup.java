package org.openmarkov.gui.bindings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * A command that runs an action when a binding, or a list of bindings, meets a condition on an input event, for
 * instance when its combination has just been pressed. A {@link BindingCommandReactor} passes the events to it.
 *
 * @param <TInputEvent> the class of the events the action receives
 * @param <BindGroup>   a single {@link Binding} or a {@link BindingGroup.BindingList}
 */
public class BindingCommandGroup<TInputEvent extends InputEvent, BindGroup extends BindingCommandGroup.BindingGroup> {
    
    /**
     * A single {@link Binding}, or a list of bindings, that a command reacts to.
     */
    public sealed interface BindingGroup permits Binding, BindingGroup.BindingList {
        /**
         * A list of bindings that a command reacts to together, as its {@link GroupReaction} says.
         */
        public final class BindingList extends ArrayList<Binding> implements BindingGroup {
            public BindingList(Binding... bindings) {
                this.addAll(List.of(bindings));
            }
        }
        
        /**
         * Returns the locator of the binding, or the locators of the bindings of the list between brackets.
         */
        public default String name() {
            return switch (this) {
                case Binding binding -> binding.locator;
                case BindingList bindingList -> "[" + bindingList.stream()
                                                                 .map(binding -> binding.locator)
                                                                 .collect(Collectors.joining(", ")) + "]";
            };
        }
    }
    
    
    /**
     * The kinds of input events a command can react to.
     */
    public enum OnEvent {
        KEY_PRESSED,
        KEY_RELEASED,
        KEY_TYPED,
        MOUSE_WHEEL_MOVED,
        
        MOUSE_CLICKED,
        MOUSE_PRESSED,
        MOUSE_RELEASED,
        MOUSE_ENTERED,
        MOUSE_EXITED,
        MOUSE_DRAGGED,
        MOUSE_MOVED;
        
        public static final List<OnEvent> ALL = Arrays.stream(OnEvent.values()).toList();
        
        /**
         * Returns the kind of {@code inputEvent}, or null when its class is not exactly {@code KeyEvent},
         * {@code MouseEvent} or {@code MouseWheelEvent}.
         */
        static @Nullable OnEvent of(InputEvent inputEvent) {
            return switch (inputEvent) {
                case KeyEvent keyEvent when keyEvent.getClass() == KeyEvent.class -> switch (keyEvent.getID()) {
                    case KeyEvent.KEY_PRESSED -> OnEvent.KEY_PRESSED;
                    case KeyEvent.KEY_RELEASED -> OnEvent.KEY_RELEASED;
                    case KeyEvent.KEY_TYPED -> OnEvent.KEY_TYPED;
                    default -> null;
                };
                case MouseWheelEvent mouseEvent when mouseEvent.getClass() == MouseWheelEvent.class ->
                        OnEvent.MOUSE_WHEEL_MOVED;
                case MouseEvent mouseEvent when mouseEvent.getClass() == MouseEvent.class ->
                        switch (mouseEvent.getID()) {
                            case MouseEvent.MOUSE_CLICKED -> OnEvent.MOUSE_CLICKED;
                            case MouseEvent.MOUSE_PRESSED -> OnEvent.MOUSE_PRESSED;
                            case MouseEvent.MOUSE_RELEASED -> OnEvent.MOUSE_RELEASED;
                            case MouseEvent.MOUSE_ENTERED -> OnEvent.MOUSE_ENTERED;
                            case MouseEvent.MOUSE_EXITED -> OnEvent.MOUSE_EXITED;
                            case MouseEvent.MOUSE_DRAGGED -> OnEvent.MOUSE_DRAGGED;
                            case MouseEvent.MOUSE_MOVED -> OnEvent.MOUSE_MOVED;
                            default -> null;
                        };
                default -> null;
            };
        }
        
        /**
         * Returns true for mouse moves and drags.
         */
        public boolean isMovement() {
            return switch (this) {
                case KEY_PRESSED, MOUSE_EXITED, MOUSE_ENTERED, MOUSE_RELEASED, MOUSE_PRESSED, MOUSE_CLICKED,
                     MOUSE_WHEEL_MOVED, KEY_TYPED, KEY_RELEASED -> false;
                case MOUSE_DRAGGED, MOUSE_MOVED -> true;
            };
        }
    }
    
    /**
     * Whether a command triggers when all the bindings of its list meet the condition, when any of them does, or when
     * none does. For a single binding, ALL and ANY mean that it meets the condition.
     */
    public enum GroupReaction {
        ALL, ANY, NONE;
    }
    
    public final @NotNull BindGroup bindings;
    private @NotNull Binding.MeetCondition meetCondition;
    private @NotNull GroupReaction groupReaction;
    
    private @Nullable Binding.MeetCondition previousMeetCondition;
    private @Nullable GroupReaction previousGroupReaction;
    
    final @NotNull Set<OnEvent> eventsToReact;
    
    /** Whether, once this command has run its action, the reactor stops trying the commands after it. */
    public final boolean isBlocker;
    /** The class of the events this command accepts; events of other classes do not trigger it. */
    public final @NotNull Class<TInputEvent> inputKind;
    
    private @NotNull BiConsumer<TInputEvent, BindGroup> onCommand;
    private @NotNull List<BiPredicate<TInputEvent, BindGroup>> processIf;
    
    /**
     * Creates a command that does nothing until {@link #withAction} gives it an action, and that triggers when any of
     * the bindings meets {@code meetCondition}.
     *
     * @param blocksOtherCommands whether, once it has run its action, the commands after it are not tried
     * @param inputKind           the class of the events it accepts, or {@code null} for any input event
     * @param eventsToReact       the kinds of events it reacts to
     */
    public static <TInputEvent extends InputEvent, BindGroup extends BindingGroup> BindingCommandGroup<TInputEvent, BindGroup> of(
            BindGroup binding,
            @NotNull Binding.MeetCondition meetCondition,
            boolean blocksOtherCommands,
            @Nullable Class<TInputEvent> inputKind,
            @NotNull List<OnEvent> eventsToReact
    ) {
        return new BindingCommandGroup<>(binding,
                                         meetCondition,
                                         blocksOtherCommands,
                                         Optional.ofNullable(inputKind)
                                                 .orElseGet(() -> (Class<TInputEvent>) InputEvent.class),
                                         eventsToReact);
    }
    
    BindingCommandGroup(
            BindGroup binding,
            @NotNull Binding.MeetCondition meetCondition,
            boolean blocksOtherCommands,
            @NotNull Class<TInputEvent> inputKind,
            @NotNull List<OnEvent> eventsToReact
    ) {
        this.bindings = binding;
        this.meetCondition = meetCondition;
        this.isBlocker = blocksOtherCommands;
        this.inputKind = inputKind;
        this.groupReaction = GroupReaction.ANY;
        this.onCommand = (_, _) -> {
        };
        this.eventsToReact = Set.copyOf(eventsToReact);
        this.processIf = new ArrayList<>();
    }
    
    /**
     * Sets the action to run when the command triggers, replacing the previous one, and returns this command.
     */
    public BindingCommandGroup<TInputEvent, BindGroup> withAction(BiConsumer<TInputEvent, BindGroup> onCommand) {
        this.onCommand = onCommand;
        return this;
    }
    
    /**
     * Makes the command trigger only when the previous condition was met before the last input event and the next
     * condition is met after it, each combined over the bindings as its group reaction says; returns this command. The
     * previous condition is checked with what was held before and after the event swapped, so {@code ON_GAIN} there
     * means that the event lost the combination.
     */
    public BindingCommandGroup<TInputEvent, BindGroup> reactingOn(@NotNull Binding.MeetCondition previousMeetCondition, @NotNull GroupReaction previousGroupReaction, @NotNull Binding.MeetCondition nextMeetCondition, @NotNull GroupReaction nextGroupReaction) {
        this.previousMeetCondition = previousMeetCondition;
        this.previousGroupReaction = previousGroupReaction;
        this.meetCondition = nextMeetCondition;
        this.groupReaction = nextGroupReaction;
        return this;
    }
    
    /**
     * Adds a condition on the event and the bindings, and returns this command. When it has conditions, the command
     * triggers only if at least one of them is true.
     */
    public BindingCommandGroup<TInputEvent, BindGroup> processIf(BiPredicate<TInputEvent, BindGroup> condition) {
        this.processIf.add(condition);
        return this;
    }
    
    /**
     * Returns whether the bindings meet the conditions of this command for the last input event; it does not look at
     * the conditions added with {@link #processIf}.
     */
    public boolean isTriggered() {
        if (this.previousMeetCondition != null && this.previousGroupReaction != null) {
            boolean pastTriggered = isTriggeredBy(this.previousGroupReaction, this.previousMeetCondition, false);
            if (!pastTriggered) {
                return false;
            }
        }
        return isTriggeredBy(this.groupReaction, this.meetCondition, true);
    }
    
    private boolean isTriggeredBy(@NotNull GroupReaction reactionGroup, @NotNull Binding.MeetCondition meetCondition, boolean directionIsForward) {
        return switch (this.bindings) {
            case Binding binding -> switch (reactionGroup) {
                case ALL, ANY -> binding.isMet(meetCondition, directionIsForward);
                case NONE -> !binding.isMet(meetCondition, directionIsForward);
            };
            case BindingGroup.BindingList bindingList -> switch (reactionGroup) {
                case ALL -> bindingList.stream().allMatch(binding -> binding.isMet(meetCondition, directionIsForward));
                case ANY -> bindingList.stream().anyMatch(binding -> binding.isMet(meetCondition, directionIsForward));
                case NONE ->
                        bindingList.stream().noneMatch(binding -> binding.isMet(meetCondition, directionIsForward));
            };
        };
    }
    
    boolean allowsProcessing(InputEvent inputEvent) {
        if (this.processIf.isEmpty()) {
            return true;
        }
        TInputEvent tInputEvent = this.inputKind.cast(inputEvent);
        return this.processIf.stream().anyMatch(condition -> condition.test(tInputEvent, this.bindings));
    }
    
    void triggerAction(InputEvent inputEvent) {
        this.onCommand.accept(this.inputKind.cast(inputEvent), this.bindings);
    }
    
    
}
