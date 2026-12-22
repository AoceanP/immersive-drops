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
import com.immersivedrops.kit.particles.Particles;

/**
 * WHAT: Beacon's ribbon of light, winding up around you and closing in at the top.
 * FUNCTION: It climbs and turns faster and faster while its circle shrinks, and sheds a little glitter on the way.
 * WHY: One smooth ribbon looks far better than a row of separate dots.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class RibbonLight extends TrailedLight
{
	/** How big the light at the front is. */
	static final double LIGHT_SIZE = 4.2;
	/** How wide the ribbon is. */
	static final double RIBBON_WIDTH = 3;
	/** How many spots the ribbon remembers. */
	static final int RIBBON_SPOTS = 34;
	/** It has faded in by this share of its life. */
	static final double FADE_IN_BY = 0.06;
	/** It starts to fade out at this share of its life. */
	static final double FADE_OUT_FROM = 0.82;
	/** How high it starts. */
	static final double START_HEIGHT = 6;
	/** The climb is CLIMB_SQUARE * u^2 - CLIMB_CUBE * u^3: slow at first, then fast, easing off at the top. */
	static final double CLIMB_SQUARE = 1.6;
	/** The u^3 part of the climb. */
	static final double CLIMB_CUBE = 0.6;
	/** How much of the circle is gone at the top. */
	static final double CLOSES_IN = 0.88;
	/** The share of its turns that go at an even speed. The rest speed up. */
	static final double EVEN_TURN_SHARE = 0.35;
	/** How many bits of glitter it sheds a second. */
	static final double GLITTER_RATE = 16;

	/** Where you are, so the ribbon stays around you. */
	private final You you;
	/** For the glitter. */
	private final HdBits bits;
	/** Where on the circle it starts, in radians. */
	private final double startAngle;
	/** How wide the circle is at the bottom. */
	private final double radius;
	/** How many times it goes round. */
	private final double turns;
	/** How high it climbs. */
	private final double top;

	/**
	 * WHAT: Sets up one ribbon.
	 * FUNCTION: Stores you, where it starts, how wide, how often round and how high.
	 * WHY: Better drops get more ribbons that go higher.
	 * PRE: you and bits aren't null; life is above 0.
	 * POST: The ribbon is ready to add.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException without you or bits, IllegalArgumentException when life isn't above 0.
	 */
	RibbonLight(You you, HdBits bits, double startAngle, double radius, double turns, double top, double life, int rgb)
	{
		super(life, rgb, LIGHT_SIZE, RIBBON_WIDTH, RIBBON_SPOTS, 1, FADE_IN_BY, FADE_OUT_FROM);
		this.you = Checks.notNull(you, "you");
		this.bits = Checks.notNull(bits, "bits");
		this.startAngle = startAngle;
		this.radius = radius;
		this.turns = turns;
		this.top = top;
	}

	/**
	 * WHAT: Works out where the front of the ribbon is.
	 * FUNCTION: Sets the climb, then the circle (smaller the higher it is) and the turn, round where you stand now.
	 * WHY: Speeding up towards the top leads into the flash there.
	 * PRE: age() is up to date.
	 * POST: x, y and z are set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void place()
	{
		double u = progress();
		double climb = u * u * (CLIMB_SQUARE - CLIMB_CUBE * u);
		double reach = radius * (1 - CLOSES_IN * climb * climb);
		double turned = EVEN_TURN_SHARE * u + (1 - EVEN_TURN_SHARE) * u * u;
		double angle = startAngle + turns * Particles.FULL_CIRCLE * turned;
		x = you.getX() + Math.cos(angle) * reach;
		y = you.getY() + Math.sin(angle) * reach;
		z = START_HEIGHT + top * climb;
	}

	/**
	 * WHAT: Moves the ribbon on and now and then sheds a bit of glitter.
	 * FUNCTION: After the normal move, a bit of glitter falls with a chance of GLITTER_RATE a second.
	 * WHY: It leaves a little sparkle behind.
	 * PRE: age() is up to date.
	 * POST: The ribbon reaches its new spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void move(double dt)
	{
		super.move(dt);
		if (bits.chance(dt * GLITTER_RATE))
		{
			bits.glitter(x, y, z, rgb);
		}
	}
}
