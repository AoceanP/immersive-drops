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
import com.immersivedrops.kit.hd.HdKind;
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.particles.Particle;
import com.immersivedrops.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * WHAT: Takes a coin that's lying on the ground and streams it into you.
 * FUNCTION: The kit throws, bounces and draws the coin. Once it has rested long enough, this takes over: it lifts
 * the coin off and moves it to your chest, wherever you are by then, with a trail behind it and a small flash when
 * it gets there.
 * WHY: Coins that end up with you feel like yours. The kit can't do this, so the coin is moved from here each frame,
 * after the kit has moved everything.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HomingCoin extends Light
{
	/** The longest a coin can be around, in seconds, resting and flying together. */
	static final double LONGEST_LIFE = 9;
	/** How high up on you the coins go in: your chest. */
	static final double CHEST_HEIGHT = 95;
	/** How far the coin lifts above a straight line on its way. */
	static final double LIFT_HEIGHT = 46;
	/** The flight is FLIGHT_SQUARE * u^2 - FLIGHT_CUBE * u^3: it lifts off slowly, then rushes in. */
	static final double FLIGHT_SQUARE = 2.2;
	/** The u^3 part of the flight. */
	static final double FLIGHT_CUBE = 1.2;
	/** How fast it flips on its way, in radians a second. */
	static final double FLIP_RATE = 15;
	/** How many spots its trail remembers. */
	static final int TRAIL_SPOTS = 9;
	/** How wide its trail is. */
	static final double TRAIL_WIDTH = 2.2;
	/** How strong its trail is. */
	static final double TRAIL_STRENGTH = 0.5;
	/** The trail has faded in this long after lift-off, in seconds. */
	static final double TRAIL_FADE_IN = 0.15;
	/** The coin's own time runs out this long after it arrives, so it doesn't fade on the way, in seconds. */
	static final double SPARE_SECONDS = 0.6;

	/** The coin itself. */
	private final Particle<HdKind> coin;
	/** Where you are. */
	private final You you;
	/** For the flash when it arrives. */
	private final HdBits bits;
	/** When it lifts off, in seconds after it was thrown. */
	private final double liftOff;
	/** How long the flight to you takes, in seconds. */
	private final double flight;
	/** Whether it's on its way to you. */
	private boolean flying;
	/** Whether it has reached you. */
	private boolean arrived;
	/** Where it lifted off, east. */
	private double fromX;
	/** Where it lifted off, north. */
	private double fromY;
	/** How high it was when it lifted off. */
	private double fromZ;

	/**
	 * WHAT: Takes charge of one coin.
	 * FUNCTION: Stores the coin, where it's headed and when it lifts off.
	 * WHY: HdBits makes the coin; this gives it its second half.
	 * PRE: coin, you and bits aren't null; flight is above 0.
	 * POST: The coin rests until liftOff.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException when something is missing, IllegalArgumentException when flight isn't above 0.
	 */
	HomingCoin(Particle<HdKind> coin, You you, HdBits bits, double liftOff, double flight)
	{
		super(LONGEST_LIFE);
		this.coin = Checks.notNull(coin, "coin");
		this.you = Checks.notNull(you, "you");
		this.bits = Checks.notNull(bits, "bits");
		this.liftOff = Checks.notNegative(liftOff, "liftOff");
		this.flight = Checks.above(flight, 0, "flight");
	}

	/**
	 * WHAT: Whether it's done.
	 * FUNCTION: True once the coin has reached you, or its time is up.
	 * WHY: Lights removes it then.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when it's over
	 * THROWS: Nothing.
	 */
	@Override
	boolean isOver()
	{
		return arrived || super.isOver();
	}

	/**
	 * WHAT: Waits, then flies the coin to you.
	 * FUNCTION: Before liftOff it does nothing. After that it sets the coin's spot itself, and at the end flashes and
	 * ends the coin.
	 * WHY: See the class.
	 * PRE: The kit has already moved the coin this frame.
	 * POST: The coin is at its new spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void move(double dt)
	{
		if (age() < liftOff)
		{
			return;
		}
		if (!flying)
		{
			takeOff();
		}
		double u = Motion.clamp((age() - liftOff) / flight);
		double gone = u * u * (FLIGHT_SQUARE - FLIGHT_CUBE * u);
		coin.x = Motion.lerp(fromX, you.getX(), gone);
		coin.y = Motion.lerp(fromY, you.getY(), gone);
		coin.z = Motion.lerp(fromZ, CHEST_HEIGHT, gone) + Math.sin(u * Math.PI) * LIFT_HEIGHT;
		if (u >= 1)
		{
			arrived = true;
			coin.life = coin.age;
			bits.coinArrives(you.getX(), you.getY(), CHEST_HEIGHT);
		}
	}

	/**
	 * WHAT: Lifts the coin off the ground.
	 * FUNCTION: Notes where it is, then stops the kit from moving it: no speed, no weight and no resting on the ground.
	 * WHY: From here on move() decides where it is.
	 * PRE: The coin has been thrown.
	 * POST: flying is true and the coin has an empty trail.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void takeOff()
	{
		flying = true;
		fromX = coin.x;
		fromY = coin.y;
		fromZ = Math.max(0, coin.z);
		coin.vx = 0;
		coin.vy = 0;
		coin.vz = 0;
		coin.gravity = 0;
		coin.airDrag = 0;
		coin.grounded = false;
		coin.settles = false;
		coin.spin = 0;
		coin.flipRate = FLIP_RATE;
		coin.path = new PathMemory(TRAIL_SPOTS);
		coin.life = coin.age + flight + SPARE_SECONDS;
	}

	/**
	 * WHAT: Draws the trail behind a flying coin.
	 * FUNCTION: A ribbon through where the coin has been. The kit draws the coin itself.
	 * WHY: Drawn with the ground, so the coin always sits on top of its own trail.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The trail is painted, unless the coin rests or is off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawGround(Graphics2D g, HdPainter painter)
	{
		Point2D at = flying ? painter.project(coin.x, coin.y, coin.z) : null;
		if (at == null)
		{
			return;
		}
		double scale = painter.scaleAt(coin.x, coin.y, coin.z, at.getX(), at.getY());
		double strength = TRAIL_STRENGTH * Motion.clamp((age() - liftOff) / TRAIL_FADE_IN);
		painter.trace(g, coin.path, at.getX(), at.getY(), TRAIL_WIDTH * scale, HdBits.GOLD_RGB, strength);
	}
}
