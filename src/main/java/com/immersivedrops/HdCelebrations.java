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
import com.immersivedrops.kit.hd.HdLook;
import com.immersivedrops.kit.paint.Colours;
import com.immersivedrops.kit.particles.Particles;

/**
 * WHAT: The three drop styles in the HD look: Treasure, Beacon and Comet, with the build-up and beam they share.
 * FUNCTION: play() starts a style. Every one builds up first and then bursts, and the better the drop, the longer it
 * builds. buildSeconds() says when the burst comes, so the beam, the item and the message can wait for it.
 * WHY: The original look plays everything at once. Waiting a moment makes the burst feel earned.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HdCelebrations
{
	/** How long Treasure and Beacon's loot builds up, in seconds: good, great, huge. */
	private static final double[] BUILD_SECONDS =
	{
		0.3, 0.7, 1.2
	};
	/** How strong a normal ring is. */
	static final double RING_STRENGTH = 0.7;
	/** How thick a normal ring is, in pixels. */
	static final double RING_LINE = 1.8;
	/** How white the brightest glints are. */
	static final double GLINT_WHITE = 0.7;

	/** How many lights circle in: good, great, huge. */
	private static final int[] GATHER_LIGHTS =
	{
		6, 14, 26
	};
	/** The nearest a light starts from the loot, at size 1. */
	static final double GATHER_REACH_LOW = 70;
	/** The furthest a light starts from the loot, at size 1. */
	static final double GATHER_REACH_HIGH = 105;
	/** The lowest a light starts. */
	static final double GATHER_LOWEST = 4;
	/** The highest a light starts. */
	static final double GATHER_HIGHEST = 70;
	/** The last light starts at this share of the build-up. */
	static final double GATHER_START_SHARE = 0.45;
	/** The quickest way in takes this share of the build-up. */
	static final double GATHER_QUICKEST = 0.4;
	/** The slowest way in takes this share of the build-up. */
	static final double GATHER_SLOWEST = 0.55;
	/** Every way in takes this much longer than its share, in seconds. */
	static final double GATHER_EXTRA = 0.12;
	/** How much whiter each light is than the one before, over GATHER_SHADES lights. */
	static final double GATHER_WHITE_STEP = 0.25;
	/** How many shades the lights take turns with. */
	static final int GATHER_SHADES = 3;
	/** How far the glow under the build-up reaches, at size 1. */
	static final double GATHER_GLOW_REACH = 95;
	/** The glow lasts this much longer than the build-up, in seconds. */
	static final double GATHER_GLOW_EXTRA = 0.35;

	/** How high the beam is: good, great, huge. */
	private static final double[] BEAM_HEIGHTS =
	{
		230, 330, 520
	};
	/** Half the beam's width, at size 1. */
	static final double BEAM_WIDTH = 19;
	/** How long a good drop's beam lasts, in seconds. */
	static final double BEAM_SECONDS = 2.9;
	/** How much longer each better tier's beam lasts, in seconds. */
	static final double BEAM_STEP_SECONDS = 0.5;
	/** How strong a good drop's beam stays once it has settled. */
	static final double BEAM_CALM = 0.6;
	/** How strong a great or huge drop's beam stays. It's softer, so you can see the item floating in it. */
	static final double BEAM_CALM_BETTER = 0.42;
	/** How many motes rise in a good drop's beam. */
	static final int BEAM_MOTES = 8;
	/** How many more motes each better tier gets in its beam. */
	static final int BEAM_STEP_MOTES = 6;
	/** How far from the beam's middle motes start, at size 1. */
	static final double BEAM_MOTE_SPREAD = 13;
	/** The highest a mote starts in the beam. */
	static final double BEAM_MOTE_HIGHEST = 60;
	/** The slowest a mote rises in the beam. */
	static final double BEAM_MOTE_SLOWEST = 70;
	/** The fastest a mote rises in the beam. */
	static final double BEAM_MOTE_FASTEST = 150;
	/** The motes start within this many seconds. */
	static final double BEAM_MOTE_SECONDS = 1.5;

	/** Treasure: how many coins hop out during the build-up: good, great, huge. */
	private static final int[] EARLY_COINS =
	{
		2, 6, 14
	};
	/** Treasure: how fast such a coin hops sideways. */
	static final double EARLY_COIN_SPEED = 38;
	/** Treasure: each such coin goes this many times further round than the last, so they land all over. */
	static final int EARLY_COIN_SPREAD = 5;
	/** Treasure: the slowest such a coin hops up. */
	static final double EARLY_COIN_UP_LOW = 130;
	/** Treasure: the fastest such a coin hops up. */
	static final double EARLY_COIN_UP_HIGH = 210;
	/** Treasure: such a coin lifts off to you after at least this many seconds. */
	static final double EARLY_COIN_WAIT_LOW = 1.6;
	/** Treasure: such a coin lifts off to you after at most this many seconds. */
	static final double EARLY_COIN_WAIT_HIGH = 2.4;
	/** Treasure: how high a coin starts when it hops out early. */
	static final double EARLY_COIN_HEIGHT = 8;
	/** Treasure: how many coins burst out in a wave: good, great, huge. */
	private static final int[] WAVE_COINS =
	{
		9, 18, 24
	};
	/** Treasure: how many waves: good, great, huge. */
	private static final int[] WAVE_COUNTS =
	{
		1, 1, 3
	};
	/** Treasure: the time between two waves, in seconds. */
	static final double WAVE_GAP_SECONDS = 0.32;
	/** Treasure: the fewest coins, as a share, however small Effect size is. */
	static final double FEWEST_COINS = 0.4;
	/** Treasure: the most coins, as a share, however big Effect size is. */
	static final double MOST_COINS = 1.5;
	/** Treasure: how far round you the coins land, at size 1. */
	static final double COIN_REACH = 105;
	/** The coins never land closer together than at this size. */
	static final double SMALLEST_COIN_SPREAD = 0.8;
	/** Treasure: how big the flash of the burst is, at size 1: good, great, huge. */
	private static final double[] BURST_FLASH_SIZES =
	{
		24, 36, 54
	};
	/** Treasure: how long that flash lasts, in seconds. */
	static final double BURST_FLASH_SECONDS = 0.5;
	/** Treasure: how high that flash is. */
	static final double BURST_HEIGHT = 22;
	/** Treasure: how much gold is mixed into that flash. */
	static final double BURST_GOLD_SHARE = 0.5;
	/** Treasure: how far the ring of the burst opens, at size 1: good, great, huge. */
	private static final double[] BURST_RINGS =
	{
		90, 140, 210
	};
	/** Rings that open start this wide. */
	static final double RING_START = 14;
	/** Treasure: how white the ring of the burst is. */
	static final double BURST_RING_WHITE = 0.3;
	/** Treasure: how long the ring of the burst takes, in seconds. */
	static final double BURST_RING_SECONDS = 0.9;
	/** Treasure: how big the flash of a later wave is, at size 1. */
	static final double WAVE_FLASH_SIZE = 30;
	/** Treasure: how long the flash of a later wave lasts, in seconds. */
	static final double WAVE_FLASH_SECONDS = 0.35;
	/** Treasure: how strong the flash of a later wave is. */
	static final double WAVE_FLASH_STRENGTH = 0.7;
	/** How many more glints each better tier gets. */
	static final int GLINTS_PER_STEP = 6;
	/** Treasure: how many glints a good drop has over the loot. */
	static final int LOOT_GLINTS = 6;
	/** Treasure: how far round the loot those glints reach, at size 1. */
	static final double LOOT_GLINT_REACH = 40;
	/** Treasure: the lowest of those glints. */
	static final double LOOT_GLINT_LOWEST = 10;
	/** Treasure: the highest of those glints. */
	static final double LOOT_GLINT_HIGHEST = 70;
	/** Treasure: those glints start within this many seconds. */
	static final double LOOT_GLINT_SECONDS = 0.9;
	/** Treasure: the coins have landed round you this long after the burst, in seconds. */
	static final double LANDED_AFTER = 0.85;
	/** Treasure: how far the gold glow round you reaches, at size 1. */
	static final double GOLD_GLOW_REACH = 130;
	/** Treasure: how long the gold glow round you lasts, in seconds. */
	static final double GOLD_GLOW_SECONDS = 1.6;
	/** Treasure: how strong the gold glow round you is. */
	static final double GOLD_GLOW_STRENGTH = 0.34;
	/** Treasure: how many glints a good drop has among the coins round you. */
	static final int COIN_GLINTS = 5;
	/** Treasure: how far round you those glints reach, at size 1. */
	static final double COIN_GLINT_REACH = 95;
	/** Treasure: the lowest of those glints. */
	static final double COIN_GLINT_LOWEST = 2;
	/** Treasure: the highest of those glints. */
	static final double COIN_GLINT_HIGHEST = 14;
	/** Treasure: those glints start within this many seconds. */
	static final double COIN_GLINT_SECONDS = 1.8;

	/** Coins of one wave leave the loot within this many seconds. */
	static final double WAVE_SPREAD_SECONDS = 0.22;
	/** The slowest a coin is thrown up. */
	static final double COIN_UP_LOW = 300;
	/** The fastest a coin is thrown up. */
	static final double COIN_UP_HIGH = 460;
	/** How high a coin starts. */
	static final double COIN_START_HEIGHT = 14;
	/** The nearest a coin lands, as a share of the reach. */
	static final double COIN_NEAREST = 0.25;
	/** How long every coin rests on the ground, in seconds. */
	static final double COIN_REST_SECONDS = 0.7;

	/** Beacon: how high the ribbons climb: good, great, huge. */
	private static final double[] RIBBON_TOPS =
	{
		205, 220, 235
	};
	/** Beacon: how long the ribbons take, in seconds: good, great, huge. */
	private static final double[] RIBBON_SECONDS =
	{
		1.1, 1.4, 1.8
	};
	/** Beacon: how wide the ribbons' circle is, at size 1. */
	static final double RIBBON_RADIUS = 72;
	/** Beacon: how many times a good drop's ribbon goes round. */
	static final double RIBBON_TURNS = 2;
	/** Beacon: how much further round each better tier's ribbons go. */
	static final double RIBBON_STEP_TURNS = 0.5;
	/** Beacon: how white the ribbons are. */
	static final double RIBBON_WHITE = 0.15;
	/** Beacon: how far the glow at your feet reaches, at size 1. */
	static final double FEET_GLOW_REACH = 120;
	/** Beacon: that glow lasts this much longer than the ribbons, in seconds. */
	static final double FEET_GLOW_EXTRA = 0.8;
	/** Beacon: how strong that glow is. */
	static final double FEET_GLOW_STRENGTH = 0.5;
	/** Beacon: how wide the ring at your feet starts, at size 1. */
	static final double FEET_RING_START = 95;
	/** Beacon: how wide the ring at your feet ends, at size 1. */
	static final double FEET_RING_END = 70;
	/** Beacon: that ring lasts this share of the ribbons' time. */
	static final double FEET_RING_SHARE = 0.8;
	/** Beacon: how strong that ring is. */
	static final double FEET_RING_STRENGTH = 0.6;
	/** Beacon: how many motes rise round you for a good drop. */
	static final int RIBBON_MOTES = 6;
	/** Beacon: how many more motes each better tier gets. */
	static final int RIBBON_STEP_MOTES = 5;
	/** Beacon: how far from you those motes start, at size 1. */
	static final double RIBBON_MOTE_SPREAD = 60;
	/** Beacon: the highest one of those motes starts. */
	static final double RIBBON_MOTE_HIGHEST = 4;
	/** Beacon: the slowest one of those motes rises. */
	static final double RIBBON_MOTE_SLOWEST = 50;
	/** Beacon: the fastest one of those motes rises. */
	static final double RIBBON_MOTE_FASTEST = 110;
	/** Beacon: the star comes at this share of the ribbons' time, just as they close. */
	static final double STAR_AT = 0.93;
	/** Beacon: how big the flash at the top is, at size 1: good, great, huge. */
	private static final double[] TOP_FLASH_SIZES =
	{
		26, 36, 52
	};
	/** Beacon: how long the flash at the top lasts, in seconds. */
	static final double TOP_FLASH_SECONDS = 0.55;
	/** Beacon: how big a good drop's star is. */
	static final double STAR_SIZE = 22;
	/** Beacon: how much bigger each better tier's star is. */
	static final double STAR_STEP_SIZE = 9;
	/** Beacon: how long the star lasts, in seconds. */
	static final double STAR_SECONDS = 0.6;
	/** How fast a big star turns, in radians a second. */
	static final double STAR_SPIN = 0.8;
	/** Beacon: how many motes a good drop's crown has. */
	static final int CROWN_MOTES = 14;
	/** Beacon: how many more motes each better tier's crown has. */
	static final int CROWN_STEP_MOTES = 6;
	/** Beacon: how white every second mote of the crown is. */
	static final double CROWN_WHITE = 0.5;
	/** Beacon: how wide the last ring starts. */
	static final double LAST_RING_START = 20;
	/** Beacon: how far the last ring opens, at size 1. */
	static final double LAST_RING_END = 170;
	/** Beacon: how long the last ring takes, in seconds. */
	static final double LAST_RING_SECONDS = 1.1;
	/** Beacon: how many glints a good drop has at the end. */
	static final int TOP_GLINTS = 6;
	/** Beacon: how far from you those glints reach, at size 1. */
	static final double TOP_GLINT_REACH = 90;
	/** Beacon: the lowest of those glints. */
	static final double TOP_GLINT_LOWEST = 40;
	/** Beacon: those glints start within this many seconds. */
	static final double TOP_GLINT_SECONDS = 1.1;

	/** Comet: the time between two comets, in seconds. */
	static final double COMET_GAP_SECONDS = 0.42;
	/** Comet: how long the last one, the big hit, takes to fall, in seconds. */
	static final double BIG_COMET_SECONDS = 0.72;
	/** Comet: how long a small one takes to fall, in seconds. */
	static final double SMALL_COMET_SECONDS = 0.55;
	/** Comet: the size of a small one, as a share of the big one. */
	static final double SMALL_COMET_SIZE = 0.62;
	/** Comet: how big the head is, at size 1. */
	static final double COMET_SIZE = 10;
	/** Comet: the side the first one comes from, in radians. */
	static final double FIRST_COMET_SIDE = 0.4;
	/** Comet: how far round from the last one the next one comes from, in radians. */
	static final double NEXT_COMET_SIDE = 2.1;
	/** Comet: how wide the ring on the ground starts, at size 1. */
	static final double TARGET_RADIUS = 130;
	/** Comet: the hit comes this much before the comet is gone, in seconds, so there's no gap. */
	static final double HIT_EARLY_SECONDS = 0.01;
	/** Comet: how high the flash of the hit is. */
	static final double HIT_HEIGHT = 16;
	/** Comet: how big the flash of the hit is, at size 1. */
	static final double HIT_FLASH_SIZE = 50;
	/** Comet: how long the flash of the hit lasts, in seconds. */
	static final double HIT_FLASH_SECONDS = 0.5;
	/** Comet: how far the glow of the hit reaches, at size 1. */
	static final double HIT_GLOW_REACH = 130;
	/** Comet: how long the glow of the hit lasts, in seconds. */
	static final double HIT_GLOW_SECONDS = 1.1;
	/** Comet: how strong the glow of the hit is. */
	static final double HIT_GLOW_STRENGTH = 0.7;
	/** Comet: how wide the shockwave starts. */
	static final double SHOCKWAVE_START = 10;
	/** Comet: how far the shockwave opens, at size 1. */
	static final double SHOCKWAVE_END = 200;
	/** Comet: how long the shockwave takes, in seconds. */
	static final double SHOCKWAVE_SECONDS = 0.7;
	/** Comet: how strong the shockwave is. */
	static final double SHOCKWAVE_STRENGTH = 0.9;
	/** Comet: how thick the shockwave is, in pixels. */
	static final double SHOCKWAVE_LINE = 2.6;
	/** Comet: how white the shockwave is. */
	static final double SHOCKWAVE_WHITE = 0.5;
	/** Comet: how many puffs of dust the hit throws out. */
	static final int DUST_PUFFS = 12;
	/** Comet: how far out the dust starts. */
	static final double DUST_REACH = 12;
	/** Comet: how fast the dust rolls out, at size 1. */
	static final double DUST_SPEED = 130;
	/** Comet: how long the dust lasts, in seconds. */
	static final double DUST_SECONDS = 1.3;
	/** Comet: how big a puff of dust gets. */
	static final double DUST_SIZE = 36;
	/** Comet: how strong the dust is. */
	static final double DUST_STRENGTH = 0.24;
	/** Comet: the colour of the dust. */
	static final int DUST_RGB = 0xB0A080;
	/** Comet: how many sparks the hit throws up, at size 1. */
	static final double HIT_SPARKS = 22;
	/** Comet: how many coins the big hit throws out. */
	static final int HIT_COINS = 14;
	/** Comet: how far round the loot those coins land, at size 1. */
	static final double HIT_COIN_REACH = 90;
	/** Comet: how many glints the big hit leaves. */
	static final int HIT_GLINTS = 12;
	/** Comet: how far round the loot those glints reach, at size 1. */
	static final double HIT_GLINT_REACH = 70;
	/** Comet: the lowest of those glints. */
	static final double HIT_GLINT_LOWEST = 6;
	/** Comet: the highest of those glints. */
	static final double HIT_GLINT_HIGHEST = 80;
	/** Comet: those glints start within this many seconds. */
	static final double HIT_GLINT_SECONDS = 1.3;

	/** The small pieces everything is made of. */
	private final HdBits bits;
	/** Drops' own lights. */
	private final Lights lights;
	/** For what comes a moment later. */
	private final Cues cues;
	/** Where you are. */
	private final You you;

	/**
	 * WHAT: Sets up the styles.
	 * FUNCTION: Stores where the pieces go.
	 * WHY: Made once by HdShow.
	 * PRE: Nothing is null.
	 * POST: play() is ready.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException when something is missing.
	 */
	HdCelebrations(HdBits bits, Lights lights, Cues cues, You you)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.lights = Checks.notNull(lights, "lights");
		this.cues = Checks.notNull(cues, "cues");
		this.you = Checks.notNull(you, "you");
	}

	/**
	 * WHAT: How long a drop builds up before its burst.
	 * FUNCTION: Comet's burst is when the last comet lands. The others use BUILD_SECONDS.
	 * WHY: The beam, the item and the count in the message all wait for this moment.
	 * PRE: style isn't null; step is 0, 1 or 2.
	 * POST: Nothing changes.
	 * RETURN: seconds
	 * THROWS: Nothing.
	 */
	static double buildSeconds(ImmersiveDropsConfig.EffectStyle style, int step)
	{
		return style == ImmersiveDropsConfig.EffectStyle.COMET ? step * COMET_GAP_SECONDS + BIG_COMET_SECONDS
			: BUILD_SECONDS[step];
	}

	/**
	 * WHAT: Plays a drop in the chosen style.
	 * FUNCTION: Calls that style's own method. Beacon plays round you, so the loot gets its build-up here.
	 * WHY: HdShow only has to say which style.
	 * PRE: Client thread. style and scene aren't null, and You is up to date.
	 * POST: The first pieces are added and the rest wait.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void play(ImmersiveDropsConfig.EffectStyle style, DropScene scene)
	{
		switch (style)
		{
			case BEACON:
				gather(scene.lootX, scene.lootY, scene.rgb, scene.size, scene.step, buildSeconds(style, scene.step));
				beacon(scene);
				break;
			case COMET:
				comet(scene);
				break;
			default:
				treasure(scene);
				break;
		}
	}

	/**
	 * WHAT: The build-up: light circles in and the ground warms up.
	 * FUNCTION: A ring of lights starts at random moments in the first part of the time, and all of them reach the
	 * middle by its end.
	 * WHY: The better the drop, the more lights there are and the longer they take.
	 * PRE: step is 0, 1 or 2; seconds is above 0.
	 * POST: The glow is added and the lights wait for their turn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void gather(double x, double y, int rgb, double size, int step, double seconds)
	{
		lights.add(new BuildGlow(x, y, GATHER_GLOW_REACH * size, seconds + GATHER_GLOW_EXTRA, rgb));
		int count = GATHER_LIGHTS[step];
		for (int i = 0; i < count; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / count;
			int shade = HdBits.paler(rgb, i % GATHER_SHADES * GATHER_WHITE_STEP);
			cues.after(bits.between(0, seconds * GATHER_START_SHARE), () -> lights.add(new GatherLight(x, y, angle,
				bits.between(GATHER_REACH_LOW, GATHER_REACH_HIGH) * size, bits.between(GATHER_LOWEST, GATHER_HIGHEST),
				bits.between(GATHER_QUICKEST, GATHER_SLOWEST) * seconds + GATHER_EXTRA, shade)));
		}
	}

	/**
	 * WHAT: The beam on the loot.
	 * FUNCTION: One LightShaft with motes rising in it. It settles softer for a great or huge drop.
	 * WHY: Plays with the burst, in every style, when Beam on the loot is on.
	 * PRE: Client thread.
	 * POST: The beam is added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void beam(DropScene scene)
	{
		lights.add(new LightShaft(scene.lootX, scene.lootY, BEAM_WIDTH * scene.size, BEAM_HEIGHTS[scene.step],
			scene.step > 0 ? BEAM_CALM_BETTER : BEAM_CALM, BEAM_SECONDS + scene.step * BEAM_STEP_SECONDS, scene.rgb));
		bits.risingMotes(scene.lootX, scene.lootY, BEAM_MOTES + scene.step * BEAM_STEP_MOTES,
			BEAM_MOTE_SPREAD * scene.size, BEAM_MOTE_HIGHEST, BEAM_MOTE_SLOWEST, BEAM_MOTE_FASTEST, BEAM_MOTE_SECONDS,
			scene.rgb);
	}

	/**
	 * WHAT: Treasure: a few coins hop out, then the loot bursts and coins shower round you and stream into you.
	 * FUNCTION: The early coins come faster and faster: each waits the square root of its share of the build-up. Then
	 * burst() and, once the coins are down, a gold glow and glints round you.
	 * WHY: The style players start with, and the most like loot.
	 * PRE: Client thread.
	 * POST: The build-up starts and the rest waits.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void treasure(DropScene scene)
	{
		double build = BUILD_SECONDS[scene.step];
		gather(scene.lootX, scene.lootY, scene.rgb, scene.size, scene.step, build);
		int early = EARLY_COINS[scene.step];
		for (int i = 0; i < early; i++)
		{
			double angle = i * EARLY_COIN_SPREAD * Particles.FULL_CIRCLE / early;
			cues.after(build * Math.sqrt((i + 1.0) / (early + 1)), () -> bits.coin(scene.lootX, scene.lootY,
				EARLY_COIN_HEIGHT, Math.cos(angle) * EARLY_COIN_SPEED, Math.sin(angle) * EARLY_COIN_SPEED,
				bits.between(EARLY_COIN_UP_LOW, EARLY_COIN_UP_HIGH),
				bits.between(EARLY_COIN_WAIT_LOW, EARLY_COIN_WAIT_HIGH)));
		}
		cues.after(build, () -> burst(scene));
		cues.after(build + LANDED_AFTER, () ->
		{
			bits.glow(you.getX(), you.getY(), GOLD_GLOW_REACH * scene.size, GOLD_GLOW_SECONDS, GOLD_GLOW_STRENGTH,
				HdLook.Envelope.SWELL, HdBits.GOLD_RGB);
			bits.twinkle(you.getX(), you.getY(), COIN_GLINTS + scene.step * GLINTS_PER_STEP,
				COIN_GLINT_REACH * scene.size, COIN_GLINT_LOWEST, COIN_GLINT_HIGHEST, COIN_GLINT_SECONDS,
				HdBits.GOLD_GLINT_RGB);
		});
	}

	/**
	 * WHAT: Treasure's burst: a flash, a ring, glints and the waves of coins.
	 * FUNCTION: Huge drops get three waves, each with its own flash. Effect size sets how many coins there
	 * are, within limits.
	 * WHY: The pay-off of the build-up.
	 * PRE: Client thread.
	 * POST: The first wave leaves and later ones wait.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void burst(DropScene scene)
	{
		int step = scene.step;
		bits.flash(scene.lootX, scene.lootY, BURST_HEIGHT, BURST_FLASH_SECONDS, BURST_FLASH_SIZES[step] * scene.size, 1,
			Colours.blend(scene.rgb, HdBits.GOLD_RGB, BURST_GOLD_SHARE));
		bits.ring(scene.lootX, scene.lootY, RING_START, BURST_RINGS[step] * scene.size, BURST_RING_SECONDS,
			RING_STRENGTH, RING_LINE, HdBits.paler(scene.rgb, BURST_RING_WHITE));
		int coins = (int) Math.round(WAVE_COINS[step] * Math.max(FEWEST_COINS, Math.min(MOST_COINS, scene.amount)));
		for (int wave = 0; wave < WAVE_COUNTS[step]; wave++)
		{
			boolean first = wave == 0;
			cues.after(wave * WAVE_GAP_SECONDS, () ->
			{
				coins(scene, coins, COIN_REACH, true);
				if (!first)
				{
					bits.flash(scene.lootX, scene.lootY, BURST_HEIGHT, WAVE_FLASH_SECONDS, WAVE_FLASH_SIZE * scene.size,
						WAVE_FLASH_STRENGTH, HdBits.GOLD_RGB);
				}
			});
		}
		bits.twinkle(scene.lootX, scene.lootY, LOOT_GLINTS + step * GLINTS_PER_STEP, LOOT_GLINT_REACH * scene.size,
			LOOT_GLINT_LOWEST, LOOT_GLINT_HIGHEST, LOOT_GLINT_SECONDS, HdBits.GOLD_GLINT_RGB);
	}

	/**
	 * WHAT: Throws a wave of coins out of the loot.
	 * FUNCTION: Each coin goes up at a random speed. That gives its time in the air, and so the sideways speed it needs
	 * to land on its own spot: round you, or round the loot. It rests there, then streams into you.
	 * WHY: Aiming at a spot makes the coins shower round you, however far away the loot is.
	 * PRE: count is above 0.
	 * POST: The coins leave within WAVE_SPREAD_SECONDS.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void coins(DropScene scene, int count, double reach, boolean roundYou)
	{
		double spread = reach * Math.max(SMALLEST_COIN_SPREAD, scene.size);
		for (int i = 0; i < count; i++)
		{
			cues.after((double) i / count * WAVE_SPREAD_SECONDS, () ->
			{
				double up = bits.between(COIN_UP_LOW, COIN_UP_HIGH);
				double flight = 2 * up / HdBits.COIN_GRAVITY;
				double angle = bits.between(0, Particles.FULL_CIRCLE);
				double out = (COIN_NEAREST + (1 - COIN_NEAREST) * Math.sqrt(bits.between(0, 1))) * spread;
				double landX = (roundYou ? you.getX() : scene.lootX) + Math.cos(angle) * out;
				double landY = (roundYou ? you.getY() : scene.lootY) + Math.sin(angle) * out;
				bits.coin(scene.lootX, scene.lootY, COIN_START_HEIGHT, (landX - scene.lootX) / flight,
					(landY - scene.lootY) / flight, up, flight + COIN_REST_SECONDS + bits.between(0, 1));
			});
		}
	}

	/**
	 * WHAT: Beacon: one, two or three ribbons of light wind up round you and close in at the top.
	 * FUNCTION: A glow, a ring and rising motes at your feet, the ribbons evenly spaced round you, and star()
	 * as they close.
	 * WHY: The calmer style, with no coins.
	 * PRE: Client thread.
	 * POST: The ribbons are added and the star waits.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void beacon(DropScene scene)
	{
		int step = scene.step;
		double seconds = RIBBON_SECONDS[step];
		double x = you.getX();
		double y = you.getY();
		bits.glow(x, y, FEET_GLOW_REACH * scene.size, seconds + FEET_GLOW_EXTRA, FEET_GLOW_STRENGTH,
			HdLook.Envelope.SWELL, scene.rgb);
		bits.ring(x, y, FEET_RING_START * scene.size, FEET_RING_END * scene.size, seconds * FEET_RING_SHARE,
			FEET_RING_STRENGTH, RING_LINE, scene.rgb);
		int ribbons = step + 1;
		for (int i = 0; i < ribbons; i++)
		{
			lights.add(new RibbonLight(you, bits, i * Particles.FULL_CIRCLE / ribbons, RIBBON_RADIUS * scene.size,
				RIBBON_TURNS + step * RIBBON_STEP_TURNS, RIBBON_TOPS[step], seconds, HdBits.paler(scene.rgb,
				RIBBON_WHITE)));
		}
		bits.risingMotes(x, y, RIBBON_MOTES + step * RIBBON_STEP_MOTES, RIBBON_MOTE_SPREAD * scene.size,
			RIBBON_MOTE_HIGHEST, RIBBON_MOTE_SLOWEST, RIBBON_MOTE_FASTEST, seconds, scene.rgb);
		cues.after(seconds * STAR_AT, () -> star(scene));
	}

	/**
	 * WHAT: Beacon's finish: a star where the ribbons close, a crown of light, a ring and glints.
	 * FUNCTION: All of it plays above and round where you are by then.
	 * WHY: The ribbons need somewhere to go.
	 * PRE: Client thread.
	 * POST: The pieces are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void star(DropScene scene)
	{
		int step = scene.step;
		double x = you.getX();
		double y = you.getY();
		double top = RIBBON_TOPS[step];
		int pale = HdBits.paler(scene.rgb, GLINT_WHITE);
		bits.flash(x, y, top, TOP_FLASH_SECONDS, TOP_FLASH_SIZES[step] * scene.size, 1, scene.rgb);
		bits.glint(x, y, top, STAR_SECONDS, STAR_SIZE + step * STAR_STEP_SIZE, STAR_SPIN, pale);
		bits.crown(x, y, top, CROWN_MOTES + step * CROWN_STEP_MOTES, scene.size, 1, scene.rgb,
			HdBits.paler(scene.rgb, CROWN_WHITE));
		bits.ring(x, y, LAST_RING_START, LAST_RING_END * scene.size, LAST_RING_SECONDS, RING_STRENGTH, RING_LINE,
			scene.rgb);
		bits.twinkle(x, y, TOP_GLINTS + step * GLINTS_PER_STEP, TOP_GLINT_REACH * scene.size, TOP_GLINT_LOWEST, top,
			TOP_GLINT_SECONDS, pale);
	}

	/**
	 * WHAT: Comet: small comets lead in and the last one is the big hit.
	 * FUNCTION: Each comet comes from its own side, with a ring on the ground closing in on where it will land, and
	 * ends in impact().
	 * WHY: One big hit lands harder than three of the same size.
	 * PRE: Client thread.
	 * POST: The first comet falls and the others wait.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void comet(DropScene scene)
	{
		for (int i = 0; i <= scene.step; i++)
		{
			boolean last = i == scene.step;
			double size = scene.size * (last ? 1 : SMALL_COMET_SIZE);
			double head = COMET_SIZE * (last ? 1 : SMALL_COMET_SIZE) * Math.sqrt(scene.size);
			double seconds = last ? BIG_COMET_SECONDS : SMALL_COMET_SECONDS;
			double side = FIRST_COMET_SIDE + i * NEXT_COMET_SIDE;
			cues.after(i * COMET_GAP_SECONDS, () ->
			{
				lights.add(new LandingTarget(scene.lootX, scene.lootY, TARGET_RADIUS * size, seconds, scene.rgb,
					bits));
				lights.add(new CometLight(bits, scene.lootX, scene.lootY, side, seconds, head, scene.rgb));
				cues.after(seconds - HIT_EARLY_SECONDS, () -> impact(scene, size, last));
			});
		}
	}

	/**
	 * WHAT: A comet hitting the loot.
	 * FUNCTION: A flash, a glow, a shockwave, dust rolling out and hot sparks. The last one also throws out coins
	 * and leaves glints.
	 * WHY: The pay-off of the fall.
	 * PRE: Client thread. size is the drop's own size, made smaller for a small comet.
	 * POST: The pieces are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void impact(DropScene scene, double size, boolean last)
	{
		double x = scene.lootX;
		double y = scene.lootY;
		bits.flash(x, y, HIT_HEIGHT, HIT_FLASH_SECONDS, HIT_FLASH_SIZE * size, 1, scene.rgb);
		bits.glow(x, y, HIT_GLOW_REACH * size, HIT_GLOW_SECONDS, HIT_GLOW_STRENGTH, HdLook.Envelope.FALL, scene.rgb);
		bits.ring(x, y, SHOCKWAVE_START, SHOCKWAVE_END * size, SHOCKWAVE_SECONDS, SHOCKWAVE_STRENGTH, SHOCKWAVE_LINE,
			HdBits.paler(scene.rgb, SHOCKWAVE_WHITE));
		bits.puffRing(x, y, DUST_PUFFS, DUST_REACH, DUST_SPEED * size, DUST_SECONDS, DUST_SIZE, DUST_STRENGTH,
			DUST_RGB);
		bits.hotSparks(x, y, (int) Math.round(HIT_SPARKS * size), scene.rgb);
		if (last)
		{
			coins(scene, HIT_COINS, HIT_COIN_REACH, false);
			bits.twinkle(x, y, HIT_GLINTS, HIT_GLINT_REACH * size, HIT_GLINT_LOWEST, HIT_GLINT_HIGHEST,
				HIT_GLINT_SECONDS, HdBits.paler(scene.rgb, GLINT_WHITE));
		}
	}
}
