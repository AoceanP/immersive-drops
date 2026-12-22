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
import com.immersivedrops.kit.paint.Fades;
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.particles.PathMemory;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * WHAT: A point of light that follows a path and leaves a fading trail behind it.
 * FUNCTION: Each kind says where it is in place(). After that its spot is remembered, and drawAir() paints the trail
 * through the remembered spots with a bright light at the front.
 * WHY: The build-up, the ribbons, the lights round the item and the comet all draw this way and only move differently.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
abstract class TrailedLight extends Light
{
	/** How far east it is now. */
	protected double x;
	/** How far north it is now. */
	protected double y;
	/** How high above the ground it is now. */
	protected double z;
	/** Its colour, 0xRRGGBB. */
	protected final int rgb;
	/** How big the light at the front is. */
	protected final double size;
	/** Where it has been, for the trail. */
	protected final PathMemory path;
	/** How wide the trail is at the front. */
	private final double line;
	/** How strong the trail is next to the light, 0 to 1. */
	private final double trailStrength;
	/** It has faded in fully by this share of its life. */
	private final double fadeInBy;
	/** It starts to fade out at this share of its life. */
	private final double fadeOutFrom;

	/**
	 * WHAT: Sets up a light with a trail.
	 * FUNCTION: Stores its looks and makes an empty path that holds the given number of spots.
	 * WHY: Every kind passes its own numbers.
	 * PRE: life is above 0; spots is what PathMemory allows; the fades are shares of its life.
	 * POST: The light has no trail yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when a number is out of range.
	 */
	TrailedLight(double life, int rgb, double size, double line, int spots, double trailStrength, double fadeInBy,
		double fadeOutFrom)
	{
		super(life);
		this.rgb = rgb;
		this.size = Checks.notNegative(size, "size");
		this.line = Checks.notNegative(line, "line");
		this.path = new PathMemory(spots);
		this.trailStrength = trailStrength;
		this.fadeInBy = fadeInBy;
		this.fadeOutFrom = fadeOutFrom;
	}

	/**
	 * WHAT: Works out where the light is now.
	 * FUNCTION: Each kind sets x, y and z from progress() or age().
	 * WHY: The path is the only thing that differs between them.
	 * PRE: age() is up to date.
	 * POST: x, y and z are set.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	abstract void place();

	/**
	 * WHAT: Moves the light and remembers its spot.
	 * FUNCTION: place() sets the spot, then the path records it.
	 * WHY: The trail is drawn through those spots.
	 * PRE: age() is up to date.
	 * POST: The trail reaches the new spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void move(double dt)
	{
		place();
		path.record(x, y, z, age());
	}

	/**
	 * WHAT: Draws the trail and the light at its front.
	 * FUNCTION: Finds the light on screen, then paints the trail and the light, both faded in and out over its life.
	 * WHY: The shared look of every light with a trail.
	 * PRE: move() ran at least once.
	 * POST: The light is painted, unless it's off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	void drawAir(Graphics2D g, HdPainter painter)
	{
		Point2D at = painter.project(x, y, z);
		if (at == null)
		{
			return;
		}
		double strength = Fades.fade(progress(), fadeInBy, fadeOutFrom);
		double scale = painter.scaleAt(x, y, z, at.getX(), at.getY());
		painter.trace(g, path, at.getX(), at.getY(), line * scale, rgb, strength * trailStrength);
		painter.light(g, at.getX(), at.getY(), size * scale, rgb, strength);
	}
}
