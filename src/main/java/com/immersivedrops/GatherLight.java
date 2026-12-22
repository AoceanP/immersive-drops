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

/**
 * WHAT: A light that circles in towards the loot while a drop builds up.
 * FUNCTION: It starts on a circle round the middle and spirals inwards, faster and faster, rising a little on the way.
 * WHY: The build-up is what makes the burst feel earned: the light is pulled in before it's let go.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class GatherLight extends TrailedLight
{
	/** How big the light is. */
	static final double LIGHT_SIZE = 2.4;
	/** How wide its trail is. */
	static final double TRAIL_WIDTH = 1.5;
	/** How many spots its trail remembers. */
	static final int TRAIL_SPOTS = 11;
	/** How strong its trail is next to the light. */
	static final double TRAIL_STRENGTH = 0.8;
	/** It has faded in by this share of its life. */
	static final double FADE_IN_BY = 0.2;
	/** It starts to fade out at this share of its life, as it reaches the middle. */
	static final double FADE_OUT_FROM = 0.92;
	/** How far round it turns on the way in, in radians. */
	static final double SPIRAL_TURN = 3.4;
	/** How much it rises above a straight line half way in. */
	static final double RISE_HEIGHT = 18;
	/** How high the middle is that it ends at. */
	static final double END_HEIGHT = 14;

	/** The middle it's pulled to, east. */
	private final double middleX;
	/** The middle it's pulled to, north. */
	private final double middleY;
	/** Where on the circle it starts, in radians. */
	private final double startAngle;
	/** How far out it starts. */
	private final double startRadius;
	/** How high it starts. */
	private final double startHeight;

	/**
	 * WHAT: Sets up one light on its way in.
	 * FUNCTION: Stores the middle and where on the circle round it the light starts.
	 * WHY: HdCelebrations.gather() adds a ring of them.
	 * PRE: life is above 0.
	 * POST: The light is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when life isn't above 0.
	 */
	GatherLight(double middleX, double middleY, double startAngle, double startRadius, double startHeight, double life,
		int rgb)
	{
		super(life, rgb, LIGHT_SIZE, TRAIL_WIDTH, TRAIL_SPOTS, TRAIL_STRENGTH, FADE_IN_BY, FADE_OUT_FROM);
		this.middleX = middleX;
		this.middleY = middleY;
		this.startAngle = startAngle;
		this.startRadius = startRadius;
		this.startHeight = startHeight;
	}

	/**
	 * WHAT: Works out where it is on its way in.
	 * FUNCTION: The circle shrinks to nothing with easeIn(), so it speeds up as it gets close.
	 * WHY: Something being pulled in moves like that.
	 * PRE: age() is up to date.
	 * POST: x, y and z are set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void place()
	{
		double u = easeIn(progress());
		double radius = startRadius * (1 - u);
		double angle = startAngle + u * SPIRAL_TURN;
		x = middleX + Math.cos(angle) * radius;
		y = middleY + Math.sin(angle) * radius;
		z = Motion.lerp(startHeight, END_HEIGHT, u) + Math.sin(u * Math.PI) * RISE_HEIGHT;
	}
}
