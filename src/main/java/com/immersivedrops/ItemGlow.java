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
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.props.PropPath;
import com.immersivedrops.kit.props.PropPose;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * WHAT: The soft light round a floating item.
 * FUNCTION: It reads the item's own path, so it's always where the item is, and paints one soft glow there.
 * WHY: It lifts the item off the background. The game draws the item under the overlay, so the glow lies over it and
 * has to stay faint.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class ItemGlow extends Light
{
	/** How far the glow reaches. */
	static final double GLOW_SIZE = 42;
	/** How strong it is: faint enough to see the item through it. */
	static final double GLOW_STRENGTH = 0.28;
	/** How far above the item's foot its middle is. */
	static final double MIDDLE_HEIGHT = 18;
	/** How long it takes to fade in, and to fade out at the end, in seconds. */
	static final double FADE_SECONDS = 0.4;

	/** The item's own path. */
	private final PropPath path;
	/** Where the item is, filled in by its path every frame. */
	private final PropPose pose = new PropPose();
	/** Its colour, 0xRRGGBB. */
	private final int rgb;

	/**
	 * WHAT: Sets up the glow for one item.
	 * FUNCTION: Stores the item's path and the colour.
	 * WHY: Added together with the item, for the same time.
	 * PRE: path isn't null; life is above 0.
	 * POST: The glow is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException without a path, IllegalArgumentException when life isn't above 0.
	 */
	ItemGlow(PropPath path, double life, int rgb)
	{
		super(life);
		this.path = Checks.notNull(path, "path");
		this.rgb = rgb;
	}

	/**
	 * WHAT: Draws the glow.
	 * FUNCTION: Asks the path where the item is, then paints a soft light round its middle.
	 * WHY: Using the same path means the two can never drift apart.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The glow is painted, unless it's off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		path.at(age(), pose);
		double middle = pose.z + MIDDLE_HEIGHT;
		Point2D at = painter.project(pose.x, pose.y, middle);
		if (at == null)
		{
			return;
		}
		double strength = GLOW_STRENGTH * Motion.clamp(age() / FADE_SECONDS)
			* Motion.clamp((life() - age()) / FADE_SECONDS);
		double reach = GLOW_SIZE * painter.scaleAt(pose.x, pose.y, middle, at.getX(), at.getY());
		painter.soft(g, at.getX(), at.getY(), reach, rgb, strength);
	}
}
