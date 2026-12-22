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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.immersivedrops.kit.props.Props;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import net.runelite.api.WorldView;
import net.runelite.api.gameval.ItemID;
import org.junit.Before;
import org.junit.Test;

/**
 * WHAT: Tests the HD look from start to finish: every style, tier and size, pets and the collection log.
 * FUNCTION: Plays them on a small picture in a pretend game, frame by frame, and counts what's there.
 * WHY: A moment that never ends, runs out of room or loses a piece can't be seen in the code.
 * PRE: None.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: AssertionError when a check fails.
 */
public class HdShowTest
{
	/** The width and height of the test picture, in pixels. */
	private static final int PICTURE_SIZE = 128;
	/** How many pixels one local unit covers. */
	private static final double PIXELS_PER_UNIT = 0.125;
	/** One frame at 50 a second. */
	private static final double FRAME_STEP = 0.02;
	/** Everything moves every frame, but only one frame in this many is drawn, to keep the test quick. */
	private static final int DRAW_EVERY = 5;
	/** Longer than any moment lasts, in seconds. */
	private static final double LONG_ENOUGH = 14;
	/** The Effect sizes to try: the smallest, the normal and the biggest. */
	private static final double[] EFFECT_SIZES =
	{
		0.25, 1, 3
	};
	/** The tiers from good to huge. */
	private static final Drops.Tier[] ALL_TIERS =
	{
		Drops.Tier.GOOD, Drops.Tier.GREAT, Drops.Tier.HUGE
	};
	/** Where you stand: the middle of a tile. */
	private static final double YOUR_SPOT = 6464;
	/** Where the loot is: a tile to the east. */
	private static final double LOOT_SPOT = YOUR_SPOT + 128;
	/** A tier's colour. */
	private static final int TIER_RGB = 0xB44DFF;
	/** What the item is worth. */
	private static final long ITEM_VALUE = 45_600_000;
	/** The size of the pretend items. */
	private static final double BOX_SIZE = 30;
	/** How wide the comet's target starts in the ring test, in local units. */
	private static final double TARGET_RADIUS = 200;
	/** The most pieces the kit keeps at once. */
	private static final int MOST_PIECES = 400;
	/** How close two numbers must be. */
	private static final double SMALL_ERROR = 0.001;

	/** The pretend game. */
	private FakeGame game;
	/** The items in it. */
	private Props props;
	/** The HD look under test. */
	private HdShow show;
	/** The time, in seconds. */
	private double clock;
	/** How many frames have been played. */
	private int frames;
	/** The picture it's drawn on. */
	private BufferedImage picture;
	/** Draws on the picture. */
	private Graphics2D brush;

	/**
	 * WHAT: Makes an empty show in a pretend game.
	 * FUNCTION: The game knows the whip, the coins and the log book. The picture shows it from the side.
	 * WHY: Every test starts from nothing.
	 * PRE: None.
	 * POST: Nothing plays.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Before
	public void setUp()
	{
		game = new FakeGame();
		game.addBox(ItemID.ABYSSAL_WHIP, BOX_SIZE, BOX_SIZE, BOX_SIZE, 1);
		game.addBox(ItemID.FAKE_COINS, BOX_SIZE, BOX_SIZE, BOX_SIZE, 1);
		game.addBox(ItemID.COLLECTION_LOG, BOX_SIZE, BOX_SIZE, BOX_SIZE, 1);
		clock = 1;
		props = new Props(game.getClient());
		show = new HdShow((x, y, z) -> new Point2D.Double(PICTURE_SIZE / 2.0 + (x - YOUR_SPOT) * PIXELS_PER_UNIT,
			PICTURE_SIZE + (YOUR_SPOT - y - z) * PIXELS_PER_UNIT), props, () -> clock);
		show.moveYou(YOUR_SPOT, YOUR_SPOT);
		picture = new BufferedImage(PICTURE_SIZE, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
		brush = picture.createGraphics();
	}

	/**
	 * WHAT: Every style plays at every tier and size, never runs out of room, and ends.
	 * FUNCTION: Plays all of them with everything on, and checks each frame.
	 * WHY: When a list is full, pieces go missing without a word.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everyStyleFitsAndEnds()
	{
		for (ImmersiveDropsConfig.EffectStyle style : ImmersiveDropsConfig.EffectStyle.values())
		{
			for (Drops.Tier tier : ALL_TIERS)
			{
				for (double size : EFFECT_SIZES)
				{
					String what = style + " " + tier + " at " + size;
					drop(style, tier, size, true, true);
					assertPlaysAndEnds(what);
				}
			}
		}
	}

	/**
	 * WHAT: Pets, a pet appearing and the collection log play at every size and end.
	 * FUNCTION: As for the drops.
	 * WHY: These don't follow the style, so they need their own check.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theOtherMomentsFitAndEnd()
	{
		for (double size : EFFECT_SIZES)
		{
			show.pet(TIER_RGB, size, false, "New pet!");
			assertPlaysAndEnds("a new pet at " + size);
			show.pet(TIER_RGB, size, true, "You would have got a pet!");
			assertPlaysAndEnds("a pet again at " + size);
			show.petArrives(LOOT_SPOT, YOUR_SPOT, TIER_RGB, size, "Welcome!");
			assertPlaysAndEnds("a pet appearing at " + size);
			show.log(TIER_RGB, size, "New collection log: ", "Abyssal whip", ItemID.ABYSSAL_WHIP, WorldView.TOPLEVEL,
				0);
			assertPlaysAndEnds("the collection log at " + size);
		}
	}

	/**
	 * WHAT: Everything at once on one tick still ends, and nothing breaks.
	 * FUNCTION: Plays three huge drops, a pet and a log slot together at the biggest size.
	 * WHY: The worst case. Pieces may be left out here, but it has to clear up after itself.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void everythingAtOnceStillEnds()
	{
		for (ImmersiveDropsConfig.EffectStyle style : ImmersiveDropsConfig.EffectStyle.values())
		{
			drop(style, Drops.Tier.HUGE, 3, true, true);
		}
		show.pet(TIER_RGB, 3, false, "New pet!");
		show.log(TIER_RGB, 3, "New collection log: ", "Abyssal whip", ItemID.ABYSSAL_WHIP, WorldView.TOPLEVEL, 0);
		for (double time = 0; time < LONG_ENOUGH; time += FRAME_STEP)
		{
			frame();
		}
		assertTrue(show.isQuiet());
		assertEquals(0, game.shownCount());
	}

	/**
	 * WHAT: With Ground rings off there's no ring at all.
	 * FUNCTION: Plays every moment that has rings with the setting off and looks at every piece, and draws the comet's
	 * target on its own.
	 * WHY: One switch has to turn every ring off.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void ringsCanBeTurnedOff()
	{
		assertTrue("rings are on to begin with", ringsSeen() > 0);
		assertTrue("the comet's target has rings", targetIsDrawn());
		show.setRings(false);
		assertEquals(0, ringsSeen());
		assertFalse("the comet's target follows the setting", targetIsDrawn());
		show.setRings(true);
		drop(ImmersiveDropsConfig.EffectStyle.TREASURE, Drops.Tier.HUGE, 1, true, true);
		for (double time = 0; time < LONG_ENOUGH && rings() == 0; time += FRAME_STEP)
		{
			frame();
		}
		assertTrue("a ring shows", rings() > 0);
		show.setRings(false);
		frame();
		assertEquals("rings already showing vanish", 0, rings());
	}

	/**
	 * WHAT: Great and huge drops float the item, and Treasure adds a heap of coins; good drops do neither.
	 * FUNCTION: Counts the game items shown after the burst.
	 * WHY: The same rules as the original look: Item rises is only for great and huge drops, and it can be off.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void showsTheRightItems()
	{
		assertEquals(0, itemsShown(ImmersiveDropsConfig.EffectStyle.TREASURE, Drops.Tier.GOOD, true));
		assertEquals(2, itemsShown(ImmersiveDropsConfig.EffectStyle.TREASURE, Drops.Tier.GREAT, true));
		assertEquals(2, itemsShown(ImmersiveDropsConfig.EffectStyle.TREASURE, Drops.Tier.HUGE, true));
		assertEquals(1, itemsShown(ImmersiveDropsConfig.EffectStyle.TREASURE, Drops.Tier.HUGE, false));
		assertEquals(1, itemsShown(ImmersiveDropsConfig.EffectStyle.BEACON, Drops.Tier.GREAT, true));
		assertEquals(0, itemsShown(ImmersiveDropsConfig.EffectStyle.COMET, Drops.Tier.HUGE, false));
	}

	/**
	 * WHAT: The log book shows with or without the item.
	 * FUNCTION: Counts the game items shown while the item waits above the book.
	 * WHY: The game's chat line only gives a name, so the item isn't always known.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theLogBookNeedsNoItem()
	{
		show.log(TIER_RGB, 1, "New collection log: ", "Abyssal whip", ItemID.ABYSSAL_WHIP, WorldView.TOPLEVEL, 0);
		run(0.5);
		assertEquals(2, game.shownCount());
		run(1);
		assertEquals("only the book is left", 1, game.shownCount());
		run(LONG_ENOUGH);
		show.log(TIER_RGB, 1, "New collection log: ", "Something", -1, WorldView.TOPLEVEL, 0);
		run(0.5);
		assertEquals(1, game.shownCount());
	}

	/**
	 * WHAT: The beam only shows when it's on, and only after the build-up.
	 * FUNCTION: Looks for a LightShaft before and after the burst.
	 * WHY: Beam on the loot is a setting.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void theBeamFollowsItsSetting()
	{
		for (ImmersiveDropsConfig.EffectStyle style : ImmersiveDropsConfig.EffectStyle.values())
		{
			double build = HdCelebrations.buildSeconds(style, 2);
			drop(style, Drops.Tier.HUGE, 1, true, true);
			run(build - 0.1);
			assertFalse(style + " shows the beam too early", hasShaft());
			run(0.2);
			assertTrue(style + " has no beam", hasShaft());
			run(LONG_ENOUGH);
			drop(style, Drops.Tier.HUGE, 1, false, true);
			run(build + 0.1);
			assertFalse(style + " shows a beam that's off", hasShaft());
			run(LONG_ENOUGH);
		}
	}

	/**
	 * WHAT: The coins end up at you, even when you walk away.
	 * FUNCTION: Throws one coin, moves you while it flies, and checks where it was last.
	 * WHY: Coins that fly to where you were look wrong.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void coinsFollowYou()
	{
		You you = new You();
		you.moveTo(YOUR_SPOT, YOUR_SPOT);
		Lights lights = new Lights();
		HdBits bits = new HdBits(show.getHd(), lights, show.getCues(), you);
		bits.coin(LOOT_SPOT, YOUR_SPOT, 0, 0, 0, 100, 0.5);
		com.immersivedrops.kit.particles.Particle<?> coin = show.getHd().getParticles().getLive().get(0);
		double walked = YOUR_SPOT;
		while (!lights.getLive().isEmpty())
		{
			walked += 2;
			you.moveTo(YOUR_SPOT, walked);
			show.getHd().update(FRAME_STEP);
			lights.update(FRAME_STEP);
		}
		assertEquals(YOUR_SPOT, coin.x, SMALL_ERROR);
		assertEquals(walked, coin.y, SMALL_ERROR);
	}

	/**
	 * WHAT: clear() stops everything at once.
	 * FUNCTION: Clears in the middle of a huge drop.
	 * WHY: Used when you log out or switch looks.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	@Test
	public void clearStopsEverything()
	{
		drop(ImmersiveDropsConfig.EffectStyle.BEACON, Drops.Tier.HUGE, 1, true, true);
		run(0.6);
		assertFalse(show.isQuiet());
		show.clear();
		assertTrue(show.isQuiet());
	}

	/**
	 * WHAT: Plays one drop.
	 * FUNCTION: Hands the show what the plugin would.
	 * WHY: Used by most tests.
	 * PRE: None.
	 * POST: The build-up starts.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drop(ImmersiveDropsConfig.EffectStyle style, Drops.Tier tier, double size, boolean beam,
		boolean floats)
	{
		DropScene scene = new DropScene(LOOT_SPOT, YOUR_SPOT, TIER_RGB, size * tier.scale, size, tier.step());
		show.drop(scene, style, beam, floats ? ItemID.ABYSSAL_WHIP : HdShow.NO_ITEM, WorldView.TOPLEVEL, 0);
		show.dropWords(scene, style, tier.label, "Abyssal whip", ITEM_VALUE, ItemID.ABYSSAL_WHIP);
	}

	/**
	 * WHAT: One frame: everything moves on, and now and then it's drawn.
	 * FUNCTION: The same order as the plugin and the overlay use. Drops' own lights are also drawn one by one here,
	 * because Lights would hide a mistake.
	 * WHY: Used by every test.
	 * PRE: None.
	 * POST: FRAME_STEP has passed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void frame()
	{
		clock += FRAME_STEP;
		props.update(clock);
		show.update(FRAME_STEP, 1);
		frames++;
		if (frames % DRAW_EVERY != 0)
		{
			return;
		}
		show.drawLight(brush);
		for (Light light : show.getLights().getLive())
		{
			light.drawGround(brush, show.getHd().getPainter());
			light.drawAir(brush, show.getHd().getPainter());
		}
		show.drawWords(brush, new Font(Font.DIALOG, Font.BOLD, 12), id -> picture,
			new Rectangle(0, 0, PICTURE_SIZE, PICTURE_SIZE));
	}

	/**
	 * WHAT: Lets time pass.
	 * FUNCTION: Plays frames until the time is up.
	 * WHY: Used by most tests.
	 * PRE: None.
	 * POST: The seconds have passed.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void run(double seconds)
	{
		double end = clock + seconds;
		while (clock < end)
		{
			frame();
		}
	}

	/**
	 * WHAT: Checks that what's playing shows something, always has room, and ends.
	 * FUNCTION: Plays it to the end and looks at the lists every frame.
	 * WHY: See everyStyleFitsAndEnds().
	 * PRE: Something was just started.
	 * POST: Nothing plays any more.
	 * RETURN: Nothing.
	 * THROWS: AssertionError when a check fails.
	 */
	private void assertPlaysAndEnds(String what)
	{
		int most = 0;
		for (double time = 0; time < LONG_ENOUGH && !(show.isQuiet() && game.shownCount() == 0); time += FRAME_STEP)
		{
			assertTrue(what + " has too much waiting", show.getCues().count() < Cues.MAX_WAITING);
			frame();
			int pieces = show.getHd().getParticles().getLive().size();
			most = Math.max(most, pieces);
			assertTrue(what + " has too many pieces", pieces < MOST_PIECES);
			assertTrue(what + " has too many lights", show.getLights().getLive().size() < Lights.MAX_LIGHTS);
		}
		assertTrue(what + " shows nothing", most > 0);
		assertTrue(what + " never ends", show.isQuiet());
		assertEquals(what + " leaves an item behind", 0, game.shownCount());
	}

	/**
	 * WHAT: Whether a beam is showing.
	 * FUNCTION: Looks for a LightShaft.
	 * WHY: Used by theBeamFollowsItsSetting().
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when there is one
	 * THROWS: Nothing.
	 */
	private boolean hasShaft()
	{
		return show.getLights().getLive().stream().anyMatch(light -> light instanceof LightShaft);
	}

	/**
	 * WHAT: How many rings are showing now.
	 * FUNCTION: Counts the kit's ring pieces.
	 * WHY: Used by the ring test.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
	private long rings()
	{
		return show.getHd().getParticles().getLive().stream().filter(p -> p.kind.isRing()).count();
	}

	/**
	 * WHAT: Whether the comet's target paints anything as it starts.
	 * FUNCTION: Draws a new one on an empty picture and looks for a painted pixel. Its glow starts from nothing, so
	 * only the rings can be there.
	 * WHY: The target draws its own rings, so rings() doesn't see them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when something was painted
	 * THROWS: Nothing.
	 */
	private boolean targetIsDrawn()
	{
		HdBits bits = new HdBits(show.getHd(), new Lights(), show.getCues(), new You());
		BufferedImage empty = new BufferedImage(PICTURE_SIZE, PICTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D pen = empty.createGraphics();
		new LandingTarget(YOUR_SPOT, YOUR_SPOT, TARGET_RADIUS, 1, TIER_RGB, bits).drawGround(pen,
			show.getHd().getPainter());
		pen.dispose();
		int[] pixels = empty.getRGB(0, 0, PICTURE_SIZE, PICTURE_SIZE, null, 0, PICTURE_SIZE);
		return Arrays.stream(pixels).anyMatch(pixel -> pixel != 0);
	}

	/**
	 * WHAT: How many rings are seen while every moment plays.
	 * FUNCTION: Plays each style, a pet and a log slot to the end and adds up the rings of every frame.
	 * WHY: Used with rings on and off.
	 * PRE: Nothing plays.
	 * POST: Nothing plays.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
	private long ringsSeen()
	{
		long seen = 0;
		for (ImmersiveDropsConfig.EffectStyle style : ImmersiveDropsConfig.EffectStyle.values())
		{
			drop(style, Drops.Tier.HUGE, 1, true, true);
			seen += ringsUntilQuiet();
		}
		show.pet(TIER_RGB, 1, false, "New pet!");
		seen += ringsUntilQuiet();
		show.petArrives(LOOT_SPOT, YOUR_SPOT, TIER_RGB, 1, "Welcome!");
		seen += ringsUntilQuiet();
		show.log(TIER_RGB, 1, "New collection log: ", "Abyssal whip", -1, WorldView.TOPLEVEL, 0);
		return seen + ringsUntilQuiet();
	}

	/**
	 * WHAT: Plays what's going on to the end and counts its rings.
	 * FUNCTION: Adds up rings() for every frame.
	 * WHY: Used by ringsSeen().
	 * PRE: None.
	 * POST: Nothing plays.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
	private long ringsUntilQuiet()
	{
		long seen = 0;
		while (!show.isQuiet())
		{
			frame();
			seen += rings();
		}
		return seen;
	}

	/**
	 * WHAT: How many game items a drop shows.
	 * FUNCTION: Plays it until a second after its burst, counts, and lets it end.
	 * WHY: Used by showsTheRightItems().
	 * PRE: Nothing plays.
	 * POST: Nothing plays.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
	private int itemsShown(ImmersiveDropsConfig.EffectStyle style, Drops.Tier tier, boolean floats)
	{
		drop(style, tier, 1, true, floats);
		run(HdCelebrations.buildSeconds(style, tier.step()) + 1);
		int items = game.shownCount();
		run(LONG_ENOUGH);
		return items;
	}
}
