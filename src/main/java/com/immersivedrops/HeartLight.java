/*
 * Copyright (c) 2026, AoceanP <https://github.com/AoceanP>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.immersivedrops;

import com.immersivedrops.kit.core.Checks;
import com.immersivedrops.kit.core.Motion;
import com.immersivedrops.kit.paint.Colours;
import com.immersivedrops.kit.paint.Fades;
import com.immersivedrops.kit.paint.HdPainter;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * WHAT: A shaded heart that pops up and floats away, for pets.
 * FUNCTION: It pops in a little too big, settles, then drifts and sways while it beats softly. It's drawn as one smooth
 * shape with light from the top left, a dark edge and a shine.
 * WHY: The original heart is two circles and a triangle in one colour. Pets deserve better.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HeartLight extends Light
{
	/** It has faded in by this share of its life. */
	static final double FADE_IN_BY = 0.08;
	/** It starts to fade out at this share of its life. */
	static final double FADE_OUT_FROM = 0.62;
	/** How long it takes to grow to its size, in seconds. */
	static final double GROW_SECONDS = 0.16;
	/** How long the pop lasts, in seconds. */
	static final double POP_SECONDS = 0.28;
	/** How much too big it gets in the pop. */
	static final double POP_EXTRA = 0.35;
	/** How much it beats. */
	static final double BEAT_SWING = 0.06;
	/** How fast it beats, in radians a second. */
	static final double BEAT_RATE = 7;
	/** How fast it sways, in radians a second. */
	static final double SWAY_RATE = 2.2;
	/** How far it tips as it sways, in radians. */
	static final double SWAY_TIP = 0.16;
	/** The soft light behind it, as a share of its size. */
	static final double HALO_SIZE = 2.6;
	/** How strong the soft light is. */
	static final double HALO_STRENGTH = 0.3;
	/** How much white is in its lit side. */
	static final double LIT_WHITE = 0.45;
	/** It has its own colour this share of the way from its lit side to its far side. */
	static final float OWN_COLOUR_AT = 0.45f;
	/** How dark its far side is, as a share of its colour. */
	static final double DARK_SHADE = 0.6;
	/** How dark its edge is, as a share of its colour. */
	static final double EDGE_SHADE = 0.5;
	/** How strong its edge is. */
	static final double EDGE_STRENGTH = 0.6;
	/** How thick its edge is, as a share of its size. */
	static final double EDGE_WIDTH = 0.08;
	/** The thinnest its edge gets, in pixels. */
	static final double MIN_EDGE = 0.6;
	/** How strong the shine is. */
	static final double SHINE_STRENGTH = 0.8;
	/** The heart at size 1, with its middle at 0, 0 and down as the positive way. */
	private static final Path2D HEART_SHAPE = heartShape();
	/** The shine at size 1: a small tilted oval at the top left. */
	private static final Path2D SHINE_SHAPE = shineShape();

	/** Where it starts, east. */
	private final double startX;
	/** Where it starts, north. */
	private final double startY;
	/** How high it starts. */
	private final double startZ;
	/** How fast it drifts out from the middle, in local units a second. */
	private final double speedOut;
	/** The way it drifts, in radians. */
	private final double heading;
	/** How fast it rises, in local units a second. */
	private final double speedUp;
	/** How quickly the air slows it down. 0 keeps its speed. */
	private final double drag;
	/** How big it is. */
	private final double size;
	/** How far it sways, in pixels. */
	private final double sway;
	/** How strong it is, 0 to 1. */
	private final double strength;
	/** Its colour, 0xRRGGBB. */
	private final int rgb;
	/** Where in its sway and beat it starts, in radians. */
	private final double phase;
	/** Its colours from the lit side to the far side, for a heart at size 1. */
	private final Paint shading;

	/**
	 * WHAT: Sets up one heart.
	 * FUNCTION: Stores where it starts, how it drifts and how it looks.
	 * WHY: The ring, the big heart and the ones on your pet all use this with their own numbers.
	 * PRE: life is above 0; drag and size are 0 or more.
	 * POST: The heart is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when a number is out of range.
	 */
	HeartLight(double startX, double startY, double startZ, double heading, double speedOut, double speedUp,
		double drag, double life, double size, double sway, double strength, int rgb, double phase)
	{
		super(life);
		this.startX = startX;
		this.startY = startY;
		this.startZ = startZ;
		this.heading = heading;
		this.speedOut = speedOut;
		this.speedUp = speedUp;
		this.drag = Checks.notNegative(drag, "drag");
		this.size = Checks.notNegative(size, "size");
		this.sway = sway;
		this.strength = strength;
		this.rgb = rgb;
		this.phase = phase;
		this.shading = shading(rgb);
	}

	/**
	 * WHAT: The colours of a heart from its lit side to its far side.
	 * FUNCTION: Pale at the top left, its own colour just before the middle and dark at the bottom right.
	 * WHY: Made once for each heart. Its own colour is in there, so a pink heart looks pink and not grey.
	 * PRE: rgb is 0xRRGGBB.
	 * POST: Nothing changes.
	 * RETURN: the paint for a heart at size 1
	 * THROWS: Nothing.
	 */
	private static Paint shading(int rgb)
	{
		// The light's direction comes straight from the drawing, so it stays as numbers.
		Color lit = Colours.colour(Colours.blend(rgb, Colours.WHITE_RGB, LIT_WHITE), 1);
		Color dark = Colours.colour(Colours.shade(rgb, DARK_SHADE), 1);
		float[] stops =
		{
			0, OWN_COLOUR_AT, 1
		};
		Color[] colours =
		{
			lit, Colours.colour(rgb, 1), dark
		};
		return new LinearGradientPaint(-0.5f, -1, 0.4f, 1, stops, colours);
	}

	/**
	 * WHAT: The outline of a heart.
	 * FUNCTION: Four curves: down the left side, over both bumps and back to the point.
	 * WHY: Made once and stretched to size for every heart.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the outline at size 1
	 * THROWS: Nothing.
	 */
	private static Path2D heartShape()
	{
		// The curves' points come straight from the drawing, so they stay as numbers.
		Path2D shape = new Path2D.Double();
		shape.moveTo(0, 1.15);
		shape.curveTo(-0.5, 0.7, -1.2, 0.15, -1.1, -0.4);
		shape.curveTo(-1, -1.05, -0.22, -1.05, 0, -0.42);
		shape.curveTo(0.22, -1.05, 1, -1.05, 1.1, -0.4);
		shape.curveTo(1.2, 0.15, 0.5, 0.7, 0, 1.15);
		shape.closePath();
		return shape;
	}

	/**
	 * WHAT: The outline of the shine on a heart.
	 * FUNCTION: A small oval, tipped and moved to the top left.
	 * WHY: Made once and stretched to size for every heart.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the outline at size 1
	 * THROWS: Nothing.
	 */
	private static Path2D shineShape()
	{
		// The oval's place and size come straight from the drawing, so they stay as numbers.
		AffineTransform placed = AffineTransform.getTranslateInstance(-0.55, -0.42);
		placed.rotate(-0.6);
		return new Path2D.Double(new Ellipse2D.Double(-0.24, -0.15, 0.48, 0.3), placed);
	}

	/**
	 * WHAT: How far something has drifted by now.
	 * FUNCTION: Its speed times its age, less what the air took away when there is drag.
	 * WHY: Worked out straight from the age, so it's the same at any frame rate.
	 * PRE: speed is in local units a second.
	 * POST: Nothing changes.
	 * RETURN: local units
	 * THROWS: Nothing.
	 */
	private double drifted(double speed)
	{
		return drag > 0 ? speed * (1 - Math.exp(-drag * age())) / drag : speed * age();
	}

	/**
	 * WHAT: Draws the heart.
	 * FUNCTION: Finds it on screen, works out its size and tilt, then paints the soft light, the shape, its edge and
	 * the shine. The graphics state is put back at the end.
	 * WHY: The shape is drawn at size 1 and stretched, so hearts of every size look the same.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The heart is painted, unless it's off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		double out = drifted(speedOut);
		double x = startX + Math.cos(heading) * out;
		double y = startY + Math.sin(heading) * out;
		double z = startZ + drifted(speedUp);
		Point2D at = painter.project(x, y, z);
		double shown = Motion.clamp(Fades.fade(progress(), FADE_IN_BY, FADE_OUT_FROM) * strength);
		double pop = age() < POP_SECONDS ? 1 + POP_EXTRA * Math.sin(age() / POP_SECONDS * Math.PI) : 1;
		double beat = 1 + BEAT_SWING * Math.sin(age() * BEAT_RATE + phase);
		double grown = Motion.smooth(age() / GROW_SECONDS);
		if (at == null || !(shown > 0) || !(grown > 0) || !(size > 0))
		{
			return;
		}
		double pixels = size * painter.scaleAt(x, y, z, at.getX(), at.getY()) * grown * pop * beat;
		double screenX = at.getX() + Math.sin(age() * SWAY_RATE + phase) * sway;
		painter.soft(g, screenX, at.getY(), pixels * HALO_SIZE, rgb, shown * HALO_STRENGTH);
		AffineTransform transform = g.getTransform();
		Composite composite = g.getComposite();
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		g.translate(screenX, at.getY());
		g.rotate(Math.cos(age() * SWAY_RATE + phase) * SWAY_TIP);
		g.scale(pixels, pixels);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) shown));
		g.setPaint(shading);
		g.fill(HEART_SHAPE);
		g.setStroke(new BasicStroke((float) Math.max(MIN_EDGE / pixels, EDGE_WIDTH)));
		g.setColor(Colours.colour(Colours.shade(rgb, EDGE_SHADE), EDGE_STRENGTH));
		g.draw(HEART_SHAPE);
		g.setColor(Colours.colour(Colours.WHITE_RGB, SHINE_STRENGTH));
		g.fill(SHINE_SHAPE);
		g.setTransform(transform);
		g.setComposite(composite);
		g.setPaint(paint);
		g.setStroke(stroke);
	}
}
