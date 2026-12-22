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

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/**
 * WHAT: Every setting Immersive Drops has, grouped into Drops, Pets and collection log, Look, and Panel.
 * FUNCTION: Each method is one setting, grouped into sections by @ConfigSection. The @ConfigItem above it gives its
 * keyName (how it's saved), its name and description (what you see) and its section, and the body, like
 * return true;, is the default. RuneLite builds the settings screen from this and saves your choices per player.
 * WHY: A few simple switches and values, so people can choose what's worth celebrating and how loud it is.
 * PRE: Not applicable.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@ConfigGroup(ImmersiveDropsConfig.CONFIG_GROUP)
public interface ImmersiveDropsConfig extends Config
{
	/** The name every setting is saved under. Never change it, or people lose their settings. */
	String CONFIG_GROUP = "immersivedrops";
	/** The smallest and biggest the Effect size slider goes, in percent. */
	int MIN_EFFECT_SIZE = 25;
	int MAX_EFFECT_SIZE = 300;
	/** The default values for a good, great and huge drop, in coins. */
	int DEFAULT_GOOD_VALUE = 100_000;
	int DEFAULT_GREAT_VALUE = 1_000_000;
	int DEFAULT_HUGE_VALUE = 10_000_000;

	/**
	 * WHAT: The drop styles you can pick from.
	 * FUNCTION: Each value has the label you see: Treasure, Beacon or Comet. Celebrations.play() draws each one.
	 * WHY: People like different looks; more styles can be added here later.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	enum EffectStyle
	{
		TREASURE("Treasure"), BEACON("Beacon"), COMET("Comet");

		private final String label;

		/**
		 * WHAT: Sets up one style.
		 * FUNCTION: It stores the label shown in the settings and the panel.
		 * WHY: Each constant passes its own label.
		 * PRE: label is not null.
		 * POST: The style is ready to use.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		EffectStyle(String label)
		{
			this.label = label;
		}

		/**
		 * WHAT: The text shown for this style.
		 * FUNCTION: return label; so the dropdown shows "Comet" instead of COMET.
		 * WHY: It reads nicer in the settings.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the label
		 * THROWS: Nothing.
		 */
		@Override
		public String toString()
		{
			return label;
		}
	}

	/** Settings section: Which drops get a moment, and how much they have to be worth */
	@ConfigSection(name = "Drops", description = "Which drops get a moment, and how much they have to be worth", position = 0)
	String dropSection = "drops";

	/** Settings section: Pets and new collection log slots */
	@ConfigSection(name = "Pets and collection log", description = "Pets and new collection log slots", position = 1)
	String petSection = "pets";

	/** Settings section: Style, size, colours and the ring on the ground */
	@ConfigSection(name = "Look", description = "Style, size, colours and the ring on the ground", position = 2)
	String lookSection = "look";

	/** Settings section: Chat messages for huge drops and pets */
	@ConfigSection(name = "Messages", description = "Chat messages for huge drops and pets", position = 3)
	String messageSection = "messages";

	/** Settings section: The sidebar panel */
	@ConfigSection(name = "Panel", description = "The sidebar panel", position = 4)
	String panelSection = "panel";

	/**
	 * WHAT: Valuable drops get a moment around your character.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: The whole point of the plugin; it can be turned off to keep only pets.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "dropEffects", name = "Drop effects", description = "Valuable drops from monsters, players, raids, clues and chests get a moment around you", section = dropSection, position = 0)
	default boolean dropEffects()
	{
		return true;
	}

	/**
	 * WHAT: The value, in coins, a drop needs for the smallest moment. 0 turns good drops off.
	 * FUNCTION: RuneLite calls this to read what you picked. return DEFAULT_GOOD_VALUE; is the default.
	 * WHY: Everyone has a different idea of a good drop, depending on what they kill.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "goodValue", name = "Good drop from", description = "A drop worth at least this many coins gets a small celebration in your style and a beam on the loot. 0 turns it off.", section = dropSection, position = 1)
	default int goodValue()
	{
		return DEFAULT_GOOD_VALUE;
	}

	/**
	 * WHAT: The value, in coins, a drop needs for a great moment. 0 turns great drops off.
	 * FUNCTION: RuneLite calls this to read what you picked. return DEFAULT_GREAT_VALUE; is the default.
	 * WHY: A bigger drop deserves a bigger moment.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "greatValue", name = "Great drop from", description = "A drop worth at least this many coins gets a bigger celebration, and the item rises from the loot. 0 turns it off.", section = dropSection, position = 2)
	default int greatValue()
	{
		return DEFAULT_GREAT_VALUE;
	}

	/**
	 * WHAT: The value, in coins, a drop needs for the biggest moment. 0 turns huge drops off.
	 * FUNCTION: RuneLite calls this to read what you picked. return DEFAULT_HUGE_VALUE; is the default.
	 * WHY: The drops people remember should feel like it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "hugeValue", name = "Huge drop from", description = "A drop worth at least this many coins gets the biggest celebration, a pillar of light and a chat message. 0 turns it off.", section = dropSection, position = 3)
	default int hugeValue()
	{
		return DEFAULT_HUGE_VALUE;
	}

	/**
	 * WHAT: Bigger tiers get bigger effects.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: So you can tell a good drop from a huge one without reading the pop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "scaleWithTier", name = "Scale with the tier", description = "Great drops are bigger than good ones, and huge drops are the biggest", section = dropSection, position = 4)
	default boolean scaleWithTier()
	{
		return true;
	}

	/**
	 * WHAT: A beam rises from the loot's tile.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: It shows where the drop is, not just that it happened.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "lootBeam", name = "Beam on the loot", description = "A beam of light in the tier's colour rises from where the loot landed", section = dropSection, position = 5)
	default boolean lootBeam()
	{
		return true;
	}

	/**
	 * WHAT: For great and huge drops, the item's model rises from the loot and spins.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Seeing the actual item makes the drop feel real.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "itemRises", name = "Item rises", description = "For great and huge drops, the item itself rises out of the loot and spins", section = dropSection, position = 6)
	default boolean itemRises()
	{
		return true;
	}

	/**
	 * WHAT: A celebration of hearts when you get a pet.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: A pet is the rarest drop there is.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "petEffects", name = "Pet effects", description = "A ring of hearts around you when you get a pet, and a puff of hearts as it appears", section = petSection, position = 7)
	default boolean petEffects()
	{
		return true;
	}

	/**
	 * WHAT: A smaller moment for a pet you already own.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: It's still a rare roll, even if nothing new arrives.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "duplicatePets", name = "Pets you already have", description = "A smaller moment when you would have got a pet you already own", section = petSection, position = 8)
	default boolean duplicatePets()
	{
		return true;
	}

	/**
	 * WHAT: A gold burst for a new collection log slot.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: It catches rare items with no price, like untradeables, that the value tiers can't.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "collectionLog", name = "New collection log slot", description = "A gold burst when a new item is added to your collection log. Needs the game's collection log chat message turned on.", section = petSection, position = 9)
	default boolean collectionLog()
	{
		return true;
	}

	/**
	 * WHAT: The HD look: smoother light, real items and a build-up before every burst.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: It's how the plugin looks best. The original look is one switch away for anyone who prefers it, and
	 * nothing else changes.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(
		keyName = "hdLook",
		name = "HD look",
		description = "Smoother light, real items and a build-up before every burst. Off brings back the original look",
		section = lookSection,
		position = 9
	)
	default boolean hdLook()
	{
		return true;
	}

	/**
	 * WHAT: How drops celebrate: Treasure (coins shower out of the loot), Beacon (a spiral of light around you) or
	 * Comet (a comet crashes onto the loot). It's also three buttons in the sidebar panel.
	 * FUNCTION: RuneLite calls this to read what you picked. return EffectStyle.TREASURE; is the default.
	 * WHY: People like different looks; the colour, size and ring settings work with every style. Pets always get hearts.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "effectStyle", name = "Style", description = "How drops celebrate: Treasure (coins shower out of the loot), Beacon (a spiral of light) or Comet (a comet crashes onto the loot). Also buttons in the panel.", section = lookSection, position = 10)
	default EffectStyle effectStyle()
	{
		return EffectStyle.TREASURE;
	}

	/**
	 * WHAT: How big every effect is, from 25% to 300%. It's also a slider in the sidebar panel.
	 * FUNCTION: RuneLite calls this to read what you picked. return 100; is the default.
	 * WHY: Some like a huge celebration, some like it quiet; this lets anyone tune it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@Range(min = MIN_EFFECT_SIZE, max = MAX_EFFECT_SIZE)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "effectSize", name = "Effect size", description = "How big every effect is, from 25% to 300%. Also a slider in the sidebar panel.", section = lookSection, position = 11)
	default int effectSize()
	{
		return 100;
	}

	/**
	 * WHAT: The colour of a good drop. Green unless you pick another.
	 * FUNCTION: RuneLite calls this to read what you picked. return new Color(0x5BE36B); is the default.
	 * WHY: Each tier has its own colour, so you can tell them apart at a glance.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "goodColour", name = "Good colour", description = "The colour of good drops", section = lookSection, position = 12)
	default Color goodColour()
	{
		return new Color(0x5BE36B);
	}

	/**
	 * WHAT: The colour of a great drop. Orange unless you pick another.
	 * FUNCTION: RuneLite calls this to read what you picked. return new Color(0xFF9A3C); is the default.
	 * WHY: Each tier has its own colour, so you can tell them apart at a glance.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "greatColour", name = "Great colour", description = "The colour of great drops", section = lookSection, position = 13)
	default Color greatColour()
	{
		return new Color(0xFF9A3C);
	}

	/**
	 * WHAT: The colour of a huge drop. Purple unless you pick another.
	 * FUNCTION: RuneLite calls this to read what you picked. return new Color(0xC86BFF); is the default.
	 * WHY: Each tier has its own colour, so you can tell them apart at a glance.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "hugeColour", name = "Huge colour", description = "The colour of huge drops", section = lookSection, position = 14)
	default Color hugeColour()
	{
		return new Color(0xC86BFF);
	}

	/**
	 * WHAT: The colour of a pet celebration. Pink unless you pick another.
	 * FUNCTION: RuneLite calls this to read what you picked. return new Color(0xFF7AC8); is the default.
	 * WHY: A pet gets its own colour, apart from the value tiers.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "petColour", name = "Pet colour", description = "The colour of pet celebrations", section = lookSection, position = 15)
	default Color petColour()
	{
		return new Color(0xFF7AC8);
	}

	/**
	 * WHAT: The ring that spreads across the ground around you and the loot.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: Some people don't like the circles (it was asked for in Immersive Skilling), so they can be hidden.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "groundRings", name = "Ground rings", description = "The ring that spreads across the ground. Turn off to hide it; everything else still plays.", section = lookSection, position = 16)
	default boolean groundRings()
	{
		return true;
	}

	/**
	 * WHAT: A chat message for a huge drop, like "Huge drop! Abyssal whip worth 1.5m."
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: A huge drop is worth a line in your chat to look back on. Only you see it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "hugeMessage", name = "Huge drop message", description = "A chat message for a huge drop, like \"Huge drop! Abyssal whip worth 1.5m.\" Only you see it.", section = messageSection, position = 17)
	default boolean hugeMessage()
	{
		return true;
	}

	/**
	 * WHAT: A chat message when you get a pet.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: The game's own pet line is easy to miss; this one stands out. Only you see it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "petMessage", name = "Pet message", description = "A chat message when you get a pet, like \"Congratulations! You've got a new pet!\" Only you see it.", section = messageSection, position = 18)
	default boolean petMessage()
	{
		return true;
	}

	/**
	 * WHAT: Shows the Immersive Drops panel in RuneLite's sidebar.
	 * FUNCTION: RuneLite calls this to read what you picked. return true; is the default.
	 * WHY: The panel has the slider and previews, but some people like a tidy sidebar.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: your choice
	 * THROWS: Nothing.
	 */
	@ConfigItem(keyName = "showPanel", name = "Sidebar panel", description = "Show the Immersive Drops panel, with the size slider, styles, previews, Report bug and Suggest", section = panelSection, position = 19)
	default boolean showPanel()
	{
		return true;
	}
}
