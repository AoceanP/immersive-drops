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
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.particles.Particles;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Every light Drops is drawing in the HD look.
 * FUNCTION: add() takes a light in, update() moves them all and removes the finished ones, and drawGround() and
 * drawAir() paint them.
 * WHY: One place keeps the limit and makes sure one bad light can't stop the others.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing from update() and the draw methods; a failing light is taken out.
 */
final class Lights
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Lights.class);
	/** The most lights at once, so a pile of drops can never slow the game down. */
	static final int MAX_LIGHTS = 400;

	/** The lights being drawn, oldest first. */
	private final List<Light> live = new ArrayList<>();

	/**
	 * WHAT: Adds a light.
	 * FUNCTION: Puts it at the end of the list, unless MAX_LIGHTS are there already.
	 * WHY: Celebrations add their pieces through this.
	 * PRE: light isn't null.
	 * POST: The light is drawn from the next frame.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException without a light.
	 */
	void add(Light light)
	{
		Checks.notNull(light, "light");
		if (live.size() < MAX_LIGHTS)
		{
			live.add(light);
		}
	}

	/**
	 * WHAT: Moves every light on by one frame.
	 * FUNCTION: The step is at most Particles.MAX_STEP, the same as for the particles. Lights whose time is
	 * up are removed.
	 * WHY: Called once a frame.
	 * PRE: Client thread. dt is in seconds.
	 * POST: Only lights that still have time left remain.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		each("move", light -> light.advance(step));
		live.removeIf(Light::isOver);
	}

	/**
	 * WHAT: Draws what lies on the ground.
	 * FUNCTION: Calls drawGround() on each light.
	 * WHY: The ground goes first, under everything in the air.
	 * PRE: Client thread, while the overlay draws.
	 * POST: Every ground part is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void drawGround(Graphics2D g, HdPainter painter)
	{
		each("draw", light -> light.drawGround(g, painter));
	}

	/**
	 * WHAT: Draws what's in the air.
	 * FUNCTION: Calls drawAir() on each light.
	 * WHY: Comes after the ground, so beams and hearts sit on top.
	 * PRE: Client thread, while the overlay draws.
	 * POST: Every part in the air is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void drawAir(Graphics2D g, HdPainter painter)
	{
		each("draw", light -> light.drawAir(g, painter));
	}

	/**
	 * WHAT: Does one thing with every light.
	 * FUNCTION: Goes through the list and catches errors one light at a time. A light that fails is removed.
	 * WHY: One light that goes wrong mustn't stop the rest, or fail again on every frame.
	 * PRE: what says what is being done, for the log.
	 * POST: Every light had its turn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void each(String what, Consumer<Light> job)
	{
		List<Light> failed = null;
		for (Light light : live)
		{
			try
			{
				job.accept(light);
			}
			catch (RuntimeException e)
			{
				LOG.debug("Could not {} a {}, so it was removed", what, light.getClass().getSimpleName(), e);
				failed = failed == null ? new ArrayList<>() : failed;
				failed.add(light);
			}
		}
		if (failed != null)
		{
			live.removeAll(failed);
		}
	}

	/**
	 * WHAT: The lights being drawn.
	 * FUNCTION: A view of the list that can't be changed.
	 * WHY: The overlay asks whether there's anything to draw, and tests look at what was added.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the lights, oldest first
	 * THROWS: Nothing.
	 */
	List<Light> getLive()
	{
		return Collections.unmodifiableList(live);
	}

	/**
	 * WHAT: Removes every light.
	 * FUNCTION: Empties the list.
	 * WHY: For logging out, changing area and switching looks.
	 * PRE: Client thread.
	 * POST: getLive() is empty.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		live.clear();
	}
}
