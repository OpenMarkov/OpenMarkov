/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.graphic;

import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;

/**
 * This is an abstract class where common elements are defined. This elements
 * are used by visual objects such as nodes or links.
 *
 * @author jmendoza 1.0
 * @author jlgozalo 1.1
 * @version 1.2
 */
public abstract sealed class VisualElement permits InnerBox, VisualArrow, VisualNode, VisualState {

	/**
	 * Used to paint normal lines.
	 */
	protected static final BasicStroke NORMAL_STROKE = new BasicStroke(1.0f);

	/**
	 * Used to paint wide lines.
	 */
	protected static final BasicStroke WIDE_STROKE = new BasicStroke(2.0f);

	/**
	 * Used to paint normal dashed lines.
	 */
	protected static final BasicStroke NORMAL_DASHED_STROKE = new BasicStroke(1.0f, BasicStroke.CAP_BUTT,
			BasicStroke.JOIN_MITER, 10.0f, new float[] { 3.0f, 5.0f }, 0.0f);

	/**
	 * Used to paint wide dashed lines.
	 */
	protected static final BasicStroke WIDE_DASHED_STROKE = new BasicStroke(2.0f, BasicStroke.CAP_BUTT,
			BasicStroke.JOIN_MITER, 10.0f, new float[] { 3.0f, 5.0f }, 0.0f);

	/**
	 * This variable determines if the element is selected.
	 */
	private boolean selected = false;

	/**
	 * This variable determines if the element is visible.
	 */
	private boolean visible = true;

	/**
	 * Returns if the element is selected of the screen.
	 *
	 * @return selection state of the element.
	 */
	public boolean isSelected() {

		return selected;
	}

	/**
	 * Sets the selection state of the element.
	 *
	 * @param value new selection state of the element.
	 */
	public void setSelected(boolean value) {

		selected = value;
	}

	/**
	 * Returns if the element is visible.
	 */
	public boolean isVisible() {
		return visible;
	}

	/**
	 * Sets the visibility of the element.
	 */
	public void setVisible(boolean visible) {
		this.visible = visible;
	}

	/**
	 * Determines if the point is inside the shape. Once the element has been painted, the bounds where it
	 * was painted are used instead of its shape; for nodes and states, the point is first moved by the
	 * scroll position of the panel.
	 *
	 * @param point              point to check.
	 * @param networkEditorPanel panel where the element is painted.
	 *
	 * @return true if the point is inside the shape; otherwise, false.
	 */
	public boolean pointIsInsideShape(Point2D.Double point, NetworkEditorPanel networkEditorPanel) {
		Shape shape = this.drawnBounds == null ? getShape((Graphics2D) networkEditorPanel.getGraphics()) : this.drawnBounds;
		double x = point.x;
		double y = point.y;
        int verticalScroll = networkEditorPanel.getScrollPanel().getVerticalScrollBar().getValue();
        int horizontalScroll = networkEditorPanel.getScrollPanel().getHorizontalScrollBar().getValue();
        int outZoomedVerticalScroll = (int) (verticalScroll / networkEditorPanel.getZoom());
        int outZoomedHorizontalScroll = (int) (horizontalScroll / networkEditorPanel.getZoom());
		//Nodes are offset
        if (this instanceof VisualNode) {
            y -= verticalScroll;
            x -= horizontalScroll;
        }
        if (this instanceof VisualState) {
            y -= outZoomedVerticalScroll;
            x -= outZoomedHorizontalScroll;
		}
		boolean res = shape != null && shape.contains(new java.awt.geom.Point2D.Double(x, y));
		return res;
    }
	
	/**
     * Returns the text shortened to fit in {@code maxWidth}: when it does not fit, its beginning is
     * followed by "..." and its last {@code endingLength} characters, and the beginning is cut until the
     * whole fits. Also sets {@code font} as the font of {@code g}.
	 *
     * @param text         original text that should be adjusted.
     * @param maxWidth     maximum space that should be occupied by the text.
     * @param endingLength number of characters of the end of the text that should be shown.
     * @param font         the Font in which the text must be written.
     * @param g            graphics object where to paint the text.
     * @return the text, shortened if it does not fit.
	 */
    protected static String adjustText(String text, double maxWidth, int endingLength, Font font, Graphics2D g) {
		g.setFont(font);
		FontMetrics fontMeter = new JPanel().getFontMetrics(font);
        String endText;
		int textLenght = text.length();
		if ((fontMeter.getStringBounds(text, g).getWidth()) >= maxWidth) {
			endText = "..." + text.substring(textLenght - endingLength, textLenght);
			text = text + endText;
			while ((fontMeter.getStringBounds(text, g).getWidth()) >= maxWidth && textLenght > 0) {
				textLenght--;
				text = text.substring(0, textLenght) + endText;
			}
		}
		return text;
	}
	
	/**
	 * Returns the shape of the element.
	 *
	 * @param g graphic object where the shape can be painted.
	 * @return shape of the element.
	 */
	public abstract Shape getShape(Graphics2D g);

	/**
	 * Paints the visual element into the graphics object.
	 *
	 * @param g graphics object where to paint the element.
	 */
	public abstract void paint(Graphics2D g);
	
	/**
	 * Returns the point where the segment cuts with the border of the visual element. This base
	 * implementation returns the point (0, 0).
	 *
	 * @param segment segment that cuts the border of the element.
	 * @param g       graphic object where the element can be painted.
	 * @return the point where the segments cuts the border or null if it
	 * doesn't.
	 */
	public Point2D.Double getCutPoint(Segment segment, Graphics2D g) {
		return new Point2D.Double();
	}

	/**
	 * Returns null; {@link VisualNode} overrides it.
	 */
	public Point2D.Double getCenter() {
		return null;
	}

	/**
	 * Returns null; {@link VisualNode} overrides it.
	 */
	public Point2D.Double getPosition() {
		return null;
	}
	
	/**
	 * Bounds of the element the last time it was painted, or null if it has not been painted yet.
	 */
	protected Rectangle2D drawnBounds;
	
	/**
	 * Returns the bounds moved by the translation of {@code g}. For a {@link VisualState}, the translation
	 * is first divided by the zoom of the panel.
	 */
	protected Rectangle2D boundsWithTranslate(Rectangle2D bounds2D, Graphics2D g) {
		double x = g.getTransform().getTranslateX();
		double y = g.getTransform().getTranslateY();
		if (this instanceof VisualState visualState) {
			NetworkEditorPanel networkEditorPanel = visualState.getVisualNode().getVisualNetwork().networkEditorPanel();
			if (networkEditorPanel != null) {
				x /= networkEditorPanel.getZoom();
				y /= networkEditorPanel.getZoom();
			}
		}
        Rectangle2D rectangle2D = VisualElement.boundsAddingXandY(bounds2D, x, y);
        return rectangle2D;
    }
	
	protected static Rectangle2D boundsAddingXandY(Rectangle2D bounds2D, double plusX,  double plusY) {
		return switch (bounds2D){
			case Rectangle2D.Float floatRect ->
					new Rectangle2D.Float((float) (floatRect.x+plusX), (float) (floatRect.y+plusY), floatRect.width, floatRect.height);
			case Rectangle2D.Double doubleRect ->
					new Rectangle2D.Double(doubleRect.x+plusX, doubleRect.y+plusY, doubleRect.width, doubleRect.height);
			default -> new Rectangle2D.Double(bounds2D.getX()+plusX, bounds2D.getY()+plusY, bounds2D.getWidth(), bounds2D.getHeight());
		};
	}
}
