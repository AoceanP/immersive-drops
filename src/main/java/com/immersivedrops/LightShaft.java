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
import com.immersivedrops.kit.paint.HdPainter;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * WHAT: The beam on the loot: one smooth shaft of light with a bright middle.
 * FUNCTION: It shoots up, flares, then settles to a calmer strength and fades out. It's four stretched glows on top of
 * each other, from wide and coloured to narrow and pale, with a pool of light on the ground.
 * WHY: A stack of round glows looks like a string of beads. And it dims after the flare so you can see the item in it.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class LightShaft extends Light
{
	/** How long it takes to shoot up, in seconds. */
	static final double GROW_SECONDS = 0.45;
	/** The flare starts to settle after this many seconds. */
	static final double SETTLE_FROM = 0.35;
	/** How long settling takes, in seconds. */
	static final double SETTLE_SECONDS = 0.7;
	/** The shaft starts to fade out at this share of its life. */
	static final double FADE_OUT_FROM = 0.6;
	/** How strong it is without the shimmer. */
	static final double SHIMMER_BASE = 0.94;
	/** How much the shimmer adds or takes away. */
	static final double SHIMMER_SWING = 0.06;
	/** How fast it shimmers, in radians a second. */
	static final double SHIMMER_RATE = 4;
	/**
	 * The four glows, widest first. For each: how far up its middle sits (a share of the height), half its length (a
	 * share of the height), half its width (a share of the beam's), how white it is, and its strength.
	 */
	private static final double[][] GLOW_LAYERS =
	{
		{
			0.5, 0.62, 2.3, 0, 0.42
		},
		{
			0.42, 0.56, 1.25, 0, 0.75
		},
		{
			0.34, 0.46, 0.55, 0.7, 0.8
		},
		{
			0.12, 0.2, 0.95, 0.7, 0.45
		},
	};
	/** In GLOW_LAYERS: how far up the middle sits. */
	private static final int LAYER_MIDDLE = 0;
	/** In GLOW_LAYERS: half the length. */
	private static final int LAYER_LENGTH = 1;
	/** In GLOW_LAYERS: half the width. */
	private static final int LAYER_WIDTH = 2;
	/** In GLOW_LAYERS: how white it is. */
	private static final int LAYER_WHITE = 3;
	/** In GLOW_LAYERS: its strength. */
	private static final int LAYER_STRENGTH = 4;
	/** The pool of light on the ground, as a share of the beam's width. */
	static final double POOL_RADIUS = 3.2;
	/** How strong the pool of light is. */
	static final double POOL_STRENGTH = 0.5;
	/** The pool has faded in after this many seconds. */
	static final double POOL_FADE_IN = 0.3;
	/** The pool starts to fade out at this share of the beam's life. */
	static final double POOL_FADE_FROM = 0.55;

	/** Where the loot is, east. */
	private final double x;
	/** Where the loot is, north. */
	private final double y;
	/** Half its width, in local units. */
	private final double width;
	/** How high it reaches, in local units. */
	private final double height;
	/** How strong it is once it has settled, 0 to 1. */
	private final double calm;
	/** Its colour, 0xRRGGBB. */
	private final int rgb;

	/**
	 * WHAT: Sets up a beam.
	 * FUNCTION: Stores where it stands and how big and strong it is.
	 * WHY: Better drops get a taller, wider beam that lasts longer.
	 * PRE: life, width and height are above 0.
	 * POST: The beam is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when life, width or height isn't above 0.
	 */
	LightShaft(double x, double y, double width, double height, double calm, double life, int rgb)
	{
		super(life);
		this.x = x;
		this.y = y;
		this.width = Checks.above(width, 0, "width");
		this.height = Checks.above(height, 0, "height");
		this.calm = calm;
		this.rgb = rgb;
	}

	/**
	 * WHAT: How strong the beam is right now.
	 * FUNCTION: Full strength during the flare, settling to calm, fading out at the end, with a slight shimmer.
	 * WHY: Kept apart from the drawing so a test can check that it really dims for the item.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	double strength()
	{
		double settled = Motion.lerp(1, calm, Motion.smooth((age() - SETTLE_FROM) / SETTLE_SECONDS));
		double left = 1 - Motion.smooth((progress() - FADE_OUT_FROM) / (1 - FADE_OUT_FROM));
		return settled * left * (SHIMMER_BASE + SHIMMER_SWING * Math.sin(age() * SHIMMER_RATE));
	}

	/**
	 * WHAT: Draws the pool of light at its foot.
	 * FUNCTION: One soft glow on the ground, faded in and out.
	 * WHY: It ties the beam to the ground.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The pool is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		double left = 1 - Motion.smooth((progress() - POOL_FADE_FROM) / (1 - POOL_FADE_FROM));
		double strength = POOL_STRENGTH * left * Motion.smooth(age() / POOL_FADE_IN);
		painter.groundGlow(g, x, y, 0, width * POOL_RADIUS, rgb, strength);
	}

	/**
	 * WHAT: Draws the shaft.
	 * FUNCTION: Finds its foot and its top on screen, then paints the four glows along the line between them.
	 * WHY: Working from the two ends keeps it upright from every side of the camera.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The shaft is painted, unless an end is off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D foot = painter.project(x, y, 0);
		Point2D top = painter.project(x, y, height * Motion.easeOut(age() / GROW_SECONDS));
		double strength = strength();
		if (foot == null || top == null || !(strength > 0))
		{
			return;
		}
		double across = top.getX() - foot.getX();
		double up = foot.getY() - top.getY();
		double length = Math.hypot(across, up);
		double lean = Math.atan2(across, up);
		double wide = painter.getBase().pixels(x, y, 0, foot.getX(), foot.getY(), width);
		for (double[] layer : GLOW_LAYERS)
		{
			double middle = layer[LAYER_MIDDLE];
			painter.stretched(g, Motion.lerp(foot.getX(), top.getX(), middle), Motion.lerp(foot.getY(), top.getY(),
				middle), wide * layer[LAYER_WIDTH], length * layer[LAYER_LENGTH], lean, Colours.blend(rgb,
				Colours.WHITE_RGB, layer[LAYER_WHITE]), strength * layer[LAYER_STRENGTH], false);
		}
	}
}
