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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.immersivedrops.kit.core.GameUnits;
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.particles.Particles;
import com.immersivedrops.kit.props.PropPath;
import com.immersivedrops.kit.props.PropPose;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.runelite.api.coords.LocalPoint;
import org.junit.Test;

/**
 * WHAT: Tests the pieces of the HD look on their own: the waiting list, the paths of lights and items, the beam and
 * the big heart.
 * FUNCTION: Asks each one where it is at different moments.
 * WHY: A jump or a wrong end is hard to see in a busy scene.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdPartsTest
{
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** A colour for lights. */
	private static final int LIGHT_RGB = 0x33CC66;
	/** How close two numbers must be. */
	private static final double SMALL_ERROR = 0.001;
	/** The furthest an item may move in one frame, in local units. */
	private static final double LONGEST_STEP = 12;
	/** The most an item's size may change in one frame. */
	private static final double BIGGEST_GROWTH = 0.2;
	/** How far apart the spots in the boat test are, in local units. */
	private static final double BOAT_LENGTH = 1024;
	/** How close a boat's turn must be, in radians, now that its spots are whole numbers. */
	private static final double TURN_ERROR = 0.002;

	/**
	 * WHAT: What waits comes in order of time, even when it's added out of order or from another one.
	 * FUNCTION: Adds three and lets them come due.
	 * WHY: The whole build-up rests on this.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void cuesComeInOrder()
	{
		Cues cues = new Cues();
		List<String> seen = new ArrayList<>();
		cues.after(0.05, () -> seen.add("last"));
		cues.after(0.01, () ->
		{
			seen.add("first");
			cues.after(0.02, () -> seen.add("middle"));
		});
		for (int i = 0; i < 4; i++)
		{
			cues.update(FRAME_STEP);
		}
		assertEquals(Arrays.asList("first", "middle", "last"), seen);
		assertEquals(0, cues.count());
	}

	/**
	 * WHAT: One step that fails doesn't stop the rest.
	 * FUNCTION: The first of two throws.
	 * WHY: One bad piece mustn't cost you the whole celebration.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void aBrokenCueIsSkipped()
	{
		Cues cues = new Cues();
		List<String> seen = new ArrayList<>();
		cues.after(0, () ->
		{
			throw new IllegalStateException("broken on purpose");
		});
		cues.after(0, () -> seen.add("still here"));
		cues.update(FRAME_STEP);
		assertEquals(1, seen.size());
	}

	/**
	 * WHAT: The light that gathers starts out wide and ends in the middle of the loot.
	 * FUNCTION: Moves one light along and measures how far it is from the middle.
	 * WHY: It has to arrive just as the drop bursts.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void gatheringLightEndsInTheMiddle()
	{
		GatherLight light = new GatherLight(0, 0, 1, 100, 10, 1, LIGHT_RGB);
		light.advance(FRAME_STEP);
		assertTrue(Math.hypot(light.x, light.y) > 90);
		while (light.age() + FRAME_STEP < light.life())
		{
			light.advance(FRAME_STEP);
		}
		assertTrue("it stops short", Math.hypot(light.x, light.y) < 10);
		light.advance(FRAME_STEP * 2);
		assertTrue(light.isOver());
	}

	/**
	 * WHAT: The lights that circle the item stay near it.
	 * FUNCTION: Follows one all the way.
	 * WHY: They should frame the item, not wander off.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void haloLightsStayRoundTheItem()
	{
		HaloLight light = new HaloLight(0, 0, 0, HdShow.HALO_LEAN, 2, LIGHT_RGB);
		while (!light.isOver())
		{
			light.advance(FRAME_STEP);
			assertTrue(Math.hypot(light.x, light.y) < GameUnits.TILE_SIZE);
			assertTrue(light.z > 0);
		}
	}

	/**
	 * WHAT: The beam flares, settles down and is gone at the end.
	 * FUNCTION: Compares its strength at three moments.
	 * WHY: It mustn't stay bright in front of the item, or stop suddenly.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theBeamFlaresThenDims()
	{
		LightShaft shaft = new LightShaft(0, 0, 40, 400, 0.3, 3, LIGHT_RGB);
		double brightest = 0;
		double before = shaft.strength();
		while (shaft.age() < 1.5)
		{
			shaft.advance(FRAME_STEP);
			brightest = Math.max(brightest, shaft.strength());
			assertTrue("it jumps at " + shaft.age(), Math.abs(shaft.strength() - before) < 0.35);
			before = shaft.strength();
		}
		assertTrue("it doesn't dim", shaft.strength() < brightest * 0.6);
		while (shaft.age() + FRAME_STEP < shaft.life())
		{
			shaft.advance(FRAME_STEP);
		}
		assertTrue("it stops suddenly", shaft.strength() < 0.05);
	}

	/**
	 * WHAT: The paths of the real items are smooth and end with the item gone.
	 * FUNCTION: Follows each path a frame at a time.
	 * WHY: A jump in place or size looks like a glitch.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void itemsMoveSmoothly()
	{
		You you = new You();
		you.moveTo(0, 0);
		for (int step = 1; step <= 2; step++)
		{
			double seconds = HdItems.floatSeconds(step);
			assertSmooth("the floating item", new HdItems.FloatPath(0, 0, seconds), seconds, 0.2);
		}
		assertSmooth("the heap", new HdItems.HeapPath(0, 0, 4, HdItems.HUGE_HEAP_SIZE), 4, 0.01);
		assertSmooth("the log book", new HdItems.BookPath(you), HdItems.BOOK_SECONDS, 0.01);
		assertSmooth("the item for the log", new HdItems.IntoBookPath(you), HdMoments.LOG_SHUT_SECONDS, 0.25);
	}

	/**
	 * WHAT: Checks one path for jumps.
	 * FUNCTION: Compares every frame with the one before, and looks at the size at both ends.
	 * WHY: Used by itemsMoveSmoothly().
	 * PRE: endSize is the most that may be left at the end.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	private static void assertSmooth(String what, PropPath path, double seconds, double endSize)
	{
		PropPose before = new PropPose();
		PropPose now = new PropPose();
		path.at(0, before);
		assertEquals(what + " should start from nothing", 0, before.size, SMALL_ERROR);
		for (double age = FRAME_STEP; age <= seconds; age += FRAME_STEP)
		{
			path.at(age, now);
			assertTrue(what + " jumps at " + age, Math.abs(now.z - before.z) < LONGEST_STEP);
			assertTrue(what + " changes size suddenly at " + age, Math.abs(now.size - before.size) < BIGGEST_GROWTH);
			assertTrue(what + " turns inside out at " + age, now.size > -SMALL_ERROR);
			path.at(age, before);
		}
		path.at(seconds, now);
		assertTrue(what + " doesn't go away: " + now.size, now.size <= endSize);
	}

	/**
	 * WHAT: An item only ever uses a few model sizes.
	 * FUNCTION: Counts the sizes for everything from nothing to twice full size.
	 * WHY: Each size is a model of its own that the game has to build.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void itemSizesGoInSteps()
	{
		long sizes = IntStream.rangeClosed(0, 200).map(i -> HdItems.scaleFor(i / 100.0)).distinct().count();
		assertEquals(2 * HdItems.SIZE_STEPS, sizes);
		assertEquals(GameUnits.NORMAL_SCALE, HdItems.scaleFor(1));
		assertTrue(HdItems.scaleFor(0) > 0);
	}

	/**
	 * WHAT: The big heart is a heart: the same on both sides, a point below and a dip on top.
	 * FUNCTION: Checks the curve at a few angles.
	 * WHY: One wrong sign turns it upside down.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theBigHeartIsAHeart()
	{
		for (double angle = 0; angle < Math.PI; angle += 0.1)
		{
			double other = Particles.FULL_CIRCLE - angle;
			assertEquals(HdMoments.heartAcross(angle), -HdMoments.heartAcross(other), SMALL_ERROR);
			assertEquals(HdMoments.heartUp(angle), HdMoments.heartUp(other), SMALL_ERROR);
		}
		assertTrue("the point is at the bottom", HdMoments.heartUp(Math.PI) < -15);
		assertTrue("there's a dip on top", HdMoments.heartUp(0) < HdMoments.heartUp(0.8));
	}

	/**
	 * WHAT: A boat's turn is read right, all the way round.
	 * FUNCTION: Turns a line step by step and reads the turn back. Without both ends there's no turn.
	 * WHY: The big heart faces you on a boat only when this is right.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void aBoatsTurnIsReadRight()
	{
		LocalPoint from = new LocalPoint(6400, 3200, 0);
		for (double turn = -3; turn <= 3; turn += 0.25)
		{
			LocalPoint to = new LocalPoint(from.getX() + (int) Math.round(Math.cos(turn) * BOAT_LENGTH),
				from.getY() + (int) Math.round(Math.sin(turn) * BOAT_LENGTH), 0);
			assertEquals(turn, DropOverlay.turnBetween(from, to), TURN_ERROR);
		}
		assertEquals(0, DropOverlay.turnBetween(null, from), 0);
		assertEquals(0, DropOverlay.turnBetween(from, null), 0);
	}

	/**
	 * WHAT: The panel's look button says what it will do, and HD is the look you start with.
	 * FUNCTION: Reads its words for both looks, and the setting's default.
	 * WHY: That's how it was approved.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void hdIsTheDefaultAndTheButtonSwitches()
	{
		ImmersiveDropsConfig defaults = new ImmersiveDropsConfig()
		{
		};
		assertTrue(defaults.hdLook());
		assertEquals("Use original look", DropPanel.lookText(true));
		assertEquals("Use HD look", DropPanel.lookText(false));
	}

	/** The size of a piece must stay steady while it drifts and the camera turns, though the game rounds to pixels. */
	@Test
	public void sizesStaySteadyWhenTheScreenRounds()
	{
		double perUnit = 1.4;
		for (int step = 0; step < 200; step++)
		{
			double yaw = step * 0.05;
			double across = Math.cos(yaw);
			double deep = Math.sin(yaw);
			HdPainter steady = new HdPainter((x, y, z) -> new Point2D.Double(
				Math.floor(400 + (x * across + y * deep) * perUnit), Math.floor(300 - z * perUnit)));
			steady.setCameraSide(across, deep);
			double x = step * 0.37;
			double y = step * 0.21;
			Point2D at = steady.project(x, y, 20);
			assertEquals(10 * perUnit, steady.pixels(x, y, 20, at.getX(), at.getY(), 10), 0.2);
		}
	}
}
