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
import static org.junit.Assert.assertNull;
import org.junit.Test;

/**
 * WHAT: Tests for reading pet and collection log lines, sorting drops into tiers and writing values short.
 * FUNCTION: Each test feeds Drops the game's real lines or sample values and checks the answer.
 * WHY: These decide whether a moment plays at all, so a wrong answer means a missed pet or a party for junk.
 * PRE: None.
 * POST: Nothing changes.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class DropsTest
{
	@Test
	public void readsTheThreePetLines()
	{
		assertEquals(Drops.Pet.FOLLOWER, Drops.petMessage("You have a funny feeling like you're being followed."));
		assertEquals(Drops.Pet.BACKPACK, Drops.petMessage("You feel something weird sneaking into your backpack."));
		assertEquals(Drops.Pet.DUPLICATE, Drops.petMessage("You have a funny feeling like you would have been followed..."));
		assertEquals("Coloured lines still count", Drops.Pet.FOLLOWER,
			Drops.petMessage("<col=ef1020>You have a funny feeling like you're being followed.</col>"));
	}

	@Test
	public void otherLinesAreNotPets()
	{
		assertNull(Drops.petMessage("You feel a funny feeling."));
		assertNull(Drops.petMessage("Valuable drop: Abyssal whip (1,500,000 coins)"));
		assertNull(Drops.petMessage(null));
	}

	@Test
	public void readsTheCollectionLogItem()
	{
		assertEquals("Abyssal whip", Drops.collectionLogItem("New item added to your collection log: Abyssal whip"));
		assertEquals("Coloured item names come out clean", "Pet snakeling",
			Drops.collectionLogItem("New item added to your collection log: <col=ef1020>Pet snakeling</col>"));
		assertEquals("A full stop is dropped", "Tanzanite fang",
			Drops.collectionLogItem("New item added to your collection log: Tanzanite fang."));
		assertNull(Drops.collectionLogItem("You have a funny feeling like you're being followed."));
		assertNull(Drops.collectionLogItem("New item added to your collection log:"));
		assertNull(Drops.collectionLogItem(null));
	}

	@Test
	public void sortsValuesIntoTiers()
	{
		long good = 100_000;
		long great = 1_000_000;
		long huge = 10_000_000;
		assertEquals(Drops.Tier.NONE, Drops.tierFor(99_999, good, great, huge));
		assertEquals(Drops.Tier.GOOD, Drops.tierFor(100_000, good, great, huge));
		assertEquals(Drops.Tier.GREAT, Drops.tierFor(1_500_000, good, great, huge));
		assertEquals(Drops.Tier.HUGE, Drops.tierFor(50_000_000, good, great, huge));
	}

	@Test
	public void aZeroThresholdTurnsThatTierOff()
	{
		assertEquals("Good off: a 200k drop plays nothing", Drops.Tier.NONE, Drops.tierFor(200_000, 0, 1_000_000, 10_000_000));
		assertEquals("Huge off: a 50m drop is still great", Drops.Tier.GREAT, Drops.tierFor(50_000_000, 100_000, 1_000_000, 0));
		assertEquals(Drops.Tier.NONE, Drops.tierFor(0, 0, 0, 0));
	}

	@Test
	public void stackValueNeverGoesNegative()
	{
		assertEquals(3_000_000, Drops.stackValue(1_500_000, 2));
		assertEquals(0, Drops.stackValue(0, 5));
		assertEquals(0, Drops.stackValue(-1, 5));
		assertEquals(0, Drops.stackValue(100, 0));
		assertEquals("An overflow is capped, not wrapped", Long.MAX_VALUE, Drops.stackValue(Long.MAX_VALUE / 2, 3));
	}

	@Test
	public void writesValuesShort()
	{
		assertEquals("950", Drops.shortValue(950));
		assertEquals("12.5k", Drops.shortValue(12_500));
		assertEquals("100k", Drops.shortValue(100_000));
		assertEquals("1.5m", Drops.shortValue(1_500_000));
		assertEquals("10m", Drops.shortValue(10_000_000));
		assertEquals("2b", Drops.shortValue(2_000_000_000L));
		assertEquals("0", Drops.shortValue(-5));
	}

	@Test
	public void popTextNamesTheTierItemAndValue()
	{
		assertEquals("Great drop: Abyssal whip (1.5m)", Drops.popText(Drops.Tier.GREAT, "Abyssal whip", 1, 1_500_000));
		assertEquals("Good drop: 25 x Dragon bones (62.5k)", Drops.popText(Drops.Tier.GOOD, "Dragon bones", 25, 62_500));
	}

	@Test
	public void chatLinesForHugeDropsAndPets()
	{
		assertEquals("Abyssal whip worth 1.5m.", Drops.hugeChat("Abyssal whip", 1, 1_500_000));
		assertEquals("3 x Zulrah's scales worth 12m.", Drops.hugeChat("Zulrah's scales", 3, 12_000_000));
		assertEquals("Congratulations! You've got a new pet!", Drops.petChat(Drops.Pet.FOLLOWER));
		assertEquals("Congratulations! A new pet is waiting in your backpack!", Drops.petChat(Drops.Pet.BACKPACK));
		assertEquals("So close! You would have got a pet, but you already have it.", Drops.petChat(Drops.Pet.DUPLICATE));
	}

	@Test
	public void eachTierPicksItsOwnStepOfEveryStyle()
	{
		assertEquals(0, Celebrations.level(Drops.Tier.GOOD));
		assertEquals(1, Celebrations.level(Drops.Tier.GREAT));
		assertEquals(2, Celebrations.level(Drops.Tier.HUGE));
		assertEquals("Every per-tier list has a step for each tier", 3, Celebrations.TREASURE_COINS.length);
		assertEquals(3, Celebrations.TREASURE_WAVES.length);
		assertEquals(3, Celebrations.HELIX_LIGHTS.length);
	}

	@Test
	public void bugLinkCarriesTheVersion()
	{
		assertEquals(true, DropPanel.bugLink().contains(DropPanel.encode("Plugin version: " + ImmersiveDropsPlugin.PLUGIN_VERSION)));
	}
}
