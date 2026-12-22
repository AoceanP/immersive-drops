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
import com.immersivedrops.kit.paint.HdPainter;
import java.awt.Graphics2D;

/**
 * WHAT: One piece of the HD look that Drops draws itself, such as a beam, a ribbon or a heart.
 * FUNCTION: Each kind of light extends this. advance() moves its age on and calls move(); drawGround() and drawAir()
 * paint it. Lights keeps them all and removes the ones whose time is up.
 * WHY: The kit has the pieces every plugin shares. These belong to Drops alone, so they live here and not in the kit.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
abstract class Light
{
	/** How long it lasts, in seconds. */
	private final double life;
	/** How long it has been around, in seconds. */
	private double age;

	/**
	 * WHAT: Sets up a light.
	 * FUNCTION: Stores how long it lasts.
	 * WHY: Every kind of light has a set life.
	 * PRE: life is above 0.
	 * POST: The light is at age 0.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when life isn't above 0.
	 */
	Light(double life)
	{
		this.life = Checks.above(life, 0, "life");
	}

	/**
	 * WHAT: Moves the light on by one frame.
	 * FUNCTION: Adds dt to its age, then calls move().
	 * WHY: Every light ages the same way; only how it moves differs.
	 * PRE: dt is 0 or more, in seconds.
	 * POST: The light is where it belongs at its new age.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	final void advance(double dt)
	{
		age += dt;
		move(dt);
	}

	/**
	 * WHAT: Puts the light where it belongs now.
	 * FUNCTION: Does nothing here; lights that move override it.
	 * WHY: Some lights, such as a beam, never move.
	 * PRE: age() is up to date.
	 * POST: The light is ready to draw.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void move(double dt)
	{
	}

	/**
	 * WHAT: Draws the part that lies on the ground.
	 * FUNCTION: Does nothing here; lights with a glow or ring on the ground override it.
	 * WHY: Everything on the ground is drawn before anything in the air, so it never covers it.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The ground part is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void drawGround(Graphics2D g, HdPainter painter)
	{
	}

	/**
	 * WHAT: Draws the part that's in the air.
	 * FUNCTION: Does nothing here; lights in the air override it.
	 * WHY: Some lights only lie on the ground.
	 * PRE: Client thread, while the overlay draws.
	 * POST: The part in the air is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void drawAir(Graphics2D g, HdPainter painter)
	{
	}

	/**
	 * WHAT: Whether the light's time is up.
	 * FUNCTION: True once its age reaches its life.
	 * WHY: Lights removes it then.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when it's over
	 * THROWS: Nothing.
	 */
	boolean isOver()
	{
		return age >= life;
	}

	/**
	 * WHAT: How long the light has been around.
	 * FUNCTION: return age;
	 * WHY: Some parts of a light run on seconds, not on a share of its life.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds
	 * THROWS: Nothing.
	 */
	final double age()
	{
		return age;
	}

	/**
	 * WHAT: How long the light lasts.
	 * FUNCTION: return life;
	 * WHY: Some lights work out how long they have left.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds
	 * THROWS: Nothing.
	 */
	final double life()
	{
		return life;
	}

	/**
	 * WHAT: How far through its life the light is.
	 * FUNCTION: Its age as a share of its life, never above 1.
	 * WHY: Most of its size, strength and path depend on this.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	final double progress()
	{
		return Motion.clamp(age / life);
	}

	/**
	 * WHAT: A curve that starts slowly and speeds up.
	 * FUNCTION: The progress times itself, after holding it between 0 and 1.
	 * WHY: Light being pulled in and things falling both pick up speed.
	 * PRE: progress is a number.
	 * POST: Nothing changes.
	 * RETURN: 0 to 1
	 * THROWS: Nothing.
	 */
	static double easeIn(double progress)
	{
		double u = Motion.clamp(progress);
		return u * u;
	}
}
