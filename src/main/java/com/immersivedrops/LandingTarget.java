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
import com.immersivedrops.kit.paint.ParticlePainter;
import java.awt.Graphics2D;

/**
 * WHAT: The ring on the ground that closes in on where a comet will land.
 * FUNCTION: Two rings shrink to the loot and get brighter while a glow grows inside them.
 * WHY: It tells you where to look before the comet hits.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class LandingTarget extends Light
{
	/** How wide the ring is when the comet hits. */
	static final double END_RADIUS = 14;
	/** How strong the ring is at the start. */
	static final double START_STRENGTH = 0.3;
	/** How thick the ring is at the start, in pixels. */
	static final double START_LINE = 1.4;
	/** How much thicker it gets, in pixels. */
	static final double LINE_GROWTH = 1.2;
	/** The inner ring's size, as a share of the outer one. */
	static final double INNER_SIZE = 0.72;
	/** The inner ring's strength, as a share of the outer one. */
	static final double INNER_STRENGTH = 0.5;
	/** How much white is in the inner ring. */
	static final double INNER_WHITE = 0.5;
	/** The glow's reach, as a share of the ring's size at the start. */
	static final double GLOW_REACH = 46.0 / 130;
	/** How strong the glow gets. */
	static final double GLOW_STRENGTH = 0.5;

	/** Where the comet lands, east. */
	private final double x;
	/** Where the comet lands, north. */
	private final double y;
	/** How wide the ring is at the start. */
	private final double startRadius;
	/** Its colour, 0xRRGGBB. */
	private final int rgb;
	/** Knows whether Ground rings is on. */
	private final HdBits bits;

	/**
	 * WHAT: Sets up the ring for one comet.
	 * FUNCTION: Stores where the comet lands, how wide the ring starts and who knows about Ground rings.
	 * WHY: Every comet gets its own.
	 * PRE: life is above 0; bits isn't null.
	 * POST: The ring is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException without bits, IllegalArgumentException when life isn't above 0.
	 */
	LandingTarget(double x, double y, double startRadius, double life, int rgb, HdBits bits)
	{
		super(life);
		this.x = x;
		this.y = y;
		this.startRadius = startRadius;
		this.rgb = rgb;
		this.bits = Checks.notNull(bits, "bits");
	}

	/**
	 * WHAT: How wide the ring is right now.
	 * FUNCTION: From its start down to END_RADIUS, easing at both ends.
	 * WHY: Kept apart from the drawing so a test can check that it closes in.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: local units
	 * THROWS: Nothing.
	 */
	double radius()
	{
		return Motion.lerp(startRadius, END_RADIUS, Motion.smooth(progress()));
	}

	/**
	 * WHAT: Draws the glow and the rings.
	 * FUNCTION: The glow is always drawn; the two rings only when Ground rings is on.
	 * WHY: Ground rings turns off rings, not light.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The target is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		double u = progress();
		painter.groundGlow(g, x, y, 0, startRadius * GLOW_REACH, rgb, GLOW_STRENGTH * u);
		if (!bits.ringsShown())
		{
			return;
		}
		double strength = Motion.lerp(START_STRENGTH, 1, u);
		ParticlePainter base = painter.getBase();
		base.groundRing(g, x, y, 0, radius(), (float) (START_LINE + LINE_GROWTH * u), rgb, strength);
		base.groundRing(g, x, y, 0, radius() * INNER_SIZE, 1, Colours.blend(rgb, Colours.WHITE_RGB, INNER_WHITE),
			strength * INNER_STRENGTH);
	}
}
