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

import java.util.Locale;

/**
 * WHAT: Reads the game's pet and collection log messages, and sorts a drop into a tier by what it's worth.
 * FUNCTION: petMessage() spots the three pet lines, collectionLogItem() pulls the item out of a new collection log
 * line, tierFor() turns a value into GOOD, GREAT or HUGE, and shortValue() writes 1500000 as "1.5m".
 * WHY: Keeping the reading and sorting here, away from the game, means it can all be tested without a client.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Drops
{
	/** The game's pet lines, lower case: a pet that follows you, one in your backpack, and one you already have. */
	static final String PET_FOLLOWER = "you have a funny feeling like you're being followed";
	static final String PET_BACKPACK = "you feel something weird sneaking into your backpack";
	static final String PET_DUPLICATE = "you have a funny feeling like you would have been followed";
	/** The start of the game's new collection log line, lower case. */
	static final String COLLECTION_LOG = "new item added to your collection log:";
	/** Coins in a thousand, a million and a billion, for shortValue(). */
	static final long THOUSAND = 1_000L;
	static final long MILLION = 1_000_000L;
	static final long BILLION = 1_000_000_000L;
	/** Values at or above this many units are written without a decimal: 150k, not 150.0k. */
	static final long NO_DECIMAL_FROM = 100L;
	/** Tenths in one, for the single decimal shortValue() keeps. */
	static final long TENTHS = 10L;

	/**
	 * WHAT: The three pet messages the game can show.
	 * FUNCTION: FOLLOWER means the pet is following you, BACKPACK means it went into your inventory because you already
	 * had a follower, DUPLICATE means you'd have got one but already own it.
	 * WHY: Each one gets its own pop, and a duplicate gets a smaller moment.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Pet
	{
		FOLLOWER, BACKPACK, DUPLICATE
	}

	/**
	 * WHAT: How big a drop's moment is.
	 * FUNCTION: NONE is below your lowest value, so nothing plays. GOOD, GREAT and HUGE each carry scale, how much bigger
	 * than normal their effects are when Scale with the tier is on, and label, the word in the pop.
	 * WHY: A 100k drop and a 50m drop shouldn't feel the same.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum Tier
	{
		NONE(0, ""), GOOD(0.7, "Good drop"), GREAT(1.0, "Great drop"), HUGE(1.6, "Huge drop");

		final double scale;
		final String label;

		/**
		 * WHAT: Sets up one tier.
		 * FUNCTION: It stores the tier's size and its pop word.
		 * WHY: Each constant passes its own.
		 * PRE: label is not null.
		 * POST: The tier is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Tier(double scale, String label)
		{
			this.scale = scale;
			this.label = label;
		}

		/**
		 * WHAT: How far above a good drop this tier is.
		 * FUNCTION: 0 for good, 1 for great and 2 for huge.
		 * WHY: The HD look counts up with it: more ribbons, more comets, more lights.
		 * PRE: Not NONE, which has no effects.
		 * POST: Nothing changes.
		 * RETURN: 0, 1 or 2
		 * THROWS: Nothing.
		 */
		int step()
		{
			return ordinal() - GOOD.ordinal();
		}
	}

	/**
	 * WHAT: A private constructor, so nobody makes a Drops object.
	 * FUNCTION: It's empty on purpose; the class only has static helpers.
	 * WHY: There's nothing to create.
	 * PRE: None.
	 * POST: Nothing changes; this is never called.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private Drops()
	{
	}

	/**
	 * WHAT: Which pet message a chat line is, if any.
	 * FUNCTION: clean() takes off colour tags and lower-cases it, then it checks for PET_DUPLICATE first (it starts like
	 * the follower line), then PET_FOLLOWER and PET_BACKPACK.
	 * WHY: The game always uses these exact lines when a pet drops, so nothing has to be guessed.
	 * PRE: message may be null.
	 * POST: Nothing changes.
	 * RETURN: the pet message, or null for any other line
	 * THROWS: Nothing.
	 */
	static Pet petMessage(String message)
	{
		String m = clean(message);
		if (m.contains(PET_DUPLICATE))
		{
			return Pet.DUPLICATE;
		}
		if (m.contains(PET_FOLLOWER))
		{
			return Pet.FOLLOWER;
		}
		return m.contains(PET_BACKPACK) ? Pet.BACKPACK : null;
	}

	/**
	 * WHAT: The item named in a new collection log line.
	 * FUNCTION: If clean() of the line starts with COLLECTION_LOG, it returns the rest of the original line with tags
	 * removed, trimmed, and without a closing full stop. Anything else returns null.
	 * WHY: A new collection log slot is its own moment, even for an item with no price.
	 * PRE: message may be null.
	 * POST: Nothing changes.
	 * RETURN: the item's name as the game wrote it, or null
	 * THROWS: Nothing.
	 */
	static String collectionLogItem(String message)
	{
		if (!clean(message).startsWith(COLLECTION_LOG))
		{
			return null;
		}
		String plain = stripTags(message).trim();
		String item = plain.substring(COLLECTION_LOG.length()).trim();
		if (item.endsWith("."))
		{
			item = item.substring(0, item.length() - 1).trim();
		}
		return item.isEmpty() ? null : item;
	}

	/**
	 * WHAT: Which tier a value falls into.
	 * FUNCTION: It compares value with huge, then great, then good, and returns the first one it reaches. A value under
	 * good, or a threshold of 0 or less, is NONE for that tier.
	 * WHY: Your settings decide what counts as a good, great or huge drop.
	 * PRE: The thresholds are in coins.
	 * POST: Nothing changes.
	 * RETURN: the tier
	 * THROWS: Nothing.
	 */
	static Tier tierFor(long value, long good, long great, long huge)
	{
		if (huge > 0 && value >= huge)
		{
			return Tier.HUGE;
		}
		if (great > 0 && value >= great)
		{
			return Tier.GREAT;
		}
		return good > 0 && value >= good ? Tier.GOOD : Tier.NONE;
	}

	/**
	 * WHAT: What a stack is worth: price times quantity.
	 * FUNCTION: Negative inputs count as 0. Math.multiplyExact() does the sum, and an overflow gives Long.MAX_VALUE.
	 * WHY: A huge stack of something cheap can still be a big drop, and the sum must never wrap round to a negative.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the value in coins
	 * THROWS: Nothing.
	 */
	static long stackValue(long price, long quantity)
	{
		if (price <= 0 || quantity <= 0)
		{
			return 0;
		}
		try
		{
			return Math.multiplyExact(price, quantity);
		}
		catch (ArithmeticException e)
		{
			return Long.MAX_VALUE;
		}
	}

	/**
	 * WHAT: A value written short, like the game does: 950, 12.5k, 1.5m, 2b.
	 * FUNCTION: It picks b, m or k by size, and keeps one decimal below NO_DECIMAL_FROM of that unit, dropping a ".0".
	 * WHY: "1.5m" reads at a glance in a pop; "1500000" doesn't.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the short text
	 * THROWS: Nothing.
	 */
	static String shortValue(long value)
	{
		if (value >= BILLION)
		{
			return withUnit(value, BILLION, "b");
		}
		if (value >= MILLION)
		{
			return withUnit(value, MILLION, "m");
		}
		if (value >= THOUSAND)
		{
			return withUnit(value, THOUSAND, "k");
		}
		return Long.toString(Math.max(0, value));
	}

	/**
	 * WHAT: The text for a drop's pop: "Great drop: Abyssal whip (1.5m)".
	 * FUNCTION: The tier's label, the item name with "N x " in front for a stack, and shortValue() in brackets.
	 * WHY: One line that says what you got and why it was worth celebrating.
	 * PRE: tier is not NONE; name is not null.
	 * POST: Nothing changes.
	 * RETURN: the pop text
	 * THROWS: Nothing.
	 */
	static String popText(Tier tier, String name, int quantity, long value)
	{
		return tier.label + ": " + itemText(name, quantity) + " (" + shortValue(value) + ")";
	}

	/**
	 * WHAT: An item's name, with how many there are for a stack.
	 * FUNCTION: "N x " in front of the name when there's more than one.
	 * WHY: The pop, the chat line and the HD message all write it the same way.
	 * PRE: name is not null.
	 * POST: Nothing changes.
	 * RETURN: such as "Abyssal whip" or "500 x Dragon bones"
	 * THROWS: Nothing.
	 */
	static String itemText(String name, int quantity)
	{
		return quantity > 1 ? quantity + " x " + name : name;
	}

	/**
	 * WHAT: The chat line for a huge drop: "Huge drop! Abyssal whip worth 1.5m."
	 * FUNCTION: The item name with "N x " in front for a stack, and shortValue() of what it's worth.
	 * WHY: One clear line to look back on in your chat.
	 * PRE: name is not null.
	 * POST: Nothing changes.
	 * RETURN: the line, without the "Huge drop!" start, which the plugin colours separately
	 * THROWS: Nothing.
	 */
	static String hugeChat(String name, int quantity, long value)
	{
		return itemText(name, quantity) + " worth " + shortValue(value) + ".";
	}

	/**
	 * WHAT: The chat line for a pet.
	 * FUNCTION: FOLLOWER says it's following you, BACKPACK that it's in your backpack, DUPLICATE that you'd have got one.
	 * WHY: The game's own line is easy to miss in a busy chat; this one is clear about what happened.
	 * PRE: pet is not null.
	 * POST: Nothing changes.
	 * RETURN: the line
	 * THROWS: Nothing.
	 */
	static String petChat(Pet pet)
	{
		switch (pet)
		{
			case BACKPACK:
				return "Congratulations! A new pet is waiting in your backpack!";
			case DUPLICATE:
				return "So close! You would have got a pet, but you already have it.";
			default:
				return "Congratulations! You've got a new pet!";
		}
	}

	/**
	 * WHAT: Writes value in one unit, with one decimal while it's small.
	 * FUNCTION: Below NO_DECIMAL_FROM units it rounds to tenths and drops a trailing ".0"; above, it's a whole number.
	 * WHY: Shared by shortValue() for k, m and b.
	 * PRE: unit is more than 0.
	 * POST: Nothing changes.
	 * RETURN: the text, like "1.5m"
	 * THROWS: Nothing.
	 */
	private static String withUnit(long value, long unit, String suffix)
	{
		if (value / unit >= NO_DECIMAL_FROM)
		{
			return value / unit + suffix;
		}
		long tenths = value * TENTHS / unit;
		long whole = tenths / TENTHS;
		long decimal = tenths % TENTHS;
		return decimal == 0 ? whole + suffix : whole + "." + decimal + suffix;
	}

	/**
	 * WHAT: A chat line without tags, in lower case.
	 * FUNCTION: stripTags() then toLowerCase(Locale.ROOT), and "" for null.
	 * WHY: The game colours some lines, and case shouldn't matter.
	 * PRE: message may be null.
	 * POST: Nothing changes.
	 * RETURN: the clean line, never null
	 * THROWS: Nothing.
	 */
	private static String clean(String message)
	{
		return stripTags(message).trim().toLowerCase(Locale.ROOT);
	}

	/**
	 * WHAT: Removes tags like <col=ef1020> from a chat line.
	 * FUNCTION: replaceAll("<[^>]*>", "") deletes anything between angle brackets; null gives "".
	 * WHY: The collection log line colours the item's name.
	 * PRE: message may be null.
	 * POST: Nothing changes.
	 * RETURN: the line without tags, never null
	 * THROWS: Nothing.
	 */
	static String stripTags(String message)
	{
		return message == null ? "" : message.replaceAll("<[^>]*>", "");
	}
}
