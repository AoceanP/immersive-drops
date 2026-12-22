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
import com.immersivedrops.kit.hd.HdEffects;
import com.immersivedrops.kit.hd.HdKind;
import com.immersivedrops.kit.hd.HdLook;
import com.immersivedrops.kit.paint.Colours;
import com.immersivedrops.kit.paint.Ramp;
import com.immersivedrops.kit.particles.Particle;
import com.immersivedrops.kit.particles.Particles;

/**
 * WHAT: The small pieces the HD celebrations are made of: flashes, rings, motes, glints, puffs, sparks and coins.
 * FUNCTION: Each method adds one kind of piece from the kit with the numbers Drops wants for it.
 * WHY: Treasure, Beacon, Comet, pets and the collection log all use the same pieces, so each is set up in one place.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing; when the kit is full a piece is left out.
 */
final class HdBits
{
	/** The gold of coins and the collection log. */
	static final int GOLD_RGB = 0xFFD84A;
	/** The pale gold of a glint on gold. */
	static final int GOLD_GLINT_RGB = 0xFFF0C0;
	/** The shortest a twinkling glint lasts, in seconds. */
	static final double GLINT_LIFE_LOW = 0.5;
	/** The longest a twinkling glint lasts, in seconds. */
	static final double GLINT_LIFE_HIGH = 0.9;
	/** The smallest twinkling glint. */
	static final double GLINT_SIZE_LOW = 5;
	/** The biggest twinkling glint. */
	static final double GLINT_SIZE_HIGH = 10;
	/** How many spots the trail of a rising mote remembers. */
	static final int RISING_TRAIL_SPOTS = 6;
	/** How big a rising mote is. */
	static final double RISING_SIZE = 1.6;
	/** How white rising motes are. */
	static final double RISING_WHITE = 0.4;
	/** The shortest a rising mote lasts, in seconds. */
	static final double RISING_LIFE_LOW = 1;
	/** The longest a rising mote lasts, in seconds. */
	static final double RISING_LIFE_HIGH = 1.7;
	/** The slowest a mote of a crown flies out, at force 1. */
	static final double CROWN_SPEED_LOW = 90;
	/** The fastest a mote of a crown flies out, at force 1. */
	static final double CROWN_SPEED_HIGH = 125;
	/** The slowest a mote of a crown flies up, at force 1. */
	static final double CROWN_UP_LOW = 40;
	/** The fastest a mote of a crown flies up, at force 1. */
	static final double CROWN_UP_HIGH = 90;
	/** How hard a crown's motes are pulled down. */
	static final double CROWN_GRAVITY = 120;
	/** How quickly the air slows a crown's motes. */
	static final double CROWN_DRAG = 0.7;
	/** The shortest a crown's mote lasts, in seconds. */
	static final double CROWN_LIFE_LOW = 1.2;
	/** The longest a crown's mote lasts, in seconds. */
	static final double CROWN_LIFE_HIGH = 1.8;
	/** How big a crown's mote is. */
	static final double CROWN_SIZE = 2.1;
	/** How many spots the trail of a crown's mote remembers. */
	static final int CROWN_TRAIL_SPOTS = 12;
	/** How high a puff starts. */
	static final double PUFF_HEIGHT = 5;
	/** The slowest a puff rises. */
	static final double PUFF_UP_LOW = 8;
	/** The fastest a puff rises. */
	static final double PUFF_UP_HIGH = 26;
	/** How quickly the air slows a puff. */
	static final double PUFF_DRAG = 2.5;
	/** How big a puff starts. */
	static final double PUFF_START_SIZE = 8;
	/** The smallest a puff ends up, as a share of the size asked for. */
	static final double PUFF_SMALLEST = 0.67;
	/** The shortest a puff lasts, as a share of the time asked for. */
	static final double PUFF_SHORTEST = 0.62;
	/** A puff has faded in by this share of its life. */
	static final double PUFF_FADE_IN = 0.05;
	/** A puff starts to fade out at this share of its life. */
	static final double PUFF_FADE_FROM = 0.25;
	/** The slowest a spark flies out. */
	static final double SPARK_SPEED_LOW = 70;
	/** The fastest a spark flies out. */
	static final double SPARK_SPEED_HIGH = 260;
	/** The slowest a spark flies up. */
	static final double SPARK_UP_LOW = 140;
	/** The fastest a spark flies up. */
	static final double SPARK_UP_HIGH = 380;
	/** How hard sparks are pulled down. */
	static final double SPARK_GRAVITY = 800;
	/** How quickly the air slows a spark. */
	static final double SPARK_DRAG = 0.7;
	/** The shortest a spark lasts, in seconds. */
	static final double SPARK_LIFE_LOW = 0.5;
	/** The longest a spark lasts, in seconds. */
	static final double SPARK_LIFE_HIGH = 1;
	/** How big a spark is. */
	static final double SPARK_SIZE = 2;
	/** How high sparks start. */
	static final double SPARK_HEIGHT = 10;
	/** How much of its speed a spark keeps when it skids. */
	static final double SPARK_SKID = 0.5;
	/** A spark has cooled from white to the drop's own colour at this share of its life. */
	static final double SPARK_COOLS_AT = 0.3;
	/** How white a spark still is then. */
	static final double SPARK_WARM_WHITE = 0.45;
	/** How dark a spark ends up, as a share of the drop's colour. */
	static final double SPARK_END_SHADE = 0.7;
	/** How far from the comet an ember starts. */
	static final double EMBER_JITTER = 6;
	/** How fast an ember drifts sideways at most. */
	static final double EMBER_DRIFT = 16;
	/** How fast an ember sinks at most. */
	static final double EMBER_SINK = 10;
	/** How fast an ember rises at most. */
	static final double EMBER_RISE = 30;
	/** How hard embers are pulled down. */
	static final double EMBER_GRAVITY = 40;
	/** How quickly the air slows an ember. */
	static final double EMBER_DRAG = 0.8;
	/** The shortest an ember lasts, in seconds. */
	static final double EMBER_LIFE_LOW = 0.5;
	/** The longest an ember lasts, in seconds. */
	static final double EMBER_LIFE_HIGH = 1.1;
	/** How big an ember is. */
	static final double EMBER_SIZE = 1.6;
	/** The least white an ember is. */
	static final double EMBER_WHITE_LOW = 0.1;
	/** The most white an ember is. */
	static final double EMBER_WHITE_HIGH = 0.6;
	/** The slowest an ember flickers, in radians a second. */
	static final double EMBER_FLICKER_LOW = 14;
	/** The fastest an ember flickers, in radians a second. */
	static final double EMBER_FLICKER_HIGH = 24;
	/** How many spots an ember's trail remembers. */
	static final int EMBER_TRAIL_SPOTS = 5;
	/** How fast a ribbon's glitter sinks. */
	static final double GLITTER_SINK = 18;
	/** How quickly the air slows glitter. */
	static final double GLITTER_DRAG = 2;
	/** The shortest glitter lasts, in seconds. */
	static final double GLITTER_LIFE_LOW = 0.4;
	/** The longest glitter lasts, in seconds. */
	static final double GLITTER_LIFE_HIGH = 0.8;
	/** How white a ribbon's glitter is. */
	static final double GLITTER_WHITE = 0.4;
	/** How hard coins are pulled down. */
	static final double COIN_GRAVITY = 850;
	/** The slowest a coin flips in the air, in radians a second. */
	static final double COIN_FLIP_LOW = 8;
	/** The fastest a coin flips in the air, in radians a second. */
	static final double COIN_FLIP_HIGH = 17;
	/** How far a coin can be tipped to either side, in radians. */
	static final double COIN_TILT = 0.5;
	/** How many times a coin bounces. */
	static final int COIN_BOUNCES = 2;
	/** How much of its speed a coin keeps when it bounces. */
	static final double COIN_BOUNCE_KEEP = 0.36;
	/** How much of its speed a coin keeps along the ground when it lands. */
	static final double COIN_SKID = 0.45;
	/** The share of coins that flash as they turn. */
	static final double COIN_SHINY_CHANCE = 0.3;
	/** The shortest flight of a coin to you, in seconds. */
	static final double COIN_FLIGHT_LOW = 0.42;
	/** The longest flight of a coin to you, in seconds. */
	static final double COIN_FLIGHT_HIGH = 0.6;
	/** How long the flash lasts when a coin reaches you, in seconds. */
	static final double ARRIVE_FLASH_LIFE = 0.28;
	/** How big that flash is. */
	static final double ARRIVE_FLASH_SIZE = 11;
	/** How strong that flash is. */
	static final double ARRIVE_FLASH_STRENGTH = 0.5;
	/** The share of coins that also leave a glint on you. */
	static final double ARRIVE_GLINT_CHANCE = 0.4;
	/** How far from your middle such a glint can be. */
	static final double ARRIVE_GLINT_REACH = 22;
	/** How far above or below your chest such a glint can be. */
	static final double ARRIVE_GLINT_HEIGHT = 30;
	/** How long such a glint lasts, in seconds. */
	static final double ARRIVE_GLINT_LIFE = 0.4;
	/** How big such a glint is. */
	static final double ARRIVE_GLINT_SIZE = 7;

	/** The kit's effects, which move and draw every piece. */
	private final HdEffects hd;
	/** Drops' own lights, for the coins on their way to you. */
	private final Lights lights;
	/** For pieces that start a moment later. */
	private final Cues cues;
	/** Where you are. */
	private final You you;

	/**
	 * WHAT: Sets up the pieces.
	 * FUNCTION: Stores where they go: the kit, Drops' own lights and the waiting list.
	 * WHY: Made once by HdShow.
	 * PRE: Nothing is null.
	 * POST: Every method is ready to use.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException when something is missing.
	 */
	HdBits(HdEffects hd, Lights lights, Cues cues, You you)
	{
		this.hd = Checks.notNull(hd, "hd");
		this.lights = Checks.notNull(lights, "lights");
		this.cues = Checks.notNull(cues, "cues");
		this.you = Checks.notNull(you, "you");
	}

	/**
	 * WHAT: A random number between two others.
	 * FUNCTION: Asks the kit, so everything shares one source of chance.
	 * WHY: No two celebrations should look exactly the same.
	 * PRE: low isn't above high.
	 * POST: Nothing changes.
	 * RETURN: a number from low up to high
	 * THROWS: Nothing.
	 */
	double between(double low, double high)
	{
		return hd.between(low, high);
	}

	/**
	 * WHAT: Whether something with this chance happens now.
	 * FUNCTION: Asks the kit.
	 * WHY: For glitter and glints that only turn up now and then.
	 * PRE: chance is 0 to 1; more counts as always.
	 * POST: Nothing changes.
	 * RETURN: true when it happens
	 * THROWS: Nothing.
	 */
	boolean chance(double chance)
	{
		return hd.chance(chance);
	}

	/**
	 * WHAT: Whether Ground rings is on.
	 * FUNCTION: Asks the kit, which was told by the plugin.
	 * WHY: The ring under a comet is one of Drops' own lights, so it has to ask for itself.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when rings are drawn
	 * THROWS: Nothing.
	 */
	boolean ringsShown()
	{
		return hd.getParticles().ringsShown();
	}

	/**
	 * WHAT: A colour with white mixed in.
	 * FUNCTION: Blends towards white by the given share.
	 * WHY: The brightest parts of every effect are paler than its colour.
	 * PRE: share is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: 0xRRGGBB
	 * THROWS: Nothing.
	 */
	static int paler(int rgb, double share)
	{
		return Colours.blend(rgb, Colours.WHITE_RGB, share);
	}

	/**
	 * WHAT: A quick flash of light.
	 * FUNCTION: One FLASH from the kit with its own strength.
	 * WHY: Marks the moment something bursts, lands or arrives.
	 * PRE: life is above 0.
	 * POST: The flash is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void flash(double x, double y, double z, double life, double size, double strength, int rgb)
	{
		Particle<HdKind> p = hd.still(HdKind.FLASH, x, y, z, life, rgb, size);
		if (p != null)
		{
			HdEffects.look(p).alpha = strength;
		}
	}

	/**
	 * WHAT: A ring on the ground that opens or closes.
	 * FUNCTION: One RING from the kit. The kit leaves it out while Ground rings is off.
	 * WHY: Shockwaves, and the ring that closes round you for the collection log.
	 * PRE: life is above 0.
	 * POST: The ring is added, if there's room and rings are on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void ring(double x, double y, double startRadius, double endRadius, double life, double strength, double line,
		int rgb)
	{
		if (!ringsShown())
		{
			return;
		}
		Particle<HdKind> p = hd.still(HdKind.RING, x, y, 0, life, rgb, 1);
		if (p != null)
		{
			HdLook look = HdEffects.look(p);
			look.startRadius = startRadius;
			look.endRadius = endRadius;
			look.alpha = strength;
			look.line = line;
		}
	}

	/**
	 * WHAT: A soft glow on the ground.
	 * FUNCTION: One GLOW from the kit that follows the given envelope over its life.
	 * WHY: Lights up the ground under an effect.
	 * PRE: life is above 0; envelope isn't null.
	 * POST: The glow is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void glow(double x, double y, double radius, double life, double strength, HdLook.Envelope envelope, int rgb)
	{
		Particle<HdKind> p = hd.still(HdKind.GLOW, x, y, 0, life, rgb, 1);
		if (p != null)
		{
			HdLook look = HdEffects.look(p);
			look.startRadius = radius;
			look.alpha = strength;
			look.envelope = envelope;
		}
	}

	/**
	 * WHAT: A twinkling star of light.
	 * FUNCTION: One GLINT from the kit that turns at the given speed.
	 * WHY: Sparkle on gold, on the item and at the top of a ribbon.
	 * PRE: life is above 0.
	 * POST: The glint is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void glint(double x, double y, double z, double life, double size, double spin, int rgb)
	{
		Particle<HdKind> p = hd.add(HdKind.GLINT, x, y, z, 0, 0, 0, 0, life, rgb, size);
		if (p != null)
		{
			p.spin = spin;
		}
	}

	/**
	 * WHAT: Glints that twinkle here and there round a spot.
	 * FUNCTION: Each one starts at a random time within the given seconds, at a random place in a circle and between
	 * two heights. The square root spreads them evenly over the circle instead of bunching them in the middle.
	 * WHY: Leaves some sparkle in the air after a burst.
	 * PRE: count is 0 or more; low isn't above high.
	 * POST: The glints wait for their turn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void twinkle(double x, double y, int count, double reach, double low, double high, double seconds, int rgb)
	{
		for (int i = 0; i < count; i++)
		{
			cues.after(between(0, seconds), () ->
			{
				double angle = between(0, Particles.FULL_CIRCLE);
				double out = Math.sqrt(between(0, 1)) * reach;
				glint(x + Math.cos(angle) * out, y + Math.sin(angle) * out, between(low, high),
					between(GLINT_LIFE_LOW, GLINT_LIFE_HIGH), between(GLINT_SIZE_LOW, GLINT_SIZE_HIGH), between(-1, 1),
					rgb);
			});
		}
	}

	/**
	 * WHAT: A still point of light that hangs in the air.
	 * FUNCTION: One MOTE from the kit that rises at the given speed.
	 * WHY: Draws the big heart and the ring for the collection log, one point at a time.
	 * PRE: life is above 0.
	 * POST: The point is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void point(double x, double y, double z, double speedUp, double life, double size, int rgb)
	{
		hd.add(HdKind.MOTE, x, y, z, 0, 0, speedUp, 0, life, rgb, size);
	}

	/**
	 * WHAT: Points of light that rise round a spot, one now and then.
	 * FUNCTION: Each starts at a random time within the given seconds, somewhere in a square round the spot, and drifts
	 * up with a short trail.
	 * WHY: Keeps a beam or a ribbon alive between its big moments.
	 * PRE: count is 0 or more.
	 * POST: The points wait for their turn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void risingMotes(double x, double y, int count, double spread, double highest, double slowest, double fastest,
		double seconds, int rgb)
	{
		for (int i = 0; i < count; i++)
		{
			cues.after(between(0, seconds), () ->
			{
				Particle<HdKind> p = hd.add(HdKind.MOTE, x + between(-spread, spread), y + between(-spread, spread),
					between(0, highest), 0, 0, between(slowest, fastest), 0, between(RISING_LIFE_LOW, RISING_LIFE_HIGH),
					paler(rgb, RISING_WHITE), RISING_SIZE);
				HdEffects.remember(p, RISING_TRAIL_SPOTS);
			});
		}
	}

	/**
	 * WHAT: A crown of light that opens in a ring and falls.
	 * FUNCTION: Evenly spaced motes fly out and up, and fall in an arc with a trail, in two colours by turns.
	 * WHY: The finish of Beacon, and of the item going into the collection log.
	 * PRE: count is above 0.
	 * POST: The motes are added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void crown(double x, double y, double z, int count, double size, double force, int rgb, int secondRgb)
	{
		for (int i = 0; i < count; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / count;
			double out = between(CROWN_SPEED_LOW, CROWN_SPEED_HIGH) * force * size;
			Particle<HdKind> p = hd.add(HdKind.MOTE, x, y, z, Math.cos(angle) * out, Math.sin(angle) * out,
				between(CROWN_UP_LOW, CROWN_UP_HIGH) * force, CROWN_GRAVITY, between(CROWN_LIFE_LOW, CROWN_LIFE_HIGH),
				i % 2 == 0 ? rgb : secondRgb, CROWN_SIZE);
			if (p != null)
			{
				p.airDrag = CROWN_DRAG;
				HdEffects.remember(p, CROWN_TRAIL_SPOTS);
			}
		}
	}

	/**
	 * WHAT: A ring of soft puffs that rolls out along the ground.
	 * FUNCTION: Evenly spaced puffs start a little way out, slow down in the air, grow and fade.
	 * WHY: The dust of a comet landing, and the puff a pet appears in.
	 * PRE: count is above 0; life is above 0.
	 * POST: The puffs are added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void puffRing(double x, double y, int count, double reach, double speed, double life, double endSize,
		double strength, int rgb)
	{
		for (int i = 0; i < count; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / count;
			double east = Math.cos(angle);
			double north = Math.sin(angle);
			Particle<HdKind> p = hd.add(HdKind.SMOKE, x + east * reach, y + north * reach, PUFF_HEIGHT, east * speed,
				north * speed, between(PUFF_UP_LOW, PUFF_UP_HIGH), 0, between(PUFF_SHORTEST, 1) * life, rgb, 1);
			if (p != null)
			{
				p.airDrag = PUFF_DRAG;
				HdLook look = HdEffects.look(p);
				look.startRadius = PUFF_START_SIZE;
				look.endRadius = between(PUFF_SMALLEST, 1) * endSize;
				look.alpha = strength;
				look.fadeIn = PUFF_FADE_IN;
				look.fadeOutFrom = PUFF_FADE_FROM;
				look.litTop = false;
			}
		}
	}

	/**
	 * WHAT: Sparks thrown up from the ground, cooling from white to the drop's colour.
	 * FUNCTION: Each flies in its own direction, bounces once and changes colour along a ramp.
	 * WHY: The hit of a comet.
	 * PRE: count is 0 or more.
	 * POST: The sparks are added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void hotSparks(double x, double y, int count, int rgb)
	{
		Ramp cooling = new Ramp(Colours.WHITE_RGB).then(SPARK_COOLS_AT, paler(rgb, SPARK_WARM_WHITE))
			.then(1, Colours.shade(rgb, SPARK_END_SHADE));
		for (int i = 0; i < count; i++)
		{
			double angle = between(0, Particles.FULL_CIRCLE);
			double speed = between(SPARK_SPEED_LOW, SPARK_SPEED_HIGH);
			Particle<HdKind> p = hd.add(HdKind.SPARK, x, y, SPARK_HEIGHT, Math.cos(angle) * speed,
				Math.sin(angle) * speed, between(SPARK_UP_LOW, SPARK_UP_HIGH), SPARK_GRAVITY,
				between(SPARK_LIFE_LOW, SPARK_LIFE_HIGH), rgb, SPARK_SIZE);
			if (p != null)
			{
				p.airDrag = SPARK_DRAG;
				p.maxBounces = 1;
				p.skidKeep = SPARK_SKID;
				HdEffects.look(p).ramp = cooling;
			}
		}
	}

	/**
	 * WHAT: One ember shed by a comet.
	 * FUNCTION: Starts near the comet, drifts, flickers and sinks.
	 * WHY: The comet's tail keeps glowing after it has gone by.
	 * PRE: Client thread.
	 * POST: The ember is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void ember(double x, double y, double z, int rgb)
	{
		Particle<HdKind> p = hd.add(HdKind.EMBER, x + between(-EMBER_JITTER, EMBER_JITTER),
			y + between(-EMBER_JITTER, EMBER_JITTER), z, between(-EMBER_DRIFT, EMBER_DRIFT),
			between(-EMBER_DRIFT, EMBER_DRIFT), between(-EMBER_SINK, EMBER_RISE), EMBER_GRAVITY,
			between(EMBER_LIFE_LOW, EMBER_LIFE_HIGH), paler(rgb, between(EMBER_WHITE_LOW, EMBER_WHITE_HIGH)),
			EMBER_SIZE);
		if (p != null)
		{
			p.airDrag = EMBER_DRAG;
			HdEffects.look(p).flicker = between(EMBER_FLICKER_LOW, EMBER_FLICKER_HIGH);
			HdEffects.remember(p, EMBER_TRAIL_SPOTS);
		}
	}

	/**
	 * WHAT: A bit of glitter shed by a ribbon.
	 * FUNCTION: One GLITTER from the kit that sinks slowly.
	 * WHY: Leaves a little sparkle where the ribbon has been.
	 * PRE: Client thread.
	 * POST: The glitter is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void glitter(double x, double y, double z, int rgb)
	{
		Particle<HdKind> p = hd.add(HdKind.GLITTER, x, y, z, 0, 0, -GLITTER_SINK, 0,
			between(GLITTER_LIFE_LOW, GLITTER_LIFE_HIGH), paler(rgb, GLITTER_WHITE), 1);
		if (p != null)
		{
			p.airDrag = GLITTER_DRAG;
		}
	}

	/**
	 * WHAT: Throws a coin that later streams into you.
	 * FUNCTION: The kit throws it, flips it and lets it bounce. A HomingCoin takes over once liftOff seconds
	 * have gone by.
	 * WHY: Every coin of the HD look ends up with you.
	 * PRE: liftOff is 0 or more, in seconds from now.
	 * POST: The coin is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void coin(double x, double y, double z, double speedX, double speedY, double speedUp, double liftOff)
	{
		Particle<HdKind> p = hd.add(HdKind.COIN, x, y, z, speedX, speedY, speedUp, COIN_GRAVITY,
			HomingCoin.LONGEST_LIFE, GOLD_RGB, 1);
		if (p == null)
		{
			return;
		}
		p.flipRate = between(COIN_FLIP_LOW, COIN_FLIP_HIGH);
		p.tilt = between(-COIN_TILT, COIN_TILT);
		p.maxBounces = COIN_BOUNCES;
		p.bounceKeep = COIN_BOUNCE_KEEP;
		p.skidKeep = COIN_SKID;
		HdEffects.look(p).shiny = chance(COIN_SHINY_CHANCE);
		lights.add(new HomingCoin(p, you, this, liftOff, between(COIN_FLIGHT_LOW, COIN_FLIGHT_HIGH)));
	}

	/**
	 * WHAT: The small flash as a coin reaches you.
	 * FUNCTION: A soft gold flash on your chest, and now and then a glint near it.
	 * WHY: You see that the coins went into you.
	 * PRE: Client thread.
	 * POST: The flash is added, if there's room.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void coinArrives(double x, double y, double z)
	{
		flash(x, y, z, ARRIVE_FLASH_LIFE, ARRIVE_FLASH_SIZE, ARRIVE_FLASH_STRENGTH, GOLD_RGB);
		if (chance(ARRIVE_GLINT_CHANCE))
		{
			glint(x + between(-ARRIVE_GLINT_REACH, ARRIVE_GLINT_REACH), y + between(-ARRIVE_GLINT_REACH,
				ARRIVE_GLINT_REACH), z + between(-ARRIVE_GLINT_HEIGHT, ARRIVE_GLINT_HEIGHT), ARRIVE_GLINT_LIFE,
				ARRIVE_GLINT_SIZE, 0, GOLD_GLINT_RGB);
		}
	}
}
