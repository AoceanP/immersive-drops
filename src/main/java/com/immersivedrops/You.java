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
 * WHAT: Where you're standing, kept up to date every frame.
 * FUNCTION: The overlay calls moveTo() with your live position before anything of the HD look moves. Coins, ribbons,
 * the log book and the messages all read it instead of remembering where you were.
 * WHY: You often walk off while a celebration plays. It should come along with you, not stay behind.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class You
{
	/** How far east you are, in local units. */
	private double x;
	/** How far north you are, in local units. */
	private double y;

	/**
	 * WHAT: Notes where you are now.
	 * FUNCTION: Stores both numbers.
	 * WHY: Called every frame, and once more as a celebration starts.
	 * PRE: Client thread. Both numbers are local units in the world view the celebration plays in.
	 * POST: getX() and getY() give the new spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void moveTo(double newX, double newY)
	{
		x = newX;
		y = newY;
	}

	/**
	 * WHAT: How far east you are.
	 * FUNCTION: return x;
	 * WHY: Everything that follows you needs it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: local units
	 * THROWS: Nothing.
	 */
	double getX()
	{
		return x;
	}

	/**
	 * WHAT: How far north you are.
	 * FUNCTION: return y;
	 * WHY: Everything that follows you needs it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: local units
	 * THROWS: Nothing.
	 */
	double getY()
	{
		return y;
	}
}
