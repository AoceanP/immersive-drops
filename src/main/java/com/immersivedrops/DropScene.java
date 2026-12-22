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

/**
 * WHAT: Everything a drop's HD celebration needs to know: where the loot is, its colour, how big and how good it is.
 * FUNCTION: Set once when the drop lands and never changed.
 * WHY: Passing one thing around beats passing six numbers to every method.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class DropScene
{
	/** Where the loot landed, east, in local units. */
	final double lootX;
	/** Where the loot landed, north, in local units. */
	final double lootY;
	/** The drop's colour, 0xRRGGBB. */
	final int rgb;
	/** How big it all is: the Effect size setting times the tier's own size. */
	final double size;
	/** The Effect size setting on its own, for how many coins there are. */
	final double amount;
	/** How good the drop is: 0 for good, 1 for great, 2 for huge. */
	final int step;

	/**
	 * WHAT: Notes everything about one drop.
	 * FUNCTION: Stores the numbers after checking them.
	 * WHY: Made by the plugin the moment a drop lands.
	 * PRE: size and amount are above 0; step is 0, 1 or 2.
	 * POST: The scene is ready to play.
	 * RETURN: Nothing (a constructor).
	 * THROWS: IllegalArgumentException when a number is out of range.
	 */
	DropScene(double lootX, double lootY, int rgb, double size, double amount, int step)
	{
		this.lootX = Checks.finite(lootX, "lootX");
		this.lootY = Checks.finite(lootY, "lootY");
		this.rgb = rgb;
		this.size = Checks.above(size, 0, "size");
		this.amount = Checks.above(amount, 0, "amount");
		this.step = Checks.inRange(step, 0, Drops.Tier.HUGE.step(), "step");
	}
}
