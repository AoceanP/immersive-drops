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

import com.immersivedrops.kit.core.Motion;
import com.immersivedrops.kit.paint.HdPainter;
import java.awt.Graphics2D;

/**
 * WHAT: The ground warming up under the loot while a drop builds up.
 * FUNCTION: A soft glow that gets stronger until the burst, then goes out quickly.
 * WHY: The kit's glows swell and fade evenly. This one has to be at its brightest right as the drop bursts.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class BuildGlow extends Light
{
	/** How strong it gets. */
	static final double GLOW_STRENGTH = 0.55;
	/** How much faster than its life it reaches full strength. */
	static final double RISE_SPEED = 1.15;
	/** It starts to go out at this share of its life. */
	static final double FADE_OUT_FROM = 0.85;

	/** Where the loot is, east. */
	private final double x;
	/** Where the loot is, north. */
	private final double y;
	/** How far it reaches. */
	private final double radius;
	/** Its colour, 0xRRGGBB. */
	private final int rgb;

	/**
	 * WHAT: Sets up the glow.
	 * FUNCTION: Stores where it is, how far it reaches and its colour.
	 * WHY: Added at the start of every build-up.
	 * PRE: life is above 0.
	 * POST: The glow is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when life isn't above 0.
	 */
	BuildGlow(double x, double y, double radius, double life, int rgb)
	{
		super(life);
		this.x = x;
		this.y = y;
		this.radius = radius;
		this.rgb = rgb;
	}

	/**
	 * WHAT: Draws the glow on the ground.
	 * FUNCTION: Its strength rises with its age and drops at the end.
	 * WHY: It leads up to the burst.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The glow is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		double risen = Motion.smooth(progress() * RISE_SPEED);
		double left = 1 - Motion.smooth((progress() - FADE_OUT_FROM) / (1 - FADE_OUT_FROM));
		painter.groundGlow(g, x, y, 0, radius, rgb, GLOW_STRENGTH * risen * left);
	}
}
