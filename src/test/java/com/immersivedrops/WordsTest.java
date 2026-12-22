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

import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests the messages of the HD look.
 * FUNCTION: Adds messages, lets time pass, and reads them back.
 * WHY: Messages that cover each other or show the wrong value are the first thing you'd notice.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class WordsTest
{
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** White. */
	private static final int WORDS_RGB = 0xFFFFFF;
	/** How long the messages show, in seconds. */
	private static final double SHOW_SECONDS = 2;
	/** How close two numbers must be. */
	private static final double SMALL_ERROR = 0.001;

	/** The messages under test. */
	private Words words;

	/**
	 * WHAT: Makes an empty set of messages.
	 * FUNCTION: You stand at (0, 0).
	 * WHY: Every test starts from nothing.
	 * PRE: None.
	 * POST: Nothing shows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Before
	public void setUp()
	{
		words = new Words(new You());
	}

	/**
	 * WHAT: The value counts up and ends on exactly what the original look says.
	 * FUNCTION: Reads the message at the start, halfway and at the end.
	 * WHY: A value that's off by a bit would be a wrong price.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theValueCountsUp()
	{
		Words.Message message = new Words.Message(HdShow.WORDS_HEIGHT, SHOW_SECONDS).say("Huge drop: ", WORDS_RGB)
			.say("Dragon warhammer ", WORDS_RGB).count(45_600_000, 1, WORDS_RGB);
		words.add(message);
		assertEquals("Huge drop: Dragon warhammer (0)", message.text());
		pass(0.5);
		assertTrue(message.text(), !message.text().contains("(0)") && !message.text().contains("45.6m"));
		pass(0.6);
		assertEquals(Drops.popText(Drops.Tier.HUGE, "Dragon warhammer", 1, 45_600_000), message.text());
	}

	/**
	 * WHAT: Messages at the same spot get rows of their own, and a row is free again when its message is gone.
	 * FUNCTION: Adds two together, and a third once the first is gone.
	 * WHY: Two messages on top of each other can't be read.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void messagesNeverCoverEachOther()
	{
		Words.Message first = message(HdShow.WORDS_HEIGHT);
		Words.Message second = message(HdShow.WORDS_HEIGHT);
		Words.Message pet = message(HdShow.WORDS_HEIGHT).at(500, 500);
		words.add(first);
		pass(1);
		words.add(second);
		words.add(pet);
		assertEquals(0, first.getRow());
		assertEquals(1, second.getRow());
		assertEquals("a message elsewhere needs no row of its own", 0, pet.getRow());
		pass(1.1);
		Words.Message third = message(HdShow.WORDS_HEIGHT);
		words.add(third);
		assertEquals(0, third.getRow());
	}

	/**
	 * WHAT: Messages move up while the log book is there, and new ones start up there.
	 * FUNCTION: Makes room with one message showing, and adds others after that.
	 * WHY: The book would cover them. A message over your pet stays where it is.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void messagesMakeRoomForTheBook()
	{
		Words.Message drop = message(HdShow.WORDS_HEIGHT);
		Words.Message pet = message(HdShow.PET_WORDS_HEIGHT).at(500, 500);
		words.add(drop);
		words.add(pet);
		words.makeRoom(HdShow.LOG_WORDS_HEIGHT, 1);
		Words.Message log = message(HdShow.LOG_WORDS_HEIGHT);
		words.add(log);
		assertEquals(HdShow.LOG_WORDS_HEIGHT, drop.getHeight(), SMALL_ERROR);
		assertEquals(HdShow.PET_WORDS_HEIGHT, pet.getHeight(), SMALL_ERROR);
		assertEquals(1, log.getRow());
		pass(SHOW_SECONDS + FRAME_STEP);
		Words.Message later = message(HdShow.WORDS_HEIGHT);
		words.add(later);
		assertEquals("the book is gone", HdShow.WORDS_HEIGHT, later.getHeight(), SMALL_ERROR);
	}

	/**
	 * WHAT: Messages that start at different heights above you still never cover each other.
	 * FUNCTION: Adds a pet's message to Beacon's higher one, and the other way round.
	 * WHY: A boss can drop loot and a pet on one kill. Rows only work from the same height.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void differentHeightsShareRows()
	{
		double[] heights =
		{
			HdShow.BEACON_WORDS_HEIGHT, HdShow.WORDS_HEIGHT, HdShow.BEACON_WORDS_HEIGHT
		};
		for (int i = 0; i + 1 < heights.length; i++)
		{
			words.clear();
			Words.Message first = message(heights[i]);
			Words.Message second = message(heights[i + 1]);
			words.add(first);
			words.add(second);
			assertEquals(HdShow.BEACON_WORDS_HEIGHT, first.getHeight(), SMALL_ERROR);
			assertEquals(HdShow.BEACON_WORDS_HEIGHT, second.getHeight(), SMALL_ERROR);
			assertEquals(0, first.getRow());
			assertEquals(1, second.getRow());
		}
	}

	/**
	 * WHAT: There are never too many messages, and each goes when its time is up.
	 * FUNCTION: Adds more than fit, then waits.
	 * WHY: A tower of messages would hide the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void messagesAreLimitedAndEnd()
	{
		for (int i = 0; i < Words.MAX_MESSAGES + 2; i++)
		{
			words.add(message(HdShow.WORDS_HEIGHT));
		}
		assertEquals(Words.MAX_MESSAGES, words.getShowing().size());
		pass(SHOW_SECONDS + FRAME_STEP);
		assertTrue(words.getShowing().isEmpty());
	}

	/**
	 * WHAT: A message is kept inside the game, and one that's too wide goes in the middle.
	 * FUNCTION: Tries a spot left of, inside, right of and between ends that don't fit.
	 * WHY: A cut-off message can't be read.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void messagesStayInsideTheGame()
	{
		assertEquals(10, Words.inside(-5, 10, 90), SMALL_ERROR);
		assertEquals(50, Words.inside(50, 10, 90), SMALL_ERROR);
		assertEquals(90, Words.inside(500, 10, 90), SMALL_ERROR);
		assertEquals(50, Words.inside(500, 90, 10), SMALL_ERROR);
	}

	/**
	 * WHAT: A plain message.
	 * FUNCTION: One word, following you.
	 * WHY: Used by most tests.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the message
	 * THROWS: Nothing.
	 */
	private static Words.Message message(double height)
	{
		return new Words.Message(height, SHOW_SECONDS).say("Hello", WORDS_RGB);
	}

	/**
	 * WHAT: Lets time pass.
	 * FUNCTION: Updates the messages a frame at a time.
	 * WHY: Used by most tests.
	 * PRE: None.
	 * POST: The seconds have passed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void pass(double seconds)
	{
		for (double time = 0; time < seconds; time += FRAME_STEP)
		{
			words.update(FRAME_STEP);
		}
	}
}
