package org.openmarkov.gui.component;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.MouseAdapter;
import java.awt.image.BufferedImage;

/**
 * Glass pane that covers a frame with a still image of its content and catches the mouse, so that while it is shown
 * the frame looks frozen and does not respond to clicks.
 */
public class FrameMirror extends JComponent {
    
    private final JFrame frameToHide;
    private BufferedImage imageOfTheFrame;
    private Point contentPaneLocation; // Location of the frame's content pane in this component.
    private int freezingCount;
    
    public FrameMirror(JFrame targetFrame) {
        this.frameToHide = targetFrame;
        addMouseListener(new MouseAdapter() {
        });
        addKeyListener(new KeyAdapter() {
        });
    }
    
    /**
     * Takes an image of the content of the frame and shows it over the frame. If the frame is already frozen, only
     * counts the call.
     */
    public void freeze() {
        //We don't re-freeze the frame if it is already frozen.
        if (this.freezingCount > 0) {
            this.freezingCount++;
            return;
        }
        this.freezingCount++;
        this.frameToHide.setGlassPane(this);
        this.captureFrameContent();
        this.setVisible(true);
    }
    
    /**
     * Hides the image so that the frame responds again; does nothing if the frame is not frozen.
     */
    public void unfreeze() {
        if (this.freezingCount <= 0) {
            return;
        }
        this.freezingCount--;
        this.setVisible(false);
    }
    
    
    //Prevents other mouse inputs.
    @Override
    public boolean contains(int x, int y) {
        return true;
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        g.drawImage(this.imageOfTheFrame, this.contentPaneLocation.x, this.contentPaneLocation.y, this);
    }
    
    
    /**
     * Takes a new image of the content pane of the frame; does nothing while the content pane has no size.
     */
    public void captureFrameContent() {
        Component contentPane = frameToHide.getContentPane();
        int width = contentPane.getWidth();
        int height = contentPane.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        // Creates an image of the current frame's content.
        imageOfTheFrame = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        contentPane.printAll(imageOfTheFrame.createGraphics());
        
        contentPaneLocation = SwingUtilities.convertPoint(contentPane, 0, 0, this);
    }
    
}