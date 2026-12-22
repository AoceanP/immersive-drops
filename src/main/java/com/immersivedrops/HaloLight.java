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

/**
 * WHAT: A light that circles the item while it floats above the loot.
 * FUNCTION: It goes round at a steady speed on a tilted circle, bobbing a little.
 * WHY: It frames the item without covering it.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HaloLight extends TrailedLight
{
	/** How big the light is. */
	static final double LIGHT_SIZE = 2.6;
	/** How wide its trail is. */
	static final double TRAIL_WIDTH = 1.7;
	/** How many spots its trail remembers. */
	static final int TRAIL_SPOTS = 16;
	/** How strong its trail is next to the light. */
	static final double TRAIL_STRENGTH = 0.8;
	/** It has faded in by this share of its life. */
	static final double FADE_IN_BY = 0.12;
	/** It starts to fade out at this share of its life. */
	static final double FADE_OUT_FROM = 0.8;
	/** How fast it goes round, in radians a second. */
	static final double TURN_RATE = 3.6;
	/** How far from the item it goes round. */
	static final double CIRCLE_RADIUS = 48;
	/** How high the middle of the circle is. */
	static final double CIRCLE_HEIGHT = 142;
	/** How much higher one side of the circle is than its middle. */
	static final double TILT_HEIGHT = 15;
	/** How fast the whole circle bobs, in radians a second: the same as the item. */
	static final double BOB_RATE = 2.6;
	/** How far the whole circle bobs. */
	static final double BOB_HEIGHT = 5;

	/** The middle of the circle, east. */
	private final double middleX;
	/** The middle of the circle, north. */
	private final double middleY;
	/** Where on the circle it starts, in radians. */
	private final double startAngle;
	/** Which side of its circle is the high one, in radians. */
	private final double lean;

	/**
	 * WHAT: Sets up one light round the item.
	 * FUNCTION: Stores the middle, where it starts and how its circle leans.
	 * WHY: Two or four of them share the item, each on its own tilt.
	 * PRE: life is above 0.
	 * POST: The light is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when life isn't above 0.
	 */
	HaloLight(double middleX, double middleY, double startAngle, double lean, double life, int rgb)
	{
		super(life, rgb, LIGHT_SIZE, TRAIL_WIDTH, TRAIL_SPOTS, TRAIL_STRENGTH, FADE_IN_BY, FADE_OUT_FROM);
		this.middleX = middleX;
		this.middleY = middleY;
		this.startAngle = startAngle;
		this.lean = lean;
	}

	/**
	 * WHAT: Works out where on its circle it is.
	 * FUNCTION: A steady turn, with its height set by the lean and the bob.
	 * WHY: The tilt makes it read as a circle round the item from any side.
	 * PRE: age() is up to date.
	 * POST: x, y and z are set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void place()
	{
		double angle = startAngle + age() * TURN_RATE;
		x = middleX + Math.cos(angle) * CIRCLE_RADIUS;
		y = middleY + Math.sin(angle) * CIRCLE_RADIUS;
		z = CIRCLE_HEIGHT + Math.sin(angle + lean) * TILT_HEIGHT + Math.sin(age() * BOB_RATE) * BOB_HEIGHT;
	}
}
