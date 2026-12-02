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
 * WHAT: Immersive Drops' own celebrations: three drop styles (Treasure, Beacon, Comet), hearts for pets, and a gold
 * crown for a new collection log slot.
 * FUNCTION: play() picks the drop style. Each one takes where you stand and where the loot landed, and grows with the
 * tier: level() gives 1 for good, 2 for great and 3 for huge, which sets how many coins, how tall the helix and how
 * many comets. Moments that build up use Particles.after() to place each piece a beat after the last.
 * WHY: Drops deserve their own look, not a borrowed one: coins that actually fly out of the loot, a light that spirals
 * up around you, or a comet that crashes onto your drop.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Celebrations
{
	/** A turn around a circle, for spacing things evenly. */
	private static final double FULL_CIRCLE = Math.PI * 2;
	/** How high above the ground most effects sit: about chest height. */
	static final int CHEST_HEIGHT = 110;

	/** Treasure: coins per tier (good, great, huge) at size 1, how many waves for each tier, and the gap between waves. */
	static final int[] TREASURE_COINS = {10, 22, 30};
	static final int[] TREASURE_WAVES = {1, 1, 3};
	static final double WAVE_GAP_SECONDS = 0.35;
	/** Treasure: coins start just above the loot, are thrown up this fast, fall this hard, and land this far around you. */
	static final int COIN_START_HEIGHT = 20;
	static final double COIN_UP_MIN = 260;
	static final double COIN_UP_MAX = 360;
	static final double COIN_GRAVITY = 700;
	static final double COIN_LAND_RADIUS = 110;
	/** Treasure: coins stay this long after landing, and are this big. */
	static final double COIN_REST_SECONDS = 0.7;
	static final float COIN_SIZE = 4f;
	/** Treasure: the flash on the loot as the coins burst out, and the glints with it. */
	static final float BURST_GLOW_SIZE = 120f;
	static final double BURST_GLOW_SECONDS = 0.9;
	static final int BURST_GLINTS = 10;
	/** Treasure: the glow at your feet as the coins land. */
	static final float LANDING_GLOW_SIZE = 140f;
	static final double LANDING_GLOW_SECONDS = 1.0;

	/** Beacon: lights per tier in the spiral, how far out from you it turns, how much it rises and turns per light. */
	static final int[] HELIX_LIGHTS = {12, 20, 30};
	static final double HELIX_RADIUS = 70;
	static final double HELIX_RISE = 9;
	static final double HELIX_TURN = 0.55;
	/** Beacon: the time between lights, each light's size and life, and a second strand for huge drops. */
	static final double HELIX_GAP_SECONDS = 0.04;
	static final float HELIX_GLOW_SIZE = 34f;
	static final double HELIX_GLOW_SECONDS = 0.9;
	static final int HUGE_STRANDS = 2;
	/** Beacon: the crown of stars thrown out from the top, how many, and how fast. */
	static final int CROWN_POINTS = 16;
	static final double CROWN_SPEED = 90;
	static final double CROWN_LIFT = 20;
	static final double CROWN_GRAVITY = 40;
	static final double CROWN_SECONDS = 1.1;
	static final float CROWN_SIZE = 3f;
	/** Beacon: the ring at your feet and the glow at the top. */
	static final float BASE_RING_SIZE = 180f;
	static final double BASE_RING_SECONDS = 1.4;
	static final float TOP_GLOW_SIZE = 110f;
	static final double TOP_GLOW_SECONDS = 1.0;

	/** Comet: how high and how far off it starts, the steps in its fall, the time per step, and the gap between comets. */
	static final int COMET_HEIGHT = 520;
	static final double COMET_OFFSET = 300;
	static final int COMET_STEPS = 14;
	static final double COMET_STEP_SECONDS = 0.035;
	static final double COMET_GAP_SECONDS = 0.45;
	/** Comet: its glowing head and trail. */
	static final float COMET_HEAD_SIZE = 46f;
	static final double COMET_HEAD_SECONDS = 0.35;
	/** Comet: the impact: flash, two shockwave rings a moment apart, sparks and coins thrown up. */
	static final float IMPACT_GLOW_SIZE = 170f;
	static final double IMPACT_SECONDS = 1.0;
	static final float SHOCKWAVE_SIZE = 260f;
	static final double SHOCKWAVE_SECONDS = 1.2;
	static final double SECOND_WAVE_SECONDS = 0.15;
	static final int IMPACT_SPARKS = 26;
	static final int IMPACT_COINS = 12;
	/** Comet: where each comet comes in from goes this far around the circle from the last. */
	static final double COMET_SPREAD = 2.1;

	/** Pets: hearts in the ring at size 1, how far out, how high, how fast they rise, how long, and the time between them. */
	static final int HEART_RING = 14;
	static final double HEART_RING_RADIUS = 80;
	static final int HEART_HEIGHT = 40;
	static final double HEART_RISE = 45;
	static final double HEART_SECONDS = 2.0;
	static final double HEART_GAP_SECONDS = 0.05;
	static final float HEART_SIZE = 5f;
	/** Pets: the hearts bursting from the middle, the soft glow, and the ring at your feet. */
	static final int HEART_BURST = 16;
	static final float PET_GLOW_SIZE = 170f;
	static final double PET_GLOW_SECONDS = 1.8;
	static final float PET_RING_SIZE = 220f;
	/** Pets: one you already have gets this share of the hearts. */
	static final double DUPLICATE_SHARE = 0.4;
	/** Pets: the puff where the pet appears: glow, ring, hearts and motes. */
	static final int PUFF_HEIGHT = 60;
	static final float PUFF_GLOW_SIZE = 120f;
	static final double PUFF_SECONDS = 1.2;
	static final float PUFF_RING_SIZE = 140f;
	static final int PUFF_HEARTS = 10;
	static final int PUFF_MOTES = 12;

	/** Collection log: gold glow, ring, a crown of glints thrown outward, and stars. */
	static final float LOG_GLOW_SIZE = 150f;
	static final double LOG_SECONDS = 1.6;
	static final float LOG_RING_SIZE = 200f;
	static final int LOG_CROWN = 18;
	static final int LOG_STARS = 14;

	/**
	 * WHAT: A private constructor, so nobody makes a Celebrations object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private Celebrations()
	{
	}

	/**
	 * WHAT: Plays a drop's celebration in the chosen style.
	 * FUNCTION: A switch on style calls treasure(), beacon() or comet(), passing everything along.
	 * WHY: The plugin only has to say "celebrate this drop"; the style decides how.
	 * PRE: Client thread. (meX, meY) is where you stand and (lootX, lootY) where the loot landed. colour is 0xRRGGBB;
	 * size is a multiplier (1.0 is normal); tier isn't NONE.
	 * POST: Particles are added, some of them a moment later.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void play(ImmersiveDropsConfig.EffectStyle style, Particles p, double meX, double meY, double lootX,
		double lootY, int colour, double size, Drops.Tier tier)
	{
		switch (style == null ? ImmersiveDropsConfig.EffectStyle.TREASURE : style)
		{
			case BEACON:
				beacon(p, meX, meY, colour, size, tier);
				break;
			case COMET:
				comet(p, meX, meY, lootX, lootY, colour, size, tier);
				break;
			default:
				treasure(p, meX, meY, lootX, lootY, colour, size, tier);
				break;
		}
	}

	/**
	 * WHAT: Which step of a per-tier list to use: 0 for good, 1 for great, 2 for huge.
	 * FUNCTION: HUGE is 2, GREAT is 1, anything else 0.
	 * WHY: Each style keeps one number per tier in a small list.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0, 1 or 2
	 * THROWS: Nothing.
	 */
	static int level(Drops.Tier tier)
	{
		return tier == Drops.Tier.HUGE ? 2 : tier == Drops.Tier.GREAT ? 1 : 0;
	}

	/**
	 * WHAT: Treasure: a fountain of gold coins bursts out of the loot and rains down around you.
	 * FUNCTION: A flash and glints on the loot, then TREASURE_COINS coins for the tier (times size), in
	 * TREASURE_WAVES waves. Each coin is thrown straight up at a random speed; its flight time is 2 * up / gravity, so
	 * its sideways speed is set to land it on a random spot within COIN_LAND_RADIUS of you. A glow swells at your feet
	 * as they land. Coins flip as they fly and bounce once.
	 * WHY: The most "loot" look there is: the drop literally showers you in gold.
	 * PRE: Client thread.
	 * POST: Particles are added now and over the next second or so.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void treasure(Particles p, double meX, double meY, double lootX, double lootY, int colour, double size,
		Drops.Tier tier)
	{
		int step = level(tier);
		int coins = Math.max(1, (int) Math.round(TREASURE_COINS[step] * size));
		int waves = TREASURE_WAVES[step];
		for (int w = 0; w < waves; w++)
		{
			p.after(w * WAVE_GAP_SECONDS, () ->
			{
				p.single(Particles.Kind.GLOW, lootX, lootY, COIN_START_HEIGHT, colour, (float) (BURST_GLOW_SIZE * size), BURST_GLOW_SECONDS);
				p.burst(Particles.Kind.GLINT, lootX, lootY, COIN_START_HEIGHT, BURST_GLINTS, size);
				for (int i = 0; i < coins; i++)
				{
					double up = p.between(COIN_UP_MIN, COIN_UP_MAX);
					double flight = 2 * up / COIN_GRAVITY;
					double angle = p.between(0, FULL_CIRCLE);
					double reach = p.between(0, COIN_LAND_RADIUS * size);
					double tx = meX + Math.cos(angle) * reach;
					double ty = meY + Math.sin(angle) * reach;
					p.aim(Particles.Kind.COIN, lootX, lootY, COIN_START_HEIGHT, (tx - lootX) / flight, (ty - lootY) / flight, up,
						COIN_GRAVITY, flight + COIN_REST_SECONDS, colour, COIN_SIZE);
				}
			});
		}
		double landing = 2 * COIN_UP_MIN / COIN_GRAVITY;
		p.after(landing, () ->
		{
			p.single(Particles.Kind.GLOW, meX, meY, CHEST_HEIGHT, colour, (float) (LANDING_GLOW_SIZE * size), LANDING_GLOW_SECONDS);
			p.single(Particles.Kind.RIPPLE, meX, meY, 0, colour, (float) (BASE_RING_SIZE * size), BASE_RING_SECONDS);
		});
	}

	/**
	 * WHAT: Beacon: a spiral of light winds up around you and throws a crown of stars from the top.
	 * FUNCTION: A ring spreads at your feet. HELIX_LIGHTS lights for the tier are placed one after another
	 * HELIX_GAP_SECONDS apart, each HELIX_TURN further round a circle HELIX_RADIUS wide and HELIX_RISE higher, so they
	 * trace a rising spiral (two strands, opposite each other, for huge). At the top a glow flashes and CROWN_POINTS
	 * stars fly straight out in a ring.
	 * WHY: A clean, bright look that rises with you, for people who'd rather not have coins everywhere.
	 * PRE: Client thread.
	 * POST: Particles are added now and over the next second or so.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void beacon(Particles p, double meX, double meY, int colour, double size, Drops.Tier tier)
	{
		int step = level(tier);
		int lights = HELIX_LIGHTS[step];
		int strands = tier == Drops.Tier.HUGE ? HUGE_STRANDS : 1;
		double radius = HELIX_RADIUS * size;
		p.single(Particles.Kind.RIPPLE, meX, meY, 0, colour, (float) (BASE_RING_SIZE * size), BASE_RING_SECONDS);
		for (int i = 0; i < lights; i++)
		{
			for (int s = 0; s < strands; s++)
			{
				double angle = i * HELIX_TURN + s * FULL_CIRCLE / strands;
				double x = meX + Math.cos(angle) * radius;
				double y = meY + Math.sin(angle) * radius;
				double z = i * HELIX_RISE * size;
				p.after(i * HELIX_GAP_SECONDS, () ->
				{
					p.single(Particles.Kind.GLOW, x, y, z, colour, (float) (HELIX_GLOW_SIZE * size), HELIX_GLOW_SECONDS);
					p.burst(Particles.Kind.GLINT, x, y, z, 1, 1);
				});
			}
		}
		double top = lights * HELIX_RISE * size;
		p.after(lights * HELIX_GAP_SECONDS, () ->
		{
			p.single(Particles.Kind.GLOW, meX, meY, top, colour, (float) (TOP_GLOW_SIZE * size), TOP_GLOW_SECONDS);
			for (int k = 0; k < CROWN_POINTS; k++)
			{
				double angle = k * FULL_CIRCLE / CROWN_POINTS;
				p.aim(Particles.Kind.STAR, meX, meY, top, Math.cos(angle) * CROWN_SPEED * size, Math.sin(angle) * CROWN_SPEED * size,
					CROWN_LIFT, CROWN_GRAVITY, CROWN_SECONDS, colour, CROWN_SIZE);
			}
		});
	}

	/**
	 * WHAT: Comet: a glowing comet streaks down out of the sky and crashes onto your loot.
	 * FUNCTION: One comet for good, two for great, three for huge, COMET_GAP_SECONDS apart, each coming in from a
	 * different side (COMET_SPREAD round the circle). A comet starts COMET_HEIGHT up and COMET_OFFSET away, and over
	 * COMET_STEPS steps it speeds up (the step squared) as it falls onto the loot, leaving a trail of glows and glints.
	 * impact() then flashes, sends out two shockwave rings and throws sparks and coins.
	 * WHY: The most dramatic look: the drop lands like it fell from the sky.
	 * PRE: Client thread.
	 * POST: Particles are added over the next second or two.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void comet(Particles p, double meX, double meY, double lootX, double lootY, int colour, double size,
		Drops.Tier tier)
	{
		int comets = level(tier) + 1;
		for (int c = 0; c < comets; c++)
		{
			double from = c * COMET_SPREAD;
			double startX = lootX + Math.cos(from) * COMET_OFFSET;
			double startY = lootY + Math.sin(from) * COMET_OFFSET;
			double start = c * COMET_GAP_SECONDS;
			for (int i = 0; i <= COMET_STEPS; i++)
			{
				double t = (double) i / COMET_STEPS;
				// Squared, so it starts slow and speeds up as it falls.
				double k = t * t;
				double x = startX + (lootX - startX) * k;
				double y = startY + (lootY - startY) * k;
				double z = COMET_HEIGHT * (1 - k);
				p.after(start + i * COMET_STEP_SECONDS, () ->
				{
					p.single(Particles.Kind.GLOW, x, y, z, colour, (float) (COMET_HEAD_SIZE * size), COMET_HEAD_SECONDS);
					p.burst(Particles.Kind.GLINT, x, y, z, 1, 1);
				});
			}
			p.after(start + (COMET_STEPS + 1) * COMET_STEP_SECONDS, () -> impact(p, lootX, lootY, colour, size));
		}
		p.after((comets - 1) * COMET_GAP_SECONDS + (COMET_STEPS + 1) * COMET_STEP_SECONDS, () ->
			p.single(Particles.Kind.GLOW, meX, meY, CHEST_HEIGHT, colour, (float) (LANDING_GLOW_SIZE * size), LANDING_GLOW_SECONDS));
	}

	/**
	 * WHAT: A comet hitting the ground.
	 * FUNCTION: A big flash, a shockwave ring and a second one SECOND_WAVE_SECONDS later, sparks, and a handful of
	 * coins thrown up out of the crater.
	 * WHY: The crash is the payoff of the comet.
	 * PRE: Client thread.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void impact(Particles p, double x, double y, int colour, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, COIN_START_HEIGHT, colour, (float) (IMPACT_GLOW_SIZE * size), IMPACT_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (SHOCKWAVE_SIZE * size), SHOCKWAVE_SECONDS);
		p.after(SECOND_WAVE_SECONDS, () ->
			p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (SHOCKWAVE_SIZE * size), SHOCKWAVE_SECONDS));
		p.burst(Particles.Kind.SPARK, x, y, COIN_START_HEIGHT, IMPACT_SPARKS, size);
		p.burst(Particles.Kind.COIN, x, y, COIN_START_HEIGHT, IMPACT_COINS, size);
	}

	/**
	 * WHAT: A pet's celebration: a ring of hearts rises around you while more burst from the middle.
	 * FUNCTION: A soft glow and a ring at your feet in colour. HEART_RING hearts (times size, or DUPLICATE_SHARE of
	 * them for a pet you already have) appear one by one, HEART_GAP_SECONDS apart, round a circle HEART_RING_RADIUS
	 * wide, and float up. HEART_BURST more burst out from the middle.
	 * WHY: Pets are loved; hearts say that better than sparks. This plays the same in every style.
	 * PRE: Client thread.
	 * POST: Particles are added now and over the next second.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void pet(Particles p, double x, double y, int colour, double size, boolean duplicate)
	{
		double share = duplicate ? DUPLICATE_SHARE : 1;
		p.heartColour = colour;
		p.single(Particles.Kind.GLOW, x, y, CHEST_HEIGHT, colour, (float) (PET_GLOW_SIZE * size * share), PET_GLOW_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (PET_RING_SIZE * size), PET_GLOW_SECONDS);
		int hearts = Math.max(1, (int) Math.round(HEART_RING * size * share));
		for (int i = 0; i < hearts; i++)
		{
			double angle = i * FULL_CIRCLE / hearts;
			double hx = x + Math.cos(angle) * HEART_RING_RADIUS * size;
			double hy = y + Math.sin(angle) * HEART_RING_RADIUS * size;
			p.after(i * HEART_GAP_SECONDS, () ->
				p.aim(Particles.Kind.HEART, hx, hy, HEART_HEIGHT, 0, 0, HEART_RISE, 0, HEART_SECONDS, colour, HEART_SIZE));
		}
		p.burst(Particles.Kind.HEART, x, y, CHEST_HEIGHT, HEART_BURST, size * share);
	}

	/**
	 * WHAT: A puff of hearts and light where your new pet appears.
	 * FUNCTION: A glow and ring in colour at (x, y), with hearts and motes bursting out.
	 * WHY: The moment the pet shows up beside you is the best part.
	 * PRE: Client thread.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void petArrives(Particles p, double x, double y, int colour, double size)
	{
		p.heartColour = colour;
		p.single(Particles.Kind.GLOW, x, y, PUFF_HEIGHT, colour, (float) (PUFF_GLOW_SIZE * size), PUFF_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (PUFF_RING_SIZE * size), PUFF_SECONDS);
		p.burst(Particles.Kind.HEART, x, y, PUFF_HEIGHT, PUFF_HEARTS, size);
		p.burst(Particles.Kind.MOTE, x, y, PUFF_HEIGHT, PUFF_MOTES, size);
	}

	/**
	 * WHAT: A new collection log slot: a gold glow with a crown of glints thrown outward and stars falling.
	 * FUNCTION: A glow and ring in colour around you, LOG_CROWN glints flying straight out in a level ring at chest
	 * height, and LOG_STARS stars.
	 * WHY: A new slot is a different kind of win from value, so it gets its own gold look.
	 * PRE: Client thread.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	static void collectionLog(Particles p, double x, double y, int colour, double size)
	{
		p.single(Particles.Kind.GLOW, x, y, CHEST_HEIGHT, colour, (float) (LOG_GLOW_SIZE * size), LOG_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (LOG_RING_SIZE * size), LOG_SECONDS);
		for (int k = 0; k < LOG_CROWN; k++)
		{
			double angle = k * FULL_CIRCLE / LOG_CROWN;
			p.aim(Particles.Kind.GLINT, x, y, CHEST_HEIGHT, Math.cos(angle) * CROWN_SPEED * size, Math.sin(angle) * CROWN_SPEED * size,
				CROWN_LIFT, CROWN_GRAVITY, CROWN_SECONDS, colour, CROWN_SIZE);
		}
		p.burst(Particles.Kind.STAR, x, y, CHEST_HEIGHT, LOG_STARS, size);
	}
}
