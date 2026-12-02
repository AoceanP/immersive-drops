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
 * WHAT: The ceremony styles you can pick from for great and huge drops and pets: Classic, Fireworks and Starfall.
 * FUNCTION: play() looks at the chosen style and calls classic(), fireworks() or starfall(). Each one draws with the
 * same colour, size and particle kinds, so every setting (colour, Effect size, Ground rings) works with every style.
 * Fireworks and Starfall play in steps using Particles.after().
 * WHY: People like different looks. Keeping every style in this one class means a new one is just a new method and
 * a new option in the settings.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Ceremonies
{
	/** Classic: how high the glow sits, how big it and the ring are, and how long they last. */
	static final int GLOW_HEIGHT = 120;
	static final float GLOW_SIZE = 220f;
	static final double GLOW_SECONDS = 1.6;
	static final float RING_SIZE = 260f;
	static final double RING_SECONDS = 1.4;
	/** Classic: how many of the main and extra particles, and glints, at size 1. */
	static final int MAIN_COUNT = 30;
	static final int EXTRA_COUNT = 18;
	static final int GLINT_COUNT = 16;

	/** Fireworks: how many shells at size 1 (and at most), how far around you and how high they burst. */
	static final int SHELL_COUNT = 4;
	static final int MAX_SHELLS = 8;
	static final double SHELL_RADIUS = 160;
	static final double SHELL_HEIGHT = 250;
	/** Fireworks: the time between shells, and each shell's sparks, glints, flash size and flash length. */
	static final double SHELL_GAP_SECONDS = 0.28;
	static final int SHELL_SPARKS = 22;
	static final int SHELL_GLINTS = 8;
	static final float SHELL_FLASH_SIZE = 110f;
	static final double SHELL_FLASH_SECONDS = 0.6;
	/** Fireworks: the small glow at your feet as it starts. */
	static final float BASE_GLOW_SIZE = 90f;

	/** Starfall: the light high above you, and how long it lasts. */
	static final int SKY_HEIGHT = 260;
	static final float SKY_GLOW_SIZE = 200f;
	static final double SKY_GLOW_SECONDS = 2.0;
	/** Starfall: how many falling waves at size 1, the time between them, how high they start and how wide they spread. */
	static final int STAR_WAVES = 6;
	static final double STAR_GAP_SECONDS = 0.18;
	static final int STAR_HEIGHT = 300;
	static final double STAR_SPREAD = 140;
	static final int STAR_GLINTS = 7;
	/** Starfall: stars land in this many rings around you, from close in to STAR_SPREAD out. */
	static final int STAR_RINGS = 3;
	/** Starfall: motes rising from your feet. */
	static final int RISING_MOTES = 20;

	/** A turn around a circle, for spacing shells and stars evenly. */
	private static final double FULL_CIRCLE = Math.PI * 2;
	/** Used to spread stars about without a visible pattern (the golden angle). */
	private static final double GOLDEN_ANGLE = 2.39996;

	/**
	 * WHAT: A private constructor, so nobody makes a Ceremonies object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private Ceremonies()
	{
	}

	/**
	 * WHAT: Plays a ceremony in the chosen style.
	 * FUNCTION: A switch on style calls classic(), fireworks() or starfall(), passing everything along unchanged.
	 * WHY: The plugin only has to say "play a ceremony here"; the style decides how.
	 * PRE: Client thread. (x, y) is where you stand; colour is 0xRRGGBB; size is a multiplier (1.0 is normal); main
	 * and extra are the particle kinds to use.
	 * POST: Particles are added, some of them a moment later.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void play(ImmersiveDropsConfig.EffectStyle style, Particles p, double x, double y, int colour, double size,
		Particles.Kind main, Particles.Kind extra)
	{
		switch (style == null ? ImmersiveDropsConfig.EffectStyle.CLASSIC : style)
		{
			case FIREWORKS:
				fireworks(p, x, y, colour, size, main);
				break;
			case STARFALL:
				starfall(p, x, y, colour, size, main);
				break;
			default:
				classic(p, x, y, colour, size, main, extra);
				break;
		}
	}

	/**
	 * WHAT: Classic: a big glow around you, a ring across the ground, and bursts of particles.
	 * FUNCTION: A GLOW and RIPPLE in colour, sized GLOW_SIZE and RING_SIZE times size, then bursts of main
	 * (MAIN_COUNT), extra (EXTRA_COUNT) and GLINT (GLINT_COUNT), their counts multiplied by size.
	 * WHY: The original look: one big moment, all at once.
	 * PRE: Client thread.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void classic(Particles p, double x, double y, int colour, double size, Particles.Kind main, Particles.Kind extra)
	{
		p.single(Particles.Kind.GLOW, x, y, GLOW_HEIGHT, colour, (float) (GLOW_SIZE * size), GLOW_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (RING_SIZE * size), RING_SECONDS);
		p.burst(main, x, y, GLOW_HEIGHT, MAIN_COUNT, size);
		p.burst(extra, x, y, GLOW_HEIGHT, EXTRA_COUNT, size);
		p.burst(Particles.Kind.GLINT, x, y, GLOW_HEIGHT, GLINT_COUNT, size);
	}

	/**
	 * WHAT: Fireworks: shells burst in the air around you, one after another.
	 * FUNCTION: shells is SHELL_COUNT times size (at least 1, at most MAX_SHELLS). A small glow and ring start at your
	 * feet. Each shell is placed evenly around a circle SHELL_RADIUS wide at SHELL_HEIGHT, and p.after() sets it off
	 * SHELL_GAP_SECONDS after the last: a flash of GLOW in colour, a spray of SPARK and GLINT, and a puff of the main
	 * particle.
	 * WHY: A celebration that builds, instead of one flash.
	 * PRE: Client thread.
	 * POST: Particles are added now and over the next second or two.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void fireworks(Particles p, double x, double y, int colour, double size, Particles.Kind main)
	{
		int shells = Math.max(1, Math.min(MAX_SHELLS, (int) Math.round(SHELL_COUNT * size)));
		p.single(Particles.Kind.GLOW, x, y, GLOW_HEIGHT, colour, (float) (BASE_GLOW_SIZE * size), GLOW_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (RING_SIZE * size), RING_SECONDS);
		for (int i = 0; i < shells; i++)
		{
			double angle = i * FULL_CIRCLE / shells;
			double sx = x + Math.cos(angle) * SHELL_RADIUS;
			double sy = y + Math.sin(angle) * SHELL_RADIUS;
			p.after(i * SHELL_GAP_SECONDS, () ->
			{
				p.single(Particles.Kind.GLOW, sx, sy, SHELL_HEIGHT, colour, SHELL_FLASH_SIZE, SHELL_FLASH_SECONDS);
				p.burst(Particles.Kind.SPARK, sx, sy, SHELL_HEIGHT, SHELL_SPARKS, 1);
				p.burst(Particles.Kind.GLINT, sx, sy, SHELL_HEIGHT, SHELL_GLINTS, 1);
				p.burst(main, sx, sy, SHELL_HEIGHT, SHELL_GLINTS, 1);
			});
		}
	}

	/**
	 * WHAT: Starfall: a soft light above you and glints drifting down while motes rise from your feet.
	 * FUNCTION: A GLOW in colour sits SKY_HEIGHT up and a ring spreads at your feet, with RISING_MOTES motes rising.
	 * Then waves of STAR (STAR_WAVES times size), twinkles that drift down, start STAR_HEIGHT up, each spread around by the golden angle so they
	 * don't line up, and p.after() drops them STAR_GAP_SECONDS apart. One puff of the main particle finishes it.
	 * WHY: A gentler, dreamier look for people who find bursts too much.
	 * PRE: Client thread.
	 * POST: Particles are added now and over the next second.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void starfall(Particles p, double x, double y, int colour, double size, Particles.Kind main)
	{
		p.single(Particles.Kind.GLOW, x, y, SKY_HEIGHT, colour, (float) (SKY_GLOW_SIZE * size), SKY_GLOW_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (RING_SIZE * size), RING_SECONDS);
		p.burst(Particles.Kind.MOTE, x, y, 0, RISING_MOTES, size);
		int waves = Math.max(1, (int) Math.round(STAR_WAVES * size));
		for (int i = 0; i < waves; i++)
		{
			double angle = i * GOLDEN_ANGLE;
			double reach = STAR_SPREAD * (i % STAR_RINGS + 1) / STAR_RINGS;
			double sx = x + Math.cos(angle) * reach;
			double sy = y + Math.sin(angle) * reach;
			p.after(i * STAR_GAP_SECONDS, () -> p.burst(Particles.Kind.STAR, sx, sy, STAR_HEIGHT, STAR_GLINTS, 1));
		}
		p.after(waves * STAR_GAP_SECONDS, () -> p.burst(main, x, y, GLOW_HEIGHT, STAR_GLINTS, size));
	}
}
