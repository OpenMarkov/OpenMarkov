/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.graphic;

import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.gui.configuration.GUIColors;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;

/**
 * The rectangle the user drags to select several nodes and links at once. It is
 * painted with a dashed line.
 *
 * @author jmendoza
 * @version 1.0
 */
public class SelectionRectangle {

	/**
	 * Used to paint dashed lines.
	 */
	private static final BasicStroke DASHED_STROKE = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
			10.0f, new float[] { 3.0f }, 0.0f);
    
    /**
	 * Shape of the selection. The dimensions of the shape can't be negative.
	 * This shape is only used in 'paint' and in the methods that check what it contains.
	 */
	private Rectangle2D.Double rectangleSelection = new Rectangle2D.Double(0, 0, 0, 0);

	/**
	 * X-coordinate of the rectangle selection.
	 */
	private double x = 0;

	/**
	 * Y-coordinate of the rectangle selection.
	 */
	private double y = 0;

	/**
	 * Width of the rectangle selection.
	 */
	private double w = 0;

	/**
	 * Height of the rectangle selection.
	 */
	private double h = 0;

	/**
	 * Recalculates the dimensions of the selection rectangle because the width
	 * and/or the heigth can't be negative. If any of them are negative, the
	 * point must be recalculated and they must became positive.
	 *
	 * @param dimensions object that contains the dimensions.
	 * @return the new dimensions of the rectangle.
	 */
	private static double[] calculatePositiveDimensions(double[] dimensions) {

		if (dimensions[2] < 0) {
			dimensions[0] += dimensions[2];
			dimensions[2] = -dimensions[2];
		}
		if (dimensions[3] < 0) {
			dimensions[1] += dimensions[3];
			dimensions[3] = -dimensions[3];
		}

		return dimensions;

	}

	/**
	 * initialises a new selection.
	 *
	 * @param start the corner where the selection starts; the opposite corner is at
	 *              {@code start} plus the width and the height.
	 * @param newW  the width of the selection rectangle, negative to the left.
	 * @param newH  the height of the selection rectangle, negative upwards.
	 */
	public void initSelection(Point2D.Double start, double newW, double newH) {

		double[] dimensions = { start.getX(), start.getY(), newW, newH };

		x = start.getX();
		y = start.getY();
		w = newW;
		h = newH;
		dimensions = calculatePositiveDimensions(dimensions);
		rectangleSelection = new Rectangle2D.Double(dimensions[0], dimensions[1], dimensions[2], dimensions[3]);

	}

	/**
	 * This method makes selection square to have dimensions of 0.
	 */
	public void clearSelectionSquare() {

		setSize(0, 0);

	}

	/**
	 * Returns the width of the rectangle selection, negative when it extends to the
	 * left of its starting corner.
	 *
	 * @return the width of the rectangle selection.
	 */
	public double getWidth() {

		return w;

	}

	/**
	 * Returns the height of the rectangle selection, negative when it extends above
	 * its starting corner.
	 *
	 * @return the height of the rectangle selection.
	 */
	public double getHeight() {

		return h;

	}

	/**
	 * Sets the width and height of the selection rectangle.
	 *
	 * @param newW the width of the selection rectangle.
	 * @param newH the height of the selection rectangle.
	 */
	public void setSize(double newW, double newH) {

		double[] dimensions = { x, y, newW, newH };

		w = newW;
		h = newH;
		calculatePositiveDimensions(dimensions);
		rectangleSelection.setRect(dimensions[0], dimensions[1], dimensions[2], dimensions[3]);

	}

	/**
	 * Paints the selection rectangle into the graphics object.
	 *
	 * @param g graphics object where paint the rectangle.
	 */
	public void paint(Graphics2D g) {

		double width = this.w;
		double height = this.h;
		g.setStroke(DASHED_STROKE);
        g.setPaint(GUIColors.Network.SELECTION_RECTANGLE.getColor());

		if (!(width == 0.0 && height == 0.0)) {
			g.draw(this.rectangleSelection);
		}

	}

	/**
	 * Tests if the bounds of the shape of the node are inside the boundary of the
	 * rectangle selection.
	 *
	 * @param visualNode node to be tested.
     * @param g          graphics where the node is painted.
     *
	 * @return true if the whole node is contained into the rectangle;
	 * otherwise, false.
	 */
    public boolean containsNode(VisualNode visualNode, Graphics2D g) {
		return containsShape(visualNode.getShape(g));
	}
	
	public boolean containsShape(Shape shape) {
		return rectangleSelection.contains(shape.getBounds2D());
	}
	
	/**
	 * Tests if the selection rectangle contains a certain rectangle.
	 *
	 * @return true if the whole ractangle is contained into the rectangle;
	 * otherwise, false.
	 */
	public boolean containsRectangle(double x, double y, double width, double height) {
		return rectangleSelection.contains(x, y) && rectangleSelection.contains(x + width, y + height);
	}
}
