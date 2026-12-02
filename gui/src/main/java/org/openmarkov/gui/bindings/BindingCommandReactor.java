package org.openmarkov.gui.bindings;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.logging.OpenMarkovLogger;
import org.openmarkov.java.initialization.Lazy;

import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Object that passes the key and mouse events of the components it listens to on to a list of binding commands, and
 * runs the action of each command that an event triggers.
 */
public class BindingCommandReactor {
    
    private final List<BindingCommandGroup<?, ?>> bindingCommandGroups;
    
    public BindingCommandReactor(BindingCommandGroup<?, ?>... commands) {
        this.bindingCommandGroups = Collections.unmodifiableList(Arrays.asList(commands));
    }
    
    /**
     * Runs, in the order of the list, the action of each command that reacts to the kind of {@code inputEvent},
     * accepts its class, is triggered and passes its conditions. After the action of a blocking command, the commands
     * after it are not tried. Events whose class is not exactly {@code KeyEvent}, {@code MouseEvent} or
     * {@code MouseWheelEvent} are ignored.
     */
    public void process(@NotNull InputEvent inputEvent) {
        var event = BindingCommandGroup.OnEvent.of(inputEvent);
        if (event == null) {
            return;
        }
        if (!event.isMovement()) {
            OpenMarkovLogger.LOGGER.debug("Processing event " + event);
        }
        for (var command : this.bindingCommandGroups) {
            if (!command.eventsToReact.contains(event)) {
                continue;
            }
            boolean isInputInstance = command.inputKind.isInstance(inputEvent);
            boolean isTriggered = command.isTriggered();
            boolean triggered = isInputInstance && isTriggered && command.allowsProcessing(inputEvent);
            if (triggered) {
                OpenMarkovLogger.LOGGER.debug("Triggering command " + command.bindings.name());
                command.triggerAction(inputEvent);
                if (command.isBlocker) {
                    OpenMarkovLogger.LOGGER.debug("Command " + command.bindings.name() + " has cancelled the follow-up execution of other commands");
                    break;
                }
            }
        }
        if (!event.isMovement()) {
            OpenMarkovLogger.LOGGER.debug("Finished processing event ");
        }
    }
    
    /** Listener that passes every mouse, mouse motion and mouse wheel event to {@link #process(InputEvent)}. */
    public final Lazy<MouseAdapter> mouseAdapter = new Lazy<>(() -> new MouseAdapter() {
        @Override public void mouseClicked(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mousePressed(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mouseReleased(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mouseEntered(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mouseExited(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mouseWheelMoved(MouseWheelEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mouseDragged(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void mouseMoved(MouseEvent e) {
            BindingCommandReactor.this.process(e);
        }
    });
    /** Listener that passes every key event to {@link #process(InputEvent)}. */
    public final Lazy<KeyListener> keyListener = new Lazy<>(() -> new KeyListener() {
        
        @Override public void keyTyped(KeyEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void keyPressed(KeyEvent e) {
            BindingCommandReactor.this.process(e);
        }
        
        @Override public void keyReleased(KeyEvent e) {
            BindingCommandReactor.this.process(e);
        }
    });
    
    /**
     * Makes {@code component} pass its key, mouse, mouse motion and mouse wheel events to this reactor. Calling it
     * again for the same component does not add the listeners twice.
     */
    public void addListenersTo(Component component) {
        component.removeKeyListener(this.keyListener.get());
        component.removeMouseListener(this.mouseAdapter.get());
        component.removeMouseMotionListener(this.mouseAdapter.get());
        component.removeMouseWheelListener(this.mouseAdapter.get());
        
        component.addKeyListener(this.keyListener.get());
        component.addMouseListener(this.mouseAdapter.get());
        component.addMouseMotionListener(this.mouseAdapter.get());
        component.addMouseWheelListener(this.mouseAdapter.get());
    }
    
}
