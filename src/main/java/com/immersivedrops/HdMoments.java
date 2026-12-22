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
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.particles.Particles;

/**
 * WHAT: The HD look's other moments: a new pet, a pet you already have, your pet appearing, and a new
 * collection log slot.
 * FUNCTION: One method for each. They play the same whatever drop style you picked.
 * WHY: These aren't about value, so each has its own look: hearts for pets and gold for the log.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HdMoments
{
	/** How long the collection log takes to close on the item, in seconds. */
	static final double LOG_SHUT_SECONDS = 1.15;
	/** How high the light is as the item goes into the log book. */
	static final double LOG_BOOK_HEIGHT = 262;

	/** How many hearts open round you for a new pet. */
	static final int PET_HEARTS = 14;
	/** How many hearts there are for a pet you already have. */
	static final int AGAIN_HEARTS = 6;
	/** The time between two hearts, in seconds. */
	static final double HEART_GAP_SECONDS = 0.055;
	/** How far from you the hearts pop up, at size 1. */
	static final double HEART_REACH = 74;
	/** How high the hearts start. */
	static final double HEART_HEIGHT = 14;
	/** How fast the hearts drift out. */
	static final double HEART_SPEED_OUT = 9;
	/** How fast the hearts rise. */
	static final double HEART_SPEED_UP = 72;
	/** How quickly the air slows the hearts. */
	static final double HEART_DRAG = 0.5;
	/** How long a heart lasts, in seconds. */
	static final double HEART_SECONDS = 2.4;
	/** How big a new pet's hearts are. */
	static final double HEART_SIZE = 6.5;
	/** How big the hearts are for a pet you already have. */
	static final double AGAIN_HEART_SIZE = 5;
	/** How strong the hearts are for a pet you already have. */
	static final double AGAIN_HEART_STRENGTH = 0.75;
	/** How far a heart sways, in pixels. */
	static final double HEART_SWAY = 5;
	/** How big the glint is where a heart pops up. */
	static final double HEART_GLINT_SIZE = 7;
	/** How long that glint lasts, in seconds. */
	static final double HEART_GLINT_SECONDS = 0.35;
	/** How white the glints and puffs of a pet are. */
	static final double PET_PALE = 0.8;
	/** How far the glow under you reaches for a new pet, at size 1. */
	static final double PET_GLOW_REACH = 150;
	/** How far it reaches for a pet you already have, as a share of that. */
	static final double AGAIN_GLOW_SHARE = 0.6;
	/** How long that glow lasts, in seconds. */
	static final double PET_GLOW_SECONDS = 2.6;
	/** How strong that glow is for a new pet. */
	static final double PET_GLOW_STRENGTH = 0.6;
	/** How strong that glow is for a pet you already have. */
	static final double AGAIN_GLOW_STRENGTH = 0.35;
	/** How wide the ring of a new pet starts. */
	static final double PET_RING_START = 20;
	/** How far the ring of a new pet opens, at size 1. */
	static final double PET_RING_END = 180;
	/** How long the ring of a new pet takes, in seconds. */
	static final double PET_RING_SECONDS = 1.4;

	/** The big heart starts to be drawn after this many seconds. */
	static final double BIG_HEART_AFTER = 0.8;
	/** How many points of light draw the big heart. */
	static final int BIG_HEART_POINTS = 34;
	/** The time between two of those points, in seconds. */
	static final double BIG_HEART_GAP = 0.014;
	/** How high the middle of the big heart is. */
	static final double BIG_HEART_HEIGHT = 305;
	/** How big the big heart's outline is, at size 1. */
	static final double BIG_HEART_SCALE = 2.9;
	/** How fast the big heart rises. */
	static final double BIG_HEART_RISE = 9;
	/** How long the first of those points lasts, in seconds. */
	static final double BIG_HEART_SECONDS = 1.9;
	/** Each point lasts this much less than the one before, in seconds, so they go out nearly together. */
	static final double BIG_HEART_LESS = 0.012;
	/** How big those points are. */
	static final double BIG_HEART_POINT_SIZE = 2.9;
	/** How white those points are. */
	static final double BIG_HEART_WHITE = 0.25;
	/** The heart in the middle comes this long after the outline starts, in seconds. */
	static final double MIDDLE_HEART_AFTER = 0.5;
	/** How long the heart in the middle lasts, in seconds. */
	static final double MIDDLE_HEART_SECONDS = 1.6;
	/** How big the heart in the middle is, at size 1. */
	static final double MIDDLE_HEART_SIZE = 14;
	/** How many glints twinkle round the big heart. */
	static final int BIG_HEART_GLINTS = 12;
	/** How far those glints reach. */
	static final double BIG_HEART_GLINT_REACH = 70;
	/** How far above and below the big heart's middle those glints are. */
	static final double BIG_HEART_GLINT_HEIGHT = 50;
	/** Those glints start within this many seconds. */
	static final double BIG_HEART_GLINT_SECONDS = 0.9;

	/** How long the light gathers round a pet before it appears, in seconds. */
	static final double ARRIVE_BUILD_SECONDS = 0.35;
	/** How big that build-up is, as a share of a drop's. */
	static final double ARRIVE_BUILD_SIZE = 0.8;
	/** The puff comes after this many seconds. */
	static final double ARRIVE_PUFF_AFTER = 0.4;
	/** How high the flash on the pet is. */
	static final double ARRIVE_FLASH_HEIGHT = 30;
	/** How big the flash on the pet is, at size 1. */
	static final double ARRIVE_FLASH_SIZE = 34;
	/** How long the flash on the pet lasts, in seconds. */
	static final double ARRIVE_FLASH_SECONDS = 0.45;
	/** How far the ring round the pet opens, at size 1. */
	static final double ARRIVE_RING_END = 130;
	/** How long the ring round the pet takes, in seconds. */
	static final double ARRIVE_RING_SECONDS = 0.9;
	/** How many puffs roll out from the pet. */
	static final int ARRIVE_PUFFS = 9;
	/** How far from the pet the puffs start. */
	static final double ARRIVE_PUFF_REACH = 20;
	/** How fast the puffs roll out. */
	static final double ARRIVE_PUFF_SPEED = 80;
	/** How long the puffs last, in seconds. */
	static final double ARRIVE_PUFF_SECONDS = 1.1;
	/** How big a puff gets. */
	static final double ARRIVE_PUFF_SIZE = 28;
	/** How strong the puffs are. */
	static final double ARRIVE_PUFF_STRENGTH = 0.32;
	/** How many hearts rise from the pet. */
	static final int ARRIVE_HEARTS = 7;
	/** The time between two of those hearts, in seconds. */
	static final double ARRIVE_HEART_GAP = 0.12;
	/** How far from the pet's middle those hearts start. */
	static final double ARRIVE_HEART_REACH = 34;
	/** How high those hearts start. */
	static final double ARRIVE_HEART_HEIGHT = 62;
	/** How fast those hearts rise. */
	static final double ARRIVE_HEART_SPEED = 56;
	/** How quickly the air slows those hearts. */
	static final double ARRIVE_HEART_DRAG = 0.4;
	/** How long those hearts last, in seconds. */
	static final double ARRIVE_HEART_SECONDS = 1.8;
	/** How big those hearts are. */
	static final double ARRIVE_HEART_SIZE = 6;

	/** How many points of light close the ring for the collection log. */
	static final int LOG_POINTS = 32;
	/** The first point comes after this many seconds. */
	static final double LOG_POINTS_AFTER = 0.1;
	/** The ring is closed this long before the log shuts, in seconds. */
	static final double LOG_POINTS_SPARE = 0.15;
	/** The points go out together, this long after the log shuts, in seconds. */
	static final double LOG_POINTS_LINGER = 0.35;
	/** How far from you the points are, at size 1. */
	static final double LOG_POINT_REACH = 78;
	/** How high the points are. */
	static final double LOG_POINT_HEIGHT = 4;
	/** How big the points are. */
	static final double LOG_POINT_SIZE = 2.8;
	/** One in this many points also gets a glint. */
	static final int LOG_GLINT_EVERY = 4;
	/** How big such a glint is. */
	static final double LOG_GLINT_SIZE = 8;
	/** How long such a glint lasts, in seconds. */
	static final double LOG_GLINT_SECONDS = 0.4;
	/** How far the gold glow under you reaches, at size 1. */
	static final double LOG_GLOW_REACH = 130;
	/** How long the gold glow lasts, in seconds. */
	static final double LOG_GLOW_SECONDS = 3;
	/** How strong the gold glow is. */
	static final double LOG_GLOW_STRENGTH = 0.5;
	/** How big the flash is as the item goes in, at size 1. */
	static final double LOG_FLASH_SIZE = 34;
	/** How long that flash lasts, in seconds. */
	static final double LOG_FLASH_SECONDS = 0.5;
	/** How big the star is as the item goes in. */
	static final double LOG_STAR_SIZE = 24;
	/** How long that star lasts, in seconds. */
	static final double LOG_STAR_SECONDS = 0.6;
	/** How far the outer ring opens, at size 1. */
	static final double LOG_RING_END = 175;
	/** How long the outer ring takes, in seconds. */
	static final double LOG_RING_SECONDS = 0.9;
	/** How strong the outer ring is. */
	static final double LOG_RING_STRENGTH = 0.95;
	/** How thick the outer ring is, in pixels. */
	static final double LOG_RING_LINE = 2.4;
	/** How narrow the inner ring gets. */
	static final double LOG_INNER_END = 6;
	/** How long the inner ring takes, in seconds. */
	static final double LOG_INNER_SECONDS = 0.5;
	/** How strong the inner ring is. */
	static final double LOG_INNER_STRENGTH = 0.6;
	/** How many motes the crown over the log has. */
	static final int LOG_CROWN_MOTES = 18;
	/** How hard that crown is thrown out, as a share of Beacon's. */
	static final double LOG_CROWN_FORCE = 0.8;
	/** How many glints twinkle round the log. */
	static final int LOG_TWINKLES = 12;
	/** How far those glints reach, at size 1. */
	static final double LOG_TWINKLE_REACH = 70;
	/** The lowest of those glints. */
	static final double LOG_TWINKLE_LOWEST = 200;
	/** The highest of those glints. */
	static final double LOG_TWINKLE_HIGHEST = 310;
	/** Those glints start within this many seconds. */
	static final double LOG_TWINKLE_SECONDS = 1.3;

	/** The small pieces everything is made of. */
	private final HdBits bits;
	/** Drops' own lights. */
	private final Lights lights;
	/** For what comes a moment later. */
	private final Cues cues;
	/** Where you are. */
	private final You you;
	/** The drop styles, for their build-up. */
	private final HdCelebrations celebrations;
	/** Knows which way is sideways on screen, for the big heart. */
	private final HdPainter painter;

	/**
	 * WHAT: Sets up the moments.
	 * FUNCTION: Stores where the pieces go.
	 * WHY: Made once by HdShow.
	 * PRE: Nothing is null.
	 * POST: Every moment is ready to play.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException when something is missing.
	 */
	HdMoments(HdBits bits, Lights lights, Cues cues, You you, HdCelebrations celebrations, HdPainter painter)
	{
		this.bits = Checks.notNull(bits, "bits");
		this.lights = Checks.notNull(lights, "lights");
		this.cues = Checks.notNull(cues, "cues");
		this.you = Checks.notNull(you, "you");
		this.celebrations = Checks.notNull(celebrations, "celebrations");
		this.painter = Checks.notNull(painter, "painter");
	}

	/**
	 * WHAT: A pet drop: hearts open round you like a flower, and for a new pet one big heart is drawn above you.
	 * FUNCTION: The hearts pop up one after another round the circle, each with a glint, and float off. A pet you
	 * already have gets six smaller, fainter hearts and nothing else.
	 * WHY: A new pet is the best drop there is. One you already have deserves a kind nod, not a party.
	 * PRE: Client thread, and You is up to date. size is above 0.
	 * POST: The glow is added and the hearts wait for their turn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void pet(int rgb, double size, boolean again)
	{
		int hearts = again ? AGAIN_HEARTS : PET_HEARTS;
		int pale = HdBits.paler(rgb, PET_PALE);
		bits.glow(you.getX(), you.getY(), PET_GLOW_REACH * size * (again ? AGAIN_GLOW_SHARE : 1), PET_GLOW_SECONDS,
			again ? AGAIN_GLOW_STRENGTH : PET_GLOW_STRENGTH, HdLook.Envelope.SWELL, rgb);
		for (int i = 0; i < hearts; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / hearts;
			cues.after(i * HEART_GAP_SECONDS, () ->
			{
				double x = you.getX() + Math.cos(angle) * HEART_REACH * size;
				double y = you.getY() + Math.sin(angle) * HEART_REACH * size;
				lights.add(new HeartLight(x, y, HEART_HEIGHT, angle, HEART_SPEED_OUT, HEART_SPEED_UP, HEART_DRAG,
					HEART_SECONDS, again ? AGAIN_HEART_SIZE : HEART_SIZE, HEART_SWAY, again ? AGAIN_HEART_STRENGTH : 1,
					rgb, bits.between(0, Particles.FULL_CIRCLE)));
				bits.glint(x, y, HEART_HEIGHT, HEART_GLINT_SECONDS, HEART_GLINT_SIZE, 0, pale);
			});
		}
		if (!again)
		{
			bits.ring(you.getX(), you.getY(), PET_RING_START, PET_RING_END * size, PET_RING_SECONDS,
				HdCelebrations.RING_STRENGTH, HdCelebrations.RING_LINE, rgb);
			cues.after(BIG_HEART_AFTER, () -> bigHeart(rgb, size));
		}
	}

	/**
	 * WHAT: Points of light that draw one big heart above you, with a heart in its middle.
	 * FUNCTION: The points follow the well-known heart curve. They're laid out along the camera's sideways direction,
	 * so the heart faces you from any side.
	 * WHY: The high point of a new pet.
	 * PRE: Client thread. The painter knows the camera's side.
	 * POST: The points and the middle heart wait for their turn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void bigHeart(int rgb, double size)
	{
		double sideX = painter.getSideX();
		double sideY = painter.getSideY();
		double scale = BIG_HEART_SCALE * size;
		int outline = HdBits.paler(rgb, BIG_HEART_WHITE);
		for (int i = 0; i < BIG_HEART_POINTS; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / BIG_HEART_POINTS;
			double across = heartAcross(angle) * scale;
			double up = heartUp(angle) * scale;
			double life = BIG_HEART_SECONDS - i * BIG_HEART_LESS;
			cues.after(i * BIG_HEART_GAP, () -> bits.point(you.getX() + sideX * across, you.getY() + sideY * across,
				BIG_HEART_HEIGHT + up, BIG_HEART_RISE, life, BIG_HEART_POINT_SIZE, outline));
		}
		cues.after(MIDDLE_HEART_AFTER, () ->
		{
			lights.add(new HeartLight(you.getX(), you.getY(), BIG_HEART_HEIGHT, 0, 0, BIG_HEART_RISE, 0,
				MIDDLE_HEART_SECONDS, MIDDLE_HEART_SIZE * size, 0, 1, rgb, 0));
			bits.twinkle(you.getX(), you.getY(), BIG_HEART_GLINTS, BIG_HEART_GLINT_REACH,
				BIG_HEART_HEIGHT - BIG_HEART_GLINT_HEIGHT, BIG_HEART_HEIGHT + BIG_HEART_GLINT_HEIGHT,
				BIG_HEART_GLINT_SECONDS, HdBits.paler(rgb, PET_PALE));
		});
	}

	/**
	 * WHAT: How far to the side the heart curve is at an angle.
	 * FUNCTION: 16 sin^3(angle), the usual formula for a heart.
	 * WHY: Together with heartUp() it draws the outline.
	 * PRE: angle is in radians.
	 * POST: Nothing changes.
	 * RETURN: -16 to 16
	 * THROWS: Nothing.
	 */
	static double heartAcross(double angle)
	{
		double sine = Math.sin(angle);
		return 16 * sine * sine * sine;
	}

	/**
	 * WHAT: How high the heart curve is at an angle.
	 * FUNCTION: 13 cos(angle) - 5 cos(2 angle) - 2 cos(3 angle) - cos(4 angle), the usual formula for a heart.
	 * WHY: Together with heartAcross() it draws the outline.
	 * PRE: angle is in radians.
	 * POST: Nothing changes.
	 * RETURN: about -17 at the point up to 12 at the bumps
	 * THROWS: Nothing.
	 */
	static double heartUp(double angle)
	{
		return 13 * Math.cos(angle) - 5 * Math.cos(2 * angle) - 2 * Math.cos(3 * angle) - Math.cos(4 * angle);
	}

	/**
	 * WHAT: Your new pet appearing: light gathers round it, then a soft puff and rising hearts.
	 * FUNCTION: A short build-up like a drop's, then a flash, a ring, pale puffs and seven hearts one after another.
	 * WHY: The game has already put the pet there, so the light comes to the pet instead of hiding it.
	 * PRE: Client thread. (x, y) is where the pet stands. size is above 0.
	 * POST: The build-up starts and the rest waits.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void petArrives(double x, double y, int rgb, double size)
	{
		celebrations.gather(x, y, rgb, size * ARRIVE_BUILD_SIZE, 1, ARRIVE_BUILD_SECONDS);
		cues.after(ARRIVE_PUFF_AFTER, () ->
		{
			bits.flash(x, y, ARRIVE_FLASH_HEIGHT, ARRIVE_FLASH_SECONDS, ARRIVE_FLASH_SIZE * size, 1, rgb);
			bits.ring(x, y, HdCelebrations.RING_START, ARRIVE_RING_END * size, ARRIVE_RING_SECONDS,
				HdCelebrations.RING_STRENGTH, HdCelebrations.RING_LINE, rgb);
			bits.puffRing(x, y, ARRIVE_PUFFS, ARRIVE_PUFF_REACH * size, ARRIVE_PUFF_SPEED * size, ARRIVE_PUFF_SECONDS,
				ARRIVE_PUFF_SIZE * size, ARRIVE_PUFF_STRENGTH, HdBits.paler(rgb, PET_PALE));
			for (int i = 0; i < ARRIVE_HEARTS; i++)
			{
				double angle = i * Particles.FULL_CIRCLE / ARRIVE_HEARTS;
				double startX = x + Math.cos(angle) * ARRIVE_HEART_REACH * size;
				double startY = y + Math.sin(angle) * ARRIVE_HEART_REACH * size;
				cues.after(i * ARRIVE_HEART_GAP, () -> lights.add(new HeartLight(startX, startY, ARRIVE_HEART_HEIGHT,
					angle, 0, ARRIVE_HEART_SPEED, ARRIVE_HEART_DRAG, ARRIVE_HEART_SECONDS, ARRIVE_HEART_SIZE * size,
					HEART_SWAY, 1, rgb, bits.between(0, Particles.FULL_CIRCLE))));
			}
		});
	}

	/**
	 * WHAT: The light of a new collection log slot: a ring of points closes round you, then a burst as the
	 * item goes in.
	 * FUNCTION: The points light up one after another so the ring is closed just as the log shuts, and all go out
	 * together. shut() plays the burst. HdItems shows the book and the item.
	 * WHY: Closing the ring says "one more filled in", which is what a collection log is about.
	 * PRE: Client thread, and You is up to date. size is above 0.
	 * POST: The glow is added and the rest waits.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void log(int rgb, double size)
	{
		bits.glow(you.getX(), you.getY(), LOG_GLOW_REACH * size, LOG_GLOW_SECONDS, LOG_GLOW_STRENGTH,
			HdLook.Envelope.SWELL, rgb);
		for (int i = 0; i < LOG_POINTS; i++)
		{
			double angle = i * Particles.FULL_CIRCLE / LOG_POINTS;
			double wait = (double) i / LOG_POINTS * (LOG_SHUT_SECONDS - LOG_POINTS_SPARE);
			boolean glints = i % LOG_GLINT_EVERY == 0;
			cues.after(LOG_POINTS_AFTER + wait, () ->
			{
				double x = you.getX() + Math.cos(angle) * LOG_POINT_REACH * size;
				double y = you.getY() + Math.sin(angle) * LOG_POINT_REACH * size;
				bits.point(x, y, LOG_POINT_HEIGHT, 0, LOG_SHUT_SECONDS + LOG_POINTS_LINGER - wait, LOG_POINT_SIZE, rgb);
				if (glints)
				{
					bits.glint(x, y, LOG_POINT_HEIGHT, LOG_GLINT_SECONDS, LOG_GLINT_SIZE, 0, HdBits.GOLD_GLINT_RGB);
				}
			});
		}
		cues.after(LOG_SHUT_SECONDS, () -> shut(rgb, size));
	}

	/**
	 * WHAT: The burst as the item goes into the log.
	 * FUNCTION: A flash, a star and a crown of light at the book, and two rings at your feet: one opens, one closes.
	 * WHY: Marks the moment the slot is filled.
	 * PRE: Client thread.
	 * POST: The pieces are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void shut(int rgb, double size)
	{
		double x = you.getX();
		double y = you.getY();
		bits.flash(x, y, LOG_BOOK_HEIGHT, LOG_FLASH_SECONDS, LOG_FLASH_SIZE * size, 1, rgb);
		bits.glint(x, y, LOG_BOOK_HEIGHT, LOG_STAR_SECONDS, LOG_STAR_SIZE, HdCelebrations.STAR_SPIN,
			HdBits.GOLD_GLINT_RGB);
		bits.ring(x, y, LOG_POINT_REACH * size, LOG_RING_END * size, LOG_RING_SECONDS, LOG_RING_STRENGTH,
			LOG_RING_LINE, rgb);
		bits.ring(x, y, LOG_POINT_REACH * size, LOG_INNER_END, LOG_INNER_SECONDS, LOG_INNER_STRENGTH,
			HdCelebrations.RING_LINE, HdBits.GOLD_GLINT_RGB);
		bits.crown(x, y, LOG_BOOK_HEIGHT, LOG_CROWN_MOTES, size, LOG_CROWN_FORCE, rgb, HdBits.GOLD_GLINT_RGB);
		bits.twinkle(x, y, LOG_TWINKLES, LOG_TWINKLE_REACH * size, LOG_TWINKLE_LOWEST, LOG_TWINKLE_HIGHEST,
			LOG_TWINKLE_SECONDS, HdBits.GOLD_GLINT_RGB);
	}
}
