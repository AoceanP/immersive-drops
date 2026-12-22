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
import com.immersivedrops.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * WHAT: A comet falling onto the loot: one bright head with a long tail, shedding embers.
 * FUNCTION: It falls faster and faster along a slightly bent path. Its tail is three ribbons on top of each other, from
 * wide and faint to narrow and nearly white.
 * WHY: It has to look like one thing falling out of the sky, not a row of glows.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class CometLight extends TrailedLight
{
	/** How high it starts. */
	static final double START_HEIGHT = 470;
	/** How far to the side of the loot it starts. */
	static final double START_DISTANCE = 300;
	/** How high it is when it hits. */
	static final double END_HEIGHT = 8;
	/** How far its path bends to the side half way. */
	static final double PATH_BEND = 60;
	/** How many spots its tail remembers. */
	static final int TAIL_SPOTS = 26;
	/** It has faded in after this many seconds. */
	static final double FADE_IN_SECONDS = 0.12;
	/** The outer tail's width, as a share of the head's size. */
	static final double OUTER_TAIL_WIDTH = 1.7;
	/** The outer tail's strength. */
	static final double OUTER_TAIL_STRENGTH = 0.22;
	/** The middle tail's width, as a share of the head's size. */
	static final double MIDDLE_TAIL_WIDTH = 0.8;
	/** The middle tail's strength. */
	static final double MIDDLE_TAIL_STRENGTH = 0.6;
	/** How much white is in the middle tail. */
	static final double MIDDLE_TAIL_WHITE = 0.25;
	/** The bright core's width, as a share of the head's size. */
	static final double CORE_WIDTH = 0.35;
	/** The bright core's strength. */
	static final double CORE_STRENGTH = 0.95;
	/** How much white is in the bright core. */
	static final double CORE_WHITE = 0.85;
	/** The soft light round the head, as a share of the head's size. */
	static final double HEAD_GLOW_SIZE = 2.6;
	/** How strong the soft light round the head is. */
	static final double HEAD_GLOW_STRENGTH = 0.45;
	/** How many embers it sheds a second. */
	static final double EMBER_RATE = 45;

	/** Where it has been lately, for the bright core: half as long as the tail. */
	private final PathMemory corePath = new PathMemory(TAIL_SPOTS / 2);
	/** For the embers. */
	private final HdBits bits;
	/** Where it lands, east. */
	private final double landX;
	/** Where it lands, north. */
	private final double landY;
	/** The side it comes from, in radians. */
	private final double side;
	/** Parts of an ember still owed, so the rate is right at any frame rate. */
	private double embersOwed;

	/**
	 * WHAT: Sets up one comet.
	 * FUNCTION: Stores where it lands and which side it comes from.
	 * WHY: Each comet of a drop comes from its own side.
	 * PRE: bits isn't null; life is above 0.
	 * POST: The comet is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException without bits, IllegalArgumentException when life or size is out of range.
	 */
	CometLight(HdBits bits, double landX, double landY, double side, double life, double size, int rgb)
	{
		super(life, rgb, size, size, TAIL_SPOTS, 1, 1, 1);
		this.bits = Checks.notNull(bits, "bits");
		this.landX = landX;
		this.landY = landY;
		this.side = side;
	}

	/**
	 * WHAT: Works out how far it has fallen.
	 * FUNCTION: easeIn() from its start to the loot, pushed sideways most when it's half way.
	 * WHY: The bend and the speeding up make the fall look natural.
	 * PRE: age() is up to date.
	 * POST: x, y and z are set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void place()
	{
		double u = easeIn(progress());
		double bend = Math.sin(u * Math.PI) * PATH_BEND;
		x = landX + Math.cos(side) * START_DISTANCE * (1 - u) - Math.sin(side) * bend;
		y = landY + Math.sin(side) * START_DISTANCE * (1 - u) + Math.cos(side) * bend;
		z = Motion.lerp(START_HEIGHT, END_HEIGHT, u);
	}

	/**
	 * WHAT: Moves the comet on and sheds embers behind it.
	 * FUNCTION: After the normal move, it notes the core's path and adds EMBER_RATE embers a second where it is now.
	 * WHY: The embers drift on after the comet has passed.
	 * PRE: age() is up to date.
	 * POST: The comet is at its new spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void move(double dt)
	{
		super.move(dt);
		corePath.record(x, y, z, age());
		for (embersOwed += dt * EMBER_RATE; embersOwed >= 1; embersOwed--)
		{
			bits.ember(x, y, z, rgb);
		}
	}

	/**
	 * WHAT: Draws the tail and the head.
	 * FUNCTION: Two ribbons along the whole path, a bright one along the last half, then a soft light and the head.
	 * WHY: A comet needs more than the plain trail other lights have.
	 * PRE: move() ran at least once.
	 * POST: The comet is painted, unless it's off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = painter.project(x, y, z);
		if (at == null)
		{
			return;
		}
		double headX = at.getX();
		double headY = at.getY();
		double strength = Motion.clamp(age() / FADE_IN_SECONDS);
		double wide = size * painter.scaleAt(x, y, z, headX, headY);
		painter.pathRibbon(g, path, headX, headY, wide * OUTER_TAIL_WIDTH, rgb, OUTER_TAIL_STRENGTH * strength);
		painter.pathRibbon(g, path, headX, headY, wide * MIDDLE_TAIL_WIDTH,
			Colours.blend(rgb, Colours.WHITE_RGB, MIDDLE_TAIL_WHITE), MIDDLE_TAIL_STRENGTH * strength);
		painter.pathRibbon(g, corePath, headX, headY, wide * CORE_WIDTH,
			Colours.blend(rgb, Colours.WHITE_RGB, CORE_WHITE), CORE_STRENGTH * strength);
		painter.soft(g, headX, headY, wide * HEAD_GLOW_SIZE, rgb, HEAD_GLOW_STRENGTH * strength);
		painter.light(g, headX, headY, wide, rgb, strength);
	}
}
