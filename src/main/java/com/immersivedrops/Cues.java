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
import com.immersivedrops.kit.particles.Particles;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: A list of things to do a moment from now, such as the next coin or the burst after the build-up.
 * FUNCTION: after() notes an action and when it's due. update() moves the clock on and runs whatever is due, in the
 * order it was due.
 * WHY: The kit has a list like this, but it holds 96 actions, and two huge drops on one tick already need about 150.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing from update(); a failing action is skipped.
 */
final class Cues
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(Cues.class);
	/** The most actions that can wait at once: enough for six huge drops on one tick. More than that are left out. */
	static final int MAX_WAITING = 512;

	/**
	 * WHAT: One action and when it's due.
	 * FUNCTION: Holds the time on the Cues clock and the action itself.
	 * WHY: update() compares the time with its clock.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Cue
	{
		/** When it's due, on the Cues clock, in seconds. */
		private final double due;
		/** What to do then. */
		private final Runnable action;

		/**
		 * WHAT: Notes an action and its time.
		 * FUNCTION: Stores both.
		 * WHY: Used by after().
		 * PRE: action isn't null.
		 * POST: The cue is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		private Cue(double due, Runnable action)
		{
			this.due = due;
			this.action = action;
		}
	}

	/** What's waiting, soonest first. */
	private final List<Cue> waiting = new ArrayList<>();
	/** Seconds of celebration time that have gone by. */
	private double clock;

	/**
	 * WHAT: Does something a moment from now.
	 * FUNCTION: Puts the action in the list after everything that's due at the same time or sooner, so the list stays
	 * in order. A full list leaves it out.
	 * WHY: Celebrations are built from pieces that start one after another.
	 * PRE: delay is a number, in seconds; 0 or less means the next update. action isn't null.
	 * POST: The action waits, unless MAX_WAITING are waiting already.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException without an action, IllegalArgumentException when delay isn't a number.
	 */
	void after(double delay, Runnable action)
	{
		Checks.notNull(action, "action");
		Checks.finite(delay, "delay");
		if (waiting.size() >= MAX_WAITING)
		{
			return;
		}
		double due = clock + Math.max(0, delay);
		int at = waiting.size();
		while (at > 0 && waiting.get(at - 1).due > due)
		{
			at--;
		}
		waiting.add(at, new Cue(due, action));
	}

	/**
	 * WHAT: Moves the clock on and does whatever is due.
	 * FUNCTION: The step is at most Particles.MAX_STEP, the same as for the particles, so both stay in time. Each due
	 * action is taken out first and then run, and one that fails is logged and skipped.
	 * WHY: Actions often add more actions, so the list has to be safe to change while it runs.
	 * PRE: Client thread. dt is in seconds.
	 * POST: Nothing that's due is left waiting.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		clock += dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		while (!waiting.isEmpty() && waiting.get(0).due <= clock)
		{
			Runnable action = waiting.remove(0).action;
			try
			{
				action.run();
			}
			catch (RuntimeException e)
			{
				LOG.debug("Skipped one step of a celebration after an error", e);
			}
		}
	}

	/**
	 * WHAT: How many actions are waiting.
	 * FUNCTION: return waiting.size();
	 * WHY: Tells the overlay that something is still to come, and lets tests check the limit.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 up to MAX_WAITING
	 * THROWS: Nothing.
	 */
	int count()
	{
		return waiting.size();
	}

	/**
	 * WHAT: Forgets everything that's waiting.
	 * FUNCTION: Empties the list. The clock keeps its time.
	 * WHY: When you log out, change area or switch looks, nothing may still go off later.
	 * PRE: Client thread.
	 * POST: count() is 0.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		waiting.clear();
	}
}
