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
import com.immersivedrops.kit.core.Motion;
import com.immersivedrops.kit.paint.Colours;
import com.immersivedrops.kit.paint.HdPainter;
import com.immersivedrops.kit.particles.Particles;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntFunction;

/**
 * WHAT: The messages of the HD look, such as "Great drop: Abyssal whip (1.5m)", above your head or your pet.
 * FUNCTION: A message is made of parts, each in its own colour, and one part can count up to a value. add() finds a
 * free row for it, update() ages them all and draw() paints them.
 * WHY: The original draws its message across your chest and all in white. Above your head it covers nothing, and the
 * colour tells you the tier before you've read a word.
 * PRE: Client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
final class Words
{
	/** The most messages at once. The oldest goes when there's one too many. */
	static final int MAX_MESSAGES = 6;
	/** How far apart two rows are, in pixels. */
	static final int ROW_PIXELS = 18;
	/** How far a message rises while it shows. */
	static final double RISE_HEIGHT = 10;
	/** How long it takes to pop in, in seconds. */
	static final double POP_SECONDS = 0.25;
	/** The pop is 1 + POP_CUBE * v^3 + POP_SQUARE * v^2, with v from -1 to 0. It grows a bit too big, then settles. */
	static final double POP_CUBE = 2.70158;
	/** The v^2 part of the pop. */
	static final double POP_SQUARE = 1.70158;
	/** How long it takes to fade in, in seconds. */
	static final double FADE_IN_SECONDS = 0.15;
	/** How long it takes to fade out, in seconds. */
	static final double FADE_OUT_SECONDS = 0.5;
	/** How much bigger the message gets for a moment as its count lands. */
	static final double LANDING_EXTRA = 0.2;
	/** How long that moment lasts, in seconds. */
	static final double LANDING_SECONDS = 0.3;
	/** The space between the item's icon and the words, in pixels. */
	static final int ICON_GAP = 4;
	/** How far below its middle the words' line is, in pixels. */
	static final int TEXT_DROP = 4;
	/** The nearest a message comes to the edge of the game, in pixels. */
	static final int EDGE_PIXELS = 8;
	/** The nearest the middle of a message comes to the top of the game, in pixels. */
	static final int TOP_PIXELS = 18;

	/**
	 * WHAT: One piece of a message, in one colour.
	 * FUNCTION: Holds words, or a value to count up to when words is null.
	 * WHY: The tier, the item and the value each have their own colour.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	private static final class Part
	{
		/** The words, or null for a value. */
		private final String words;
		/** The value it counts up to. */
		private final long value;
		/** Its colour, 0xRRGGBB. */
		private final int rgb;

		/**
		 * WHAT: Sets up one part.
		 * FUNCTION: Stores its words or value, and its colour.
		 * WHY: Used by Message.
		 * PRE: None.
		 * POST: The part is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		private Part(String words, long value, int rgb)
		{
			this.words = words;
			this.value = value;
			this.rgb = rgb;
		}
	}

	/**
	 * WHAT: One message, from the moment it pops in until it has faded out.
	 * FUNCTION: say() and count() add parts, from left to right. at() pins it to a spot; without that it follows you.
	 * WHY: Every moment builds its own message this way.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Message
	{
		/** Its parts, from left to right. */
		private final List<Part> parts = new ArrayList<>();
		/** How long it shows, in seconds. */
		private final double seconds;
		/** The item whose icon it shows, or 0 for none. */
		private int itemId;
		/** How high above the ground it is. */
		private double height;
		/** Whether it follows you. */
		private boolean onYou = true;
		/** Where it's pinned when it doesn't follow you, east. */
		private double x;
		/** Where it's pinned when it doesn't follow you, north. */
		private double y;
		/** When its count lands, in seconds after it pops in. 0 when nothing counts. */
		private double landsAt;
		/** How long it has been showing, in seconds. */
		private double age;
		/** Its row when several show together: 0 is the lowest. */
		private int row;

		/**
		 * WHAT: Starts a message.
		 * FUNCTION: Stores how high it is and how long it shows.
		 * WHY: The parts are added after this.
		 * PRE: seconds is above 0.
		 * POST: The message is empty and follows you.
		 * RETURN: Nothing (a constructor).
		 * THROWS: IllegalArgumentException when seconds isn't above 0.
		 */
		Message(double height, double seconds)
		{
			this.height = Checks.finite(height, "height");
			this.seconds = Checks.above(seconds, 0, "seconds");
		}

		/**
		 * WHAT: Adds words in a colour.
		 * FUNCTION: Puts them after what's already there.
		 * WHY: See Part.
		 * PRE: words isn't null.
		 * POST: The message is that much longer.
		 * RETURN: this message
		 * THROWS: NullPointerException without words.
		 */
		Message say(String words, int rgb)
		{
			parts.add(new Part(Checks.notNull(words, "words"), 0, rgb));
			return this;
		}

		/**
		 * WHAT: Adds a value that counts up from nothing.
		 * FUNCTION: It reaches the value after the given seconds, just as the drop bursts.
		 * WHY: Watching it climb is half the fun of a huge drop.
		 * PRE: value and landsAfter are 0 or more.
		 * POST: The message ends with the value in brackets.
		 * RETURN: this message
		 * THROWS: IllegalArgumentException when landsAfter is below 0.
		 */
		Message count(long value, double landsAfter, int rgb)
		{
			landsAt = Checks.notNegative(landsAfter, "landsAfter");
			parts.add(new Part(null, value, rgb));
			return this;
		}

		/**
		 * WHAT: Shows an item's icon in front of the words.
		 * FUNCTION: Stores the item. 0 or less shows no icon.
		 * WHY: You recognise an icon faster than a name.
		 * PRE: None.
		 * POST: The icon is drawn once RuneLite has loaded it.
		 * RETURN: this message
		 * THROWS: Nothing.
		 */
		Message icon(int item)
		{
			itemId = item;
			return this;
		}

		/**
		 * WHAT: Pins the message to a spot instead of to you.
		 * FUNCTION: Stores the spot.
		 * WHY: Your new pet's welcome belongs above the pet.
		 * PRE: Both are local units.
		 * POST: The message stays there when you walk away.
		 * RETURN: this message
		 * THROWS: Nothing.
		 */
		Message at(double east, double north)
		{
			onYou = false;
			x = east;
			y = north;
			return this;
		}

		/**
		 * WHAT: What a part says right now.
		 * FUNCTION: Its words, or the value so far in brackets. finished gives the value it ends on.
		 * WHY: The width is worked out from the end value, so the message doesn't jitter while it counts.
		 * PRE: part belongs to this message.
		 * POST: Nothing changes.
		 * RETURN: the text to draw
		 * THROWS: Nothing.
		 */
		private String textOf(Part part, boolean finished)
		{
			if (part.words != null)
			{
				return part.words;
			}
			double share = finished || !(landsAt > 0) ? 1 : Motion.easeOut(age / landsAt);
			return "(" + Drops.shortValue(Math.round(part.value * share)) + ")";
		}

		/**
		 * WHAT: The whole message as it reads right now.
		 * FUNCTION: Puts the parts together.
		 * WHY: For tests.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: the text
		 * THROWS: Nothing.
		 */
		String text()
		{
			StringBuilder all = new StringBuilder();
			for (Part part : parts)
			{
				all.append(textOf(part, false));
			}
			return all.toString();
		}

		/**
		 * WHAT: Whether two messages are over the same spot.
		 * FUNCTION: Both follow you, or both are pinned to the same place. add() keeps those at one height.
		 * WHY: Those need rows of their own.
		 * PRE: other isn't null.
		 * POST: Nothing changes.
		 * RETURN: true when they would cover each other
		 * THROWS: Nothing.
		 */
		private boolean covers(Message other)
		{
			return onYou ? other.onYou : !other.onYou && x == other.x && y == other.y;
		}

		/**
		 * WHAT: Its row when several show together.
		 * FUNCTION: return row;
		 * WHY: For tests.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: 0 for the lowest
		 * THROWS: Nothing.
		 */
		int getRow()
		{
			return row;
		}

		/**
		 * WHAT: How high above the ground it is.
		 * FUNCTION: return height;
		 * WHY: For tests.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: local units
		 * THROWS: Nothing.
		 */
		double getHeight()
		{
			return height;
		}
	}

	/** The messages showing now, oldest first. */
	private final List<Message> showing = new ArrayList<>();
	/** Where you are. */
	private final You you;
	/** Messages above you can't be lower than this for now: something is showing there. */
	private double lowest;
	/** How much longer that lasts, in seconds. */
	private double lowestFor;

	/**
	 * WHAT: Sets up the messages.
	 * FUNCTION: Stores you.
	 * WHY: Most messages follow you.
	 * PRE: you isn't null.
	 * POST: Nothing shows yet.
	 * RETURN: Nothing (a constructor).
	 * THROWS: NullPointerException without you.
	 */
	Words(You you)
	{
		this.you = Checks.notNull(you, "you");
	}

	/**
	 * WHAT: Shows a message.
	 * FUNCTION: Gives it the lowest free row and adds it. Messages above you all move up to the highest one, or over
	 * whatever is showing there. The oldest message goes first when there are too many.
	 * WHY: A drop, a pet and a new log slot can all come on the same tick. Rows are a fixed number of pixels apart, so
	 * they only keep messages apart that start at the same height.
	 * PRE: message isn't null.
	 * POST: The message shows from the next frame.
	 * RETURN: Nothing.
	 * THROWS: NullPointerException without a message.
	 */
	void add(Message message)
	{
		Checks.notNull(message, "message");
		if (showing.size() >= MAX_MESSAGES)
		{
			showing.remove(0);
		}
		message.row = freeRow(message);
		showing.add(message);
		lift(lowestFor > 0 ? lowest : 0);
	}

	/**
	 * WHAT: Puts every message above you at one height.
	 * FUNCTION: The highest of them, or the given height if that's higher. Their rows stay as they are.
	 * WHY: See add().
	 * PRE: height is in local units.
	 * POST: No message above you is lower than height, and none has moved down.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void lift(double height)
	{
		double highest = height;
		for (Message message : showing)
		{
			highest = message.onYou ? Math.max(highest, message.height) : highest;
		}
		for (Message message : showing)
		{
			message.height = message.onYou ? highest : message.height;
		}
	}

	/**
	 * WHAT: Keeps messages above you clear of something that's showing there.
	 * FUNCTION: Lifts the ones that are lower, and does the same for new ones for the given seconds.
	 * WHY: The collection log's book would cover the message of the drop it came with.
	 * PRE: seconds is above 0.
	 * POST: No message above you is lower than height.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void makeRoom(double height, double seconds)
	{
		lowest = height;
		lowestFor = seconds;
		lift(height);
	}

	/**
	 * WHAT: The lowest row where a message covers no other.
	 * FUNCTION: Counts up from 0 until no message at the same spot has that row.
	 * WHY: Rows free up as messages fade, so the next one starts at the bottom again.
	 * PRE: The message has its spot.
	 * POST: Nothing changes.
	 * RETURN: 0 or more
	 * THROWS: Nothing.
	 */
	private int freeRow(Message message)
	{
		int row = 0;
		boolean taken = true;
		while (taken)
		{
			int wanted = row;
			taken = showing.stream().anyMatch(m -> m != message && m.row == wanted && m.covers(message));
			row += taken ? 1 : 0;
		}
		return row;
	}

	/**
	 * WHAT: Ages every message and removes the finished ones.
	 * FUNCTION: The step is at most Particles.MAX_STEP, so messages stay in time with the rest.
	 * WHY: Called once a frame.
	 * PRE: Client thread. dt is in seconds.
	 * POST: Only messages with time left remain.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void update(double dt)
	{
		double step = dt > 0 ? Math.min(dt, Particles.MAX_STEP) : 0;
		lowestFor = Math.max(0, lowestFor - step);
		for (Iterator<Message> it = showing.iterator(); it.hasNext(); )
		{
			Message message = it.next();
			message.age += step;
			if (message.age >= message.seconds)
			{
				it.remove();
			}
		}
	}

	/**
	 * WHAT: How big a message is right now.
	 * FUNCTION: It pops in a little too big and settles, and swells once more for a moment as its count lands.
	 * WHY: The second swell puts a full stop after the count.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: 1 for normal size
	 * THROWS: Nothing.
	 */
	private static double scaleOf(Message message)
	{
		double v = Math.min(1, message.age / POP_SECONDS) - 1;
		double scale = 1 + POP_CUBE * v * v * v + POP_SQUARE * v * v;
		if (message.landsAt > 0)
		{
			double landing = Motion.clamp((message.age - message.landsAt) / LANDING_SECONDS);
			scale *= 1 + LANDING_EXTRA * Math.sin(landing * Math.PI);
		}
		return scale;
	}

	/**
	 * WHAT: Draws every message.
	 * FUNCTION: Paints each one, oldest first.
	 * WHY: Messages come last, on top of every effect.
	 * PRE: Client thread, while the overlay draws. icons gives an item's icon, or null while it loads. game is the part
	 * of the screen the game is drawn on.
	 * POST: The messages are painted.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void draw(Graphics2D g, HdPainter painter, Font font, IntFunction<BufferedImage> icons, Rectangle game)
	{
		for (Message message : showing)
		{
			drawOne(g, painter, font, message, message.itemId > 0 ? icons.apply(message.itemId) : null, game);
		}
	}

	/**
	 * WHAT: Draws one message.
	 * FUNCTION: Finds its spot on screen, keeps it inside the game, then paints the icon and the parts from left to
	 * right, each with a dark shadow. The graphics state is put back at the end.
	 * WHY: A tall message near the top of the screen would otherwise be cut off.
	 * PRE: See draw().
	 * POST: The message is painted, unless its spot is off screen.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawOne(Graphics2D g, HdPainter painter, Font font, Message message, BufferedImage icon,
		Rectangle game)
	{
		double rise = RISE_HEIGHT * Motion.easeOut(message.age / message.seconds);
		Point2D spot = painter.project(message.onYou ? you.getX() : message.x, message.onYou ? you.getY() : message.y,
			message.height + rise);
		double left = message.seconds - message.age;
		double shown = Motion.smooth(message.age / FADE_IN_SECONDS) * Motion.smooth(left / FADE_OUT_SECONDS);
		double scale = scaleOf(message);
		if (spot == null || !(shown > 0) || !(scale > 0))
		{
			return;
		}
		g.setFont(font);
		FontMetrics metrics = g.getFontMetrics();
		int iconWidth = icon == null ? 0 : icon.getWidth() + ICON_GAP;
		int width = iconWidth;
		for (Part part : message.parts)
		{
			width += metrics.stringWidth(message.textOf(part, true));
		}
		double half = width / 2.0;
		AffineTransform transform = g.getTransform();
		Composite composite = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Motion.clamp(shown)));
		g.translate(inside(spot.getX(), game.getMinX() + half + EDGE_PIXELS, game.getMaxX() - half - EDGE_PIXELS),
			Math.max(game.getMinY() + TOP_PIXELS, spot.getY() - message.row * ROW_PIXELS));
		g.scale(scale, scale);
		double x = Math.floor(-half);
		if (icon != null)
		{
			g.drawImage(icon, (int) x, -icon.getHeight() / 2, null);
		}
		x += iconWidth;
		// Letters are rounded to whole pixels, so words take a little more or less room while the message is popping.
		FontRenderContext context = g.getFontRenderContext();
		for (Part part : message.parts)
		{
			String text = message.textOf(part, false);
			g.setColor(Colours.colour(Colours.BLACK_RGB, 1));
			g.drawString(text, (float) x + 1, TEXT_DROP + 1);
			g.setColor(Colours.colour(part.rgb, 1));
			g.drawString(text, (float) x, TEXT_DROP);
			x += font.getStringBounds(message.textOf(part, true), context).getWidth();
		}
		g.setTransform(transform);
		g.setComposite(composite);
	}

	/**
	 * WHAT: Keeps a number between two others.
	 * FUNCTION: When there's no room between them, it gives the middle.
	 * WHY: A message wider than the game still has to go somewhere.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: value, or the nearest end
	 * THROWS: Nothing.
	 */
	static double inside(double value, double low, double high)
	{
		return low > high ? (low + high) / 2 : Math.max(low, Math.min(high, value));
	}

	/**
	 * WHAT: The messages showing now.
	 * FUNCTION: A view of the list that can't be changed.
	 * WHY: The overlay asks whether there's anything to draw, and tests read them.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the messages, oldest first
	 * THROWS: Nothing.
	 */
	List<Message> getShowing()
	{
		return Collections.unmodifiableList(showing);
	}

	/**
	 * WHAT: Removes every message.
	 * FUNCTION: Empties the list and forgets any room that was made.
	 * WHY: For logging out, changing area and switching looks.
	 * PRE: Client thread.
	 * POST: Nothing shows.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		showing.clear();
		lowestFor = 0;
	}
}
