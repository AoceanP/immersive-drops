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
import com.immersivedrops.kit.core.GameUnits;
import com.immersivedrops.kit.core.Motion;
import com.immersivedrops.kit.particles.Particles;
import com.immersivedrops.kit.props.Prop;
import com.immersivedrops.kit.props.PropGroup;
import com.immersivedrops.kit.props.PropPath;
import com.immersivedrops.kit.props.PropPose;
import com.immersivedrops.kit.props.Props;
import java.util.function.DoubleSupplier;
import net.runelite.api.gameval.ItemID;

/**
 * WHAT: The real game items of the HD look: the drop floating over the loot, the heap of coins beside it, and the
 * collection log with the new item falling into it.
 * FUNCTION: Each item gets a path that says where it is, how it's turned and how big it is at any moment. The kit moves
 * it along that path every frame.
 * WHY: Working it all out from the time gives smooth movement at any frame rate.
 * PRE: Client thread, because game objects may only be touched there.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class HdItems
{
	/** How long a good drop's item would float, in seconds. */
	static final double FLOAT_SECONDS = 2.7;
	/** How much longer each better tier's item floats, in seconds. */
	static final double FLOAT_STEP_SECONDS = 0.5;
	/** How long a good drop's heap of coins would stay, in seconds. */
	static final double HEAP_SECONDS = 3.2;
	/** How much longer each better tier's heap stays, in seconds. */
	static final double HEAP_STEP_SECONDS = 0.4;
	/** How big a great drop's heap of coins is. */
	static final double GREAT_HEAP_SIZE = 1.15;
	/** How big a huge drop's heap of coins is. */
	static final double HUGE_HEAP_SIZE = 1.7;
	/** How far west of the loot the heap is. */
	static final double HEAP_WEST = 40;
	/** How far north of the loot the heap is. */
	static final double HEAP_NORTH = 4;
	/** Which way the heap is turned, in radians. */
	static final double HEAP_TURN = 0.8;
	/** How long the log book stays, in seconds. */
	static final double BOOK_SECONDS = 3.4;
	/** An item changes size in this many steps between nothing and full size. More steps would fill the model cache. */
	static final int SIZE_STEPS = 16;
	/** The game's turn units in one radian. */
	static final double TURN_UNITS = GameUnits.FULL_TURN / Particles.FULL_CIRCLE;

	/**
	 * WHAT: The path of the drop over the loot: it lifts off, floats while it turns, and sinks back.
	 * FUNCTION: lift goes from 0 to 1 at the start and sink from 0 to 1 at the end. Its height is the two together,
	 * with a slow bob on top.
	 * WHY: The original pops up and vanishes. Sinking back into the loot ends it properly.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class FloatPath implements PropPath
	{
		/** How long it takes to lift off, in seconds. */
		static final double LIFT_SECONDS = 0.95;
		/** How long it takes to sink back, in seconds. */
		static final double SINK_SECONDS = 0.6;
		/** How high it starts. */
		static final double START_HEIGHT = 6;
		/** How far it lifts. */
		static final double LIFT_HEIGHT = 128;
		/** How far it turns while it lifts off, in radians. */
		static final double LIFT_TURN = 5.5;
		/** How long that turn takes to slow down, in seconds. */
		static final double LIFT_TURN_SECONDS = 1.4;
		/** How fast it keeps turning, in radians a second. */
		static final double TURN_RATE = 1.1;
		/** How long it takes to grow, in seconds. */
		static final double GROW_SECONDS = 0.3;
		/** How much smaller it gets as it sinks. */
		static final double SINK_SHRINK = 0.85;
		/** How big it is while it floats. */
		static final double FLOAT_SIZE = 1.12;

		/** Where the loot is, east. */
		private final double x;
		/** Where the loot is, north. */
		private final double y;
		/** How long it all takes, in seconds. */
		private final double seconds;

		/**
		 * WHAT: Sets up the path over one loot.
		 * FUNCTION: Stores where and how long.
		 * WHY: Better drops float longer.
		 * PRE: seconds is above 0.
		 * POST: The path is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: IllegalArgumentException when seconds isn't above 0.
		 */
		FloatPath(double x, double y, double seconds)
		{
			this.x = x;
			this.y = y;
			this.seconds = Checks.above(seconds, 0, "seconds");
		}

		/**
		 * WHAT: Where the item is at an age.
		 * FUNCTION: See the class.
		 * WHY: The kit and the item's glow both ask this.
		 * PRE: age is in seconds. pose isn't null.
		 * POST: pose is filled in.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		public void at(double age, PropPose pose)
		{
			double sunk = Motion.smooth((age - seconds + SINK_SECONDS) / SINK_SECONDS);
			double up = Motion.smooth(age / LIFT_SECONDS) * (1 - sunk);
			pose.x = x;
			pose.y = y;
			pose.z = START_HEIGHT + LIFT_HEIGHT * up + Math.sin(age * HaloLight.BOB_RATE) * HaloLight.BOB_HEIGHT * up;
			pose.orientation = (LIFT_TURN * Motion.easeOut(age / LIFT_TURN_SECONDS) + age * TURN_RATE) * TURN_UNITS;
			pose.size = Motion.smooth(age / GROW_SECONDS) * (1 - SINK_SHRINK * sunk) * FLOAT_SIZE;
		}
	}

	/**
	 * WHAT: The path of the coin heap beside the loot. It only grows and shrinks.
	 * FUNCTION: It swells a little too big as it builds up, settles, and shrinks away at the end.
	 * WHY: The coins that burst out have to come from somewhere.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class HeapPath implements PropPath
	{
		/** How long it takes to grow, in seconds. */
		static final double GROW_SECONDS = 0.7;
		/** How long the swell lasts, in seconds. */
		static final double SWELL_SECONDS = 0.9;
		/** How much too big it gets. */
		static final double SWELL_EXTRA = 0.12;
		/** How long it takes to shrink away, in seconds. */
		static final double SHRINK_SECONDS = 0.5;

		/** Where the heap is, east. */
		private final double x;
		/** Where the heap is, north. */
		private final double y;
		/** How long it stays, in seconds. */
		private final double seconds;
		/** How big it is. */
		private final double size;

		/**
		 * WHAT: Sets up the heap beside one loot.
		 * FUNCTION: Stores where, how long and how big.
		 * WHY: Huge drops get a bigger heap that stays longer.
		 * PRE: seconds and size are above 0.
		 * POST: The path is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: IllegalArgumentException when seconds or size isn't above 0.
		 */
		HeapPath(double x, double y, double seconds, double size)
		{
			this.x = x;
			this.y = y;
			this.seconds = Checks.above(seconds, 0, "seconds");
			this.size = Checks.above(size, 0, "size");
		}

		/**
		 * WHAT: How big the heap is at an age.
		 * FUNCTION: See the class.
		 * WHY: The kit asks this every frame.
		 * PRE: age is in seconds. pose isn't null.
		 * POST: pose is filled in.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		public void at(double age, PropPose pose)
		{
			double swell = SWELL_EXTRA * Math.sin(Motion.clamp(age / SWELL_SECONDS) * Math.PI);
			pose.x = x;
			pose.y = y;
			pose.z = 0;
			pose.orientation = HEAP_TURN * TURN_UNITS;
			pose.size = size * (Motion.smooth(age / GROW_SECONDS) + swell)
				* (1 - Motion.smooth((age - seconds + SHRINK_SECONDS) / SHRINK_SECONDS));
		}
	}

	/**
	 * WHAT: The path of the collection log above you.
	 * FUNCTION: It rises and turns into place, hops as the item goes in, and shrinks away. It stays above you
	 * if you walk.
	 * WHY: The real log book says at a glance what this is about.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class BookPath implements PropPath
	{
		/** How high it starts. */
		static final double START_HEIGHT = 205;
		/** How high it ends up. */
		static final double END_HEIGHT = 250;
		/** How long it takes to rise, in seconds. */
		static final double RISE_SECONDS = 0.6;
		/** How fast it bobs, in radians a second. */
		static final double BOB_RATE = 2.4;
		/** How far it bobs. */
		static final double BOB_HEIGHT = 3;
		/** How far it turns into place, in radians. */
		static final double OPENING_TURN = 3.6;
		/** How long that turn takes, in seconds. */
		static final double OPENING_SECONDS = 1.1;
		/** How fast it keeps turning, in radians a second. */
		static final double TURN_RATE = 0.7;
		/** How big it is. */
		static final double BOOK_SIZE = 1.5;
		/** How long it takes to grow, in seconds. */
		static final double GROW_SECONDS = 0.35;
		/** How much bigger it hops as the item goes in. */
		static final double HOP_EXTRA = 0.28;
		/** How long the hop lasts, in seconds. */
		static final double HOP_SECONDS = 0.35;
		/** How long it takes to shrink away, in seconds. */
		static final double SHRINK_SECONDS = 0.4;

		/** Where you are. */
		private final You you;

		/**
		 * WHAT: Sets up the path above you.
		 * FUNCTION: Stores you.
		 * WHY: The book follows you.
		 * PRE: you isn't null.
		 * POST: The path is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: NullPointerException without you.
		 */
		BookPath(You you)
		{
			this.you = Checks.notNull(you, "you");
		}

		/**
		 * WHAT: Where the book is at an age.
		 * FUNCTION: See the class.
		 * WHY: The kit and the book's glow both ask this.
		 * PRE: age is in seconds. pose isn't null.
		 * POST: pose is filled in.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		public void at(double age, PropPose pose)
		{
			double hop = HOP_EXTRA * Math.sin(Motion.clamp((age - HdMoments.LOG_SHUT_SECONDS) / HOP_SECONDS) * Math.PI);
			pose.x = you.getX();
			pose.y = you.getY();
			pose.z = Motion.lerp(START_HEIGHT, END_HEIGHT, Motion.easeOut(age / RISE_SECONDS))
				+ Math.sin(age * BOB_RATE) * BOB_HEIGHT;
			pose.orientation = (OPENING_TURN * Motion.easeOut(age / OPENING_SECONDS) + age * TURN_RATE) * TURN_UNITS;
			pose.size = BOOK_SIZE * (Motion.smooth(age / GROW_SECONDS) + hop)
				* (1 - Motion.smooth((age - BOOK_SECONDS + SHRINK_SECONDS) / SHRINK_SECONDS));
		}
	}

	/**
	 * WHAT: The path of the new item into the collection log.
	 * FUNCTION: It appears above the book, waits a moment, then drops in while it spins faster and shrinks.
	 * WHY: You see which item filled the slot, and where it went.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class IntoBookPath implements PropPath
	{
		/** It starts to fall after this many seconds. */
		static final double FALL_AFTER = 0.55;
		/** How high it waits. */
		static final double WAIT_HEIGHT = 316;
		/** How high it is as it goes in. */
		static final double END_HEIGHT = 258;
		/** Which way it starts, in radians. */
		static final double START_TURN = 2;
		/** How fast it turns, in radians a second. */
		static final double TURN_RATE = 4;
		/** How much further it turns while it falls, in radians. */
		static final double FALL_TURN = 5;
		/** How big it is. */
		static final double ITEM_SIZE = 0.95;
		/** It starts to grow after this many seconds. */
		static final double GROW_AFTER = 0.15;
		/** How long it takes to grow, in seconds. */
		static final double GROW_SECONDS = 0.3;
		/** How much smaller it gets as it falls in. */
		static final double FALL_SHRINK = 0.75;

		/** Where you are. */
		private final You you;

		/**
		 * WHAT: Sets up the path above you.
		 * FUNCTION: Stores you.
		 * WHY: The item follows you, like the book.
		 * PRE: you isn't null.
		 * POST: The path is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: NullPointerException without you.
		 */
		IntoBookPath(You you)
		{
			this.you = Checks.notNull(you, "you");
		}

		/**
		 * WHAT: Where the item is at an age.
		 * FUNCTION: See the class.
		 * WHY: The kit asks this every frame.
		 * PRE: age is in seconds. pose isn't null.
		 * POST: pose is filled in.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		public void at(double age, PropPose pose)
		{
			double fallen = Light.easeIn((age - FALL_AFTER) / (HdMoments.LOG_SHUT_SECONDS - FALL_AFTER));
			pose.x = you.getX();
			pose.y = you.getY();
			pose.z = Motion.lerp(WAIT_HEIGHT, END_HEIGHT, fallen);
			pose.orientation = (START_TURN + TURN_RATE * age + FALL_TURN * fallen) * TURN_UNITS;
			pose.size = ITEM_SIZE * Motion.smooth((age - GROW_AFTER) / GROW_SECONDS) * (1 - FALL_SHRINK * fallen);
		}
	}

	/** The kit's items in the world. */
	private final Props props;
	/** Drops' own lights, for the glows. */
	private final Lights lights;
	/** Where you are. */
	private final You you;
	/** The time in seconds, the same one the kit's items run on. */
	private final DoubleSupplier clock;

	/**
	 * WHAT: Sets up the items.
	 * FUNCTION: Stores where they go and the clock they run on.
	 * WHY: Made once by HdShow.
	 * PRE: Nothing is null.
	 * POST: Items can be shown.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException when something is missing.
	 */
	HdItems(Props props, Lights lights, You you, DoubleSupplier clock)
	{
		this.props = Checks.notNull(props, "props");
		this.lights = Checks.notNull(lights, "lights");
		this.you = Checks.notNull(you, "you");
		this.clock = Checks.notNull(clock, "clock");
	}

	/**
	 * WHAT: How long the drop floats over the loot.
	 * FUNCTION: FLOAT_SECONDS plus a bit for each better tier.
	 * WHY: The lights round it stop a little earlier, so they need to know.
	 * PRE: step is 0, 1 or 2.
	 * POST: Nothing changes.
	 * RETURN: seconds
	 * THROWS: Nothing.
	 */
	static double floatSeconds(int step)
	{
		return FLOAT_SECONDS + step * FLOAT_STEP_SECONDS;
	}

	/**
	 * WHAT: Floats the drop over the loot, with a soft glow.
	 * FUNCTION: Shows the item on a FloatPath.
	 * WHY: Plays with the burst of a great or huge drop when Item rises is on.
	 * PRE: Client thread. itemId is a real item.
	 * POST: The item rises, unless the game has no model for it.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void floatItem(int itemId, DropScene scene, int view, int plane)
	{
		double seconds = floatSeconds(scene.step);
		PropPath path = new FloatPath(scene.lootX, scene.lootY, seconds);
		if (show(itemId, path, seconds, view, plane))
		{
			lights.add(new ItemGlow(path, seconds, scene.rgb));
		}
	}

	/**
	 * WHAT: Puts a heap of real coins beside the loot.
	 * FUNCTION: Shows the game's own coins on a HeapPath, bigger and longer for a huge drop.
	 * WHY: Treasure's great and huge drops look like treasure.
	 * PRE: Client thread. The scene is a great or huge drop.
	 * POST: The heap grows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void coinHeap(DropScene scene, int view, int plane)
	{
		double seconds = HEAP_SECONDS + scene.step * HEAP_STEP_SECONDS;
		double size = scene.step > 1 ? HUGE_HEAP_SIZE : GREAT_HEAP_SIZE;
		show(ItemID.FAKE_COINS, new HeapPath(scene.lootX - HEAP_WEST, scene.lootY + HEAP_NORTH, seconds, size), seconds,
			view, plane);
	}

	/**
	 * WHAT: Opens the collection log above you and drops the new item into it.
	 * FUNCTION: Shows the game's own log book, with a gold glow, and the item when it's known.
	 * WHY: The log's chat line only gives a name, so sometimes the item itself isn't known. The book still shows.
	 * PRE: Client thread. itemId is 0 or less when the item isn't known.
	 * POST: The book rises.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void logBook(int itemId, int rgb, int view, int plane)
	{
		PropPath path = new BookPath(you);
		if (show(ItemID.COLLECTION_LOG, path, BOOK_SECONDS, view, plane))
		{
			lights.add(new ItemGlow(path, BOOK_SECONDS, rgb));
		}
		if (itemId > 0)
		{
			show(itemId, new IntoBookPath(you), HdMoments.LOG_SHUT_SECONDS, view, plane);
		}
	}

	/**
	 * WHAT: Shows one item on a path.
	 * FUNCTION: Asks the kit for the item's model at full size first, and leaves it out if there is none. Its size
	 * changes in small steps, so only a few models are ever built.
	 * WHY: The one place that touches the kit's items.
	 * PRE: Client thread. seconds is above 0.
	 * POST: The item shows until its time is up.
	 * RETURN: true when it shows
	 * THROWS: Nothing.
	 */
	private boolean show(int itemId, PropPath path, double seconds, int view, int plane)
	{
		if (props.getModels().item(itemId, GameUnits.NORMAL_SCALE, 0) == null)
		{
			return false;
		}
		props.setView(view);
		double now = clock.getAsDouble();
		Prop prop = props.launch((size, time) -> props.getModels().item(itemId, scaleFor(size), 0), PropGroup.FLOATING,
			plane, path, now);
		if (prop == null)
		{
			return false;
		}
		prop.expires = now + seconds;
		return true;
	}

	/**
	 * WHAT: The model size to use for a size on the path.
	 * FUNCTION: Rounds to the nearest of SIZE_STEPS steps, and never goes below one step.
	 * WHY: Every size is a model of its own that has to be built and kept.
	 * PRE: size is a number.
	 * POST: Nothing changes.
	 * RETURN: the kit's model scale, where GameUnits.NORMAL_SCALE is full size
	 * THROWS: Nothing.
	 */
	static int scaleFor(double size)
	{
		int step = GameUnits.NORMAL_SCALE / SIZE_STEPS;
		return Math.max(1, (int) Math.round(size * SIZE_STEPS)) * step;
	}
}
