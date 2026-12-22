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
import com.immersivedrops.kit.hd.HdEffects;
import com.immersivedrops.kit.paint.Colours;
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.paint.Projector;
import com.immersivedrops.kit.particles.Particles;
import com.immersivedrops.kit.props.Props;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;

/**
 * WHAT: Runs the HD look from start to finish: the plugin says what happened, and this plays it.
 * FUNCTION: It owns the kit's effects, Drops' own lights, the waiting list, the items and the messages. drop(), pet(),
 * petArrives() and log() start a moment and put its parts in order. update() moves everything on and draw() paints it.
 * WHY: The order is what makes a moment: first the build-up, then the burst with the beam and the item, and the message
 * with its count landing right on the burst.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HdShow
{
	/** In drop(): no item floats over the loot. */
	static final int NO_ITEM = -1;
	/** Every message comes this long after its moment starts, in seconds. */
	static final double WORDS_AFTER = 0.12;
	/** How high a message is above the ground when it's above your head. */
	static final double WORDS_HEIGHT = 228;
	/** How high it is for Beacon, clear of the star at the top of the ribbons. */
	static final double BEACON_WORDS_HEIGHT = 272;
	/** How high it is for the collection log, clear of the book. */
	static final double LOG_WORDS_HEIGHT = 366;
	/** How high the welcome is above your pet. */
	static final double PET_WORDS_HEIGHT = 118;
	/** A drop's message stays this long after the burst, in seconds. */
	static final double WORDS_AFTER_BURST = 2.1;
	/** The count lands this much before the burst, in seconds, because the message starts a little late. */
	static final double COUNT_LANDS_EARLY = 0.1;
	/** How long a pet's message shows, in seconds. */
	static final double PET_WORDS_SECONDS = 2.4;
	/** How long the collection log's message shows, in seconds. */
	static final double LOG_WORDS_SECONDS = 3;
	/** How white the tier's name is in its message. */
	static final double TIER_WORDS_WHITE = 0.25;
	/** How white a pet's message is. */
	static final double PET_WORDS_WHITE = 0.4;
	/** The lights round the item come this long after the item, in seconds. */
	static final double HALO_AFTER = 0.7;
	/** The lights round the item stay this much shorter than the item, in seconds. */
	static final double HALO_SHORTER = 1.3;
	/** How many more lights circle the item for each better tier. */
	static final int HALO_PER_STEP = 2;
	/** How much further every second light's circle leans, in radians. */
	static final double HALO_LEAN = 2.4;
	/** How white the lights round the item are. */
	static final double HALO_WHITE = 0.45;

	/** Where you are. */
	private final You you = new You();
	/** What's still to come. */
	private final Cues cues = new Cues();
	/** Drops' own lights. */
	private final Lights lights = new Lights();
	/** The messages. */
	private final Words words = new Words(you);
	/** The kit's effects. */
	private final HdEffects hd;
	/** The small pieces everything is made of. */
	private final HdBits bits;
	/** The drop styles. */
	private final HdCelebrations celebrations;
	/** Pets and the collection log. */
	private final HdMoments moments;
	/** The real game items. */
	private final HdItems items;

	/**
	 * WHAT: Sets up the HD look.
	 * FUNCTION: Makes the kit's effects and everything Drops adds to them.
	 * WHY: Made once by the overlay.
	 * PRE: Nothing is null. projector turns a spot in the world into one on screen; clock is the time in seconds the
	 * kit's items run on.
	 * POST: Nothing plays yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException when something is missing.
	 */
	HdShow(Projector projector, Props props, DoubleSupplier clock)
	{
		hd = new HdEffects(new HdPainter(Checks.notNull(projector, "projector")));
		bits = new HdBits(hd, lights, cues, you);
		celebrations = new HdCelebrations(bits, lights, cues, you);
		moments = new HdMoments(bits, lights, cues, you, celebrations, hd.getPainter());
		items = new HdItems(props, lights, you, clock);
	}

	/**
	 * WHAT: Plays a drop: the build-up, then the burst with the beam and the item, and the message.
	 * FUNCTION: The style starts at once. After its build-up come the beam (if it's on), the floating item with its
	 * circling lights (great and huge, if it's on) and Treasure's heap of coins (great and huge).
	 * WHY: Everything waits for the burst, whatever style it is.
	 * PRE: Client thread, and moveYou() was called. floating is the item to float, or NO_ITEM. view and plane are
	 * where you are.
	 * POST: The build-up starts and the rest waits.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException without a scene or style.
	 */
	void drop(DropScene scene, ImmersiveDropsConfig.EffectStyle style, boolean beam, int floating, int view, int plane)
	{
		Checks.notNull(scene, "scene");
		Checks.notNull(style, "style");
		boolean floats = floating != NO_ITEM && scene.step > 0;
		celebrations.play(style, scene);
		cues.after(HdCelebrations.buildSeconds(style, scene.step), () ->
		{
			if (beam)
			{
				celebrations.beam(scene);
			}
			if (floats)
			{
				items.floatItem(floating, scene, view, plane);
				cues.after(HALO_AFTER, () -> halo(scene));
			}
			if (style == ImmersiveDropsConfig.EffectStyle.TREASURE && scene.step > 0)
			{
				items.coinHeap(scene, view, plane);
			}
		});
	}

	/**
	 * WHAT: The lights that circle the floating item: two for a great drop, four for a huge one.
	 * FUNCTION: They're spaced evenly, and every second one leans the other way.
	 * WHY: They frame the item.
	 * PRE: Client thread. The scene is a great or huge drop.
	 * POST: The lights are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void halo(DropScene scene)
	{
		int count = scene.step * HALO_PER_STEP;
		for (int i = 0; i < count; i++)
		{
			lights.add(new HaloLight(scene.lootX, scene.lootY, i * Particles.FULL_CIRCLE / count, i % 2 * HALO_LEAN,
				HdItems.floatSeconds(scene.step) - HALO_SHORTER, HdBits.paler(scene.rgb, HALO_WHITE)));
		}
	}

	/**
	 * WHAT: The message of a drop: the tier in its colour, the item in white and the value in gold, counting up.
	 * FUNCTION: The count lands right as the drop bursts. Beacon's message sits higher, clear of its star.
	 * WHY: The same words as the original look, easier to read at a glance.
	 * PRE: Client thread. The parts aren't null; itemId is the item for the icon.
	 * POST: The message shows after WORDS_AFTER.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void dropWords(DropScene scene, ImmersiveDropsConfig.EffectStyle style, String tier, String item, long value,
		int itemId)
	{
		double build = HdCelebrations.buildSeconds(style, scene.step);
		double height = style == ImmersiveDropsConfig.EffectStyle.BEACON ? BEACON_WORDS_HEIGHT : WORDS_HEIGHT;
		tell(new Words.Message(height, build + WORDS_AFTER_BURST).icon(itemId)
			.say(tier + ": ", HdBits.paler(scene.rgb, TIER_WORDS_WHITE)).say(item + " ", Colours.WHITE_RGB)
			.count(value, build - COUNT_LANDS_EARLY, HdBits.GOLD_RGB));
	}

	/**
	 * WHAT: Plays a pet drop with its message.
	 * FUNCTION: Hearts round you, and the words above your head.
	 * WHY: Called when the game says you got a pet, or would have.
	 * PRE: Client thread, and moveYou() was called. text isn't null; size is above 0.
	 * POST: The hearts start.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void pet(int rgb, double size, boolean again, String text)
	{
		moments.pet(rgb, size, again);
		tell(new Words.Message(WORDS_HEIGHT, PET_WORDS_SECONDS).say(text, HdBits.paler(rgb, PET_WORDS_WHITE)));
	}

	/**
	 * WHAT: Plays your new pet appearing, with its welcome.
	 * FUNCTION: Light and hearts round the pet, and the words above it.
	 * WHY: Called once the pet is standing there.
	 * PRE: Client thread. (x, y) is where the pet is. text isn't null; size is above 0.
	 * POST: The light starts to gather.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void petArrives(double x, double y, int rgb, double size, String text)
	{
		moments.petArrives(x, y, rgb, size);
		tell(new Words.Message(PET_WORDS_HEIGHT, PET_WORDS_SECONDS).say(text, HdBits.paler(rgb, PET_WORDS_WHITE))
			.at(x, y));
	}

	/**
	 * WHAT: Plays a new collection log slot: the book, the item dropping in, the light and the message.
	 * FUNCTION: Messages above you move up while the book is there, so nothing covers anything.
	 * WHY: A log slot often comes on the same tick as a drop.
	 * PRE: Client thread, and moveYou() was called. The words aren't null; itemId is 0 or less when it isn't known.
	 * POST: The book rises.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void log(int rgb, double size, String lead, String item, int itemId, int view, int plane)
	{
		words.makeRoom(LOG_WORDS_HEIGHT, HdItems.BOOK_SECONDS);
		moments.log(rgb, size);
		items.logBook(itemId, rgb, view, plane);
		tell(new Words.Message(LOG_WORDS_HEIGHT, LOG_WORDS_SECONDS).icon(itemId).say(lead, rgb)
			.say(item, Colours.WHITE_RGB));
	}

	/**
	 * WHAT: Shows a message a beat after its moment starts.
	 * FUNCTION: Waits WORDS_AFTER, then adds it.
	 * WHY: The eye goes to the light first, then to the words.
	 * PRE: message isn't null.
	 * POST: The message waits.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void tell(Words.Message message)
	{
		cues.after(WORDS_AFTER, () -> words.add(message));
	}

	/**
	 * WHAT: Tells everything where you are.
	 * FUNCTION: Passes it on to You.
	 * WHY: Called every frame, and before a moment starts.
	 * PRE: Client thread. Local units in the world view the moment plays in.
	 * POST: What follows you uses the new spot.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void moveYou(double x, double y)
	{
		you.moveTo(x, y);
	}

	/**
	 * WHAT: Turns the rings on the ground on or off.
	 * FUNCTION: Passes it on to the kit, which leaves new rings out, and ends the ones already showing.
	 * WHY: The Ground rings setting.
	 * PRE: Client thread.
	 * POST: Rings follow the setting.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setRings(boolean shown)
	{
		hd.getParticles().setRings(shown);
		if (!shown)
		{
			hd.getParticles().getLive().stream().filter(p -> p.kind.isRing()).forEach(p -> p.endSoon(0));
		}
	}

	/**
	 * WHAT: Moves everything on by one frame.
	 * FUNCTION: What's due starts first, then the kit moves its pieces, and then Drops' own lights move. Coins on their
	 * way to you are moved last, so the kit can't undo it.
	 * WHY: The order matters; see HomingCoin.
	 * PRE: Client thread. dt is in seconds; cameraAngle is the camera's turn in radians.
	 * POST: Everything is where it belongs.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt, double cameraAngle)
	{
		hd.getPainter().setCameraSide(Math.cos(cameraAngle), Math.sin(cameraAngle));
		cues.update(dt);
		hd.update(dt);
		lights.update(dt);
		words.update(dt);
	}

	/**
	 * WHAT: Draws the light.
	 * FUNCTION: First what lies on the ground, then the kit's pieces, then Drops' own lights in the air.
	 * WHY: Nothing on the ground may cover something in the air.
	 * PRE: Client thread, while the overlay draws.
	 * POST: Everything but the messages is painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void drawLight(Graphics2D g)
	{
		lights.drawGround(g, hd.getPainter());
		hd.draw(g);
		lights.drawAir(g, hd.getPainter());
	}

	/**
	 * WHAT: Draws the messages.
	 * FUNCTION: Passes it on to Words.
	 * WHY: Kept apart from the light, so a problem with one never stops the other.
	 * PRE: Client thread, while the overlay draws. See Words.draw().
	 * POST: The messages are painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void drawWords(Graphics2D g, Font font, IntFunction<BufferedImage> icons, Rectangle game)
	{
		words.draw(g, hd.getPainter(), font, icons, game);
	}

	/**
	 * WHAT: Whether nothing is playing or waiting.
	 * FUNCTION: Checks every list.
	 * WHY: The overlay skips its work then.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: true when there's nothing to do
	 * THROWS: Nothing.
	 */
	boolean isQuiet()
	{
		return cues.count() == 0 && lights.getLive().isEmpty() && words.getShowing().isEmpty()
			&& hd.getParticles().getLive().isEmpty();
	}

	/**
	 * WHAT: Stops everything at once.
	 * FUNCTION: Empties every list. The items are cleared by the overlay, which owns them.
	 * WHY: For logging out, changing area, switching looks and turning the plugin off.
	 * PRE: Client thread.
	 * POST: isQuiet() is true.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		cues.clear();
		lights.clear();
		words.clear();
		hd.clear();
	}

	/**
	 * WHAT: The kit's effects.
	 * FUNCTION: return hd;
	 * WHY: Tests count the pieces.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the effects
	 * THROWS: Nothing.
	 */
	HdEffects getHd()
	{
		return hd;
	}

	/**
	 * WHAT: Drops' own lights.
	 * FUNCTION: return lights;
	 * WHY: Tests look at what was added.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the lights
	 * THROWS: Nothing.
	 */
	Lights getLights()
	{
		return lights;
	}

	/**
	 * WHAT: The waiting list.
	 * FUNCTION: return cues;
	 * WHY: Tests check that it never fills up.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the cues
	 * THROWS: Nothing.
	 */
	Cues getCues()
	{
		return cues;
	}

	/**
	 * WHAT: The messages.
	 * FUNCTION: return words;
	 * WHY: Tests read them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the messages
	 * THROWS: Nothing.
	 */
	Words getWords()
	{
		return words;
	}
}
