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

import com.immersivedrops.kit.core.Motion;
import com.immersivedrops.kit.props.Props;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The drawing layer on top of the game, for both looks.
 * FUNCTION: Every frame RuneLite calls render(). It moves everything by however much time has passed and draws it. The
 * original look is the particles, drawn with drawParticle(), and the pops, drawn with drawPop(). The HD look is all in
 * HdShow. It stops early when there's nothing to draw.
 * WHY: Light, glints and rising text are cheap to draw as an overlay, and they move smoothly at any frame rate.
 * PRE: Everything runs on the client thread, the same thread that adds particles and pops.
 * POST: Particles and pops age with real time and are removed when they're done.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class DropOverlay extends Overlay
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(DropOverlay.class);

	/** Each particle's colour, with its most solid opacity as the alpha. shade() fades it. */
	private static final Color CHIP_COLOUR = new Color(178, 132, 74, 230); // wood chips
	private static final Color SPARK_TRAIL_COLOUR = new Color(255, 205, 90, 220); // a spark's streak
	private static final Color SPARK_HEAD_COLOUR = new Color(255, 250, 220, 240); // a spark's bright tip
	private static final Color DUST_COLOUR = new Color(205, 195, 180, 90); // dust clouds
	private static final Color SMOKE_COLOUR = new Color(50, 46, 44, 150); // smoke
	private static final Color STEAM_COLOUR = new Color(245, 248, 255, 80); // steam
	private static final Color DROPLET_COLOUR = new Color(205, 232, 255, 210); // water droplets
	private static final Color EMBER_GLOW_COLOUR = new Color(255, 160, 60, 160); // an ember's glow
	private static final Color EMBER_CORE_COLOUR = new Color(255, 220, 140, 230); // an ember's core
	private static final Color BUBBLE_COLOUR = new Color(190, 240, 210, 200); // bubbles
	private static final Color BUBBLE_SHINE_COLOUR = new Color(255, 255, 255, 180); // a bubble's shine
	private static final Color GLINT_COLOUR = new Color(255, 236, 170, 230); // glints and stars
	private static final Color LEAF_COLOUR = new Color(110, 170, 80, 230); // leaves
	private static final Color MOTE_GLOW_COLOUR = new Color(255, 240, 190, 150); // a mote's halo
	private static final Color MOTE_CORE_COLOUR = new Color(255, 255, 235, 230); // a mote's core
	private static final Color MAGIC_GLOW_COLOUR = new Color(120, 255, 130, 170); // magic's glow
	private static final Color MAGIC_CORE_COLOUR = new Color(220, 255, 220, 240); // magic's core
	private static final Color SOIL_COLOUR = new Color(96, 70, 44, 230); // soil
	private static final Color STONE_COLOUR = new Color(132, 126, 118, 235); // stone chips
	private static final Color FALLING_LEAF_COLOUR = new Color(96, 152, 64, 230); // falling leaves
	private static final Color SHAVING_COLOUR = new Color(214, 176, 112, 220); // wood shavings
	private static final Color COIN_COLOUR = new Color(255, 204, 64, 240); // a coin's face
	private static final Color COIN_RIM_COLOUR = new Color(170, 112, 18, 240); // a coin's edge
	private static final Color SHINE_COLOUR = new Color(255, 255, 240, 220); // the shine on coins and hearts
	/** How fast a coin flips over, in turns a second, and the thinnest it gets when side-on, in pixels. */
	static final double COIN_FLIP_SPEED = 9;
	static final double COIN_EDGE_PIXELS = 0.8;
	/** How far a heart sways side to side, in pixels, and how fast. */
	static final double HEART_SWAY_PIXELS = 4;
	static final double HEART_SWAY_SPEED = 3;
	/** Particles fade in over this first part of their life, and start fading out at this point. */
	static final double FADE_IN = 0.08;
	static final double FADE_OUT_FROM = 0.66;
	/** A spark's streak is as long as the distance it covers in this many seconds. */
	static final double SPARK_TAIL_SECONDS = 0.03;

	/** How long an item pop lasts, in seconds. */
	static final double POP_SECONDS = 1.3;
	/** How far apart the two spots are that show a boat's turn, in local units. Further apart is more exact. */
	private static final int TURN_REACH = 1024;
	/** Nanoseconds in a second. */
	private static final double NANOS_PER_SECOND = 1e9;
	/** How high a pop starts above where it was placed, and how far it rises. */
	static final int POP_HEIGHT = 150;
	static final int POP_RISE = 40;

	/**
	 * WHAT: One item pop: the icon, the text, where and when.
	 * FUNCTION: lane is the row it rises in, so pops that arrive together don't overlap.
	 * WHY: Several items can arrive at once (a fletching batch, a loot drop), so each pop remembers its own row to
	 * keep them from overlapping.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static final class Pop
	{
		final int itemId;
		final String text;
		final double x;
		final double y;
		final int plane;
		final double start;
		// Its row when several arrive together: 0 is the lowest.
		int lane;

		/**
		 * WHAT: Makes a pop.
		 * FUNCTION: It stores the item, text, spot, floor and start time.
		 * WHY: The plugin makes one for each drop, pet and collection log slot.
		 * PRE: itemId is the item to show, or -1 for text only. (x, y) are local units; start is in seconds.
		 * POST: The pop exists; it shows once addPop() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Pop(int itemId, String text, double x, double y, int plane, double start)
		{
			this.itemId = itemId;
			this.text = text;
			this.x = x;
			this.y = y;
			this.plane = plane;
			this.start = start;
		}
	}

	private final Client client;
	private final ItemManager itemManager;
	private final Particles particles = new Particles(7);
	private final List<Pop> pops = new ArrayList<>();
	/** The real game items both looks put in the world. */
	private final Props props;
	/** The HD look. */
	private final HdShow show;
	private int plane;
	private int view = -1;
	private long lastNanos;

	/**
	 * WHAT: Sets the overlay up to draw over the world.
	 * FUNCTION: OverlayPosition.DYNAMIC and OverlayLayer.ABOVE_SCENE draw it over the game world, and PRIORITY_LOW
	 * keeps it under RuneLite's more important overlays. It also makes the items and the HD look.
	 * WHY: The ceremony belongs in the world, on top of the game but out of the way of other overlays.
	 * PRE: Made by RuneLite's injector when the plugin starts.
	 * POST: The overlay is ready; it draws once the plugin adds it to the overlay manager.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	@Inject
	DropOverlay(Client client, ItemManager itemManager)
	{
		this.client = client;
		this.itemManager = itemManager;
		this.props = new Props(client);
		this.show = new HdShow(this::projectSpot, props, DropOverlay::seconds);
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(Overlay.PRIORITY_LOW);
	}

	/**
	 * WHAT: The overlay's particle system.
	 * FUNCTION: return particles; every effect adds its particles to this one list.
	 * WHY: Every effect in the plugin adds its particles here, so there is exactly one list being drawn.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the particle system
	 * THROWS: Nothing.
	 */
	Particles getParticles()
	{
		return particles;
	}

	/**
	 * WHAT: The real game items the plugin puts in the world.
	 * FUNCTION: return props;
	 * WHY: The original look's rising item and the HD look's items share one set, so clearing it clears both.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the items
	 * THROWS: Nothing.
	 */
	Props getProps()
	{
		return props;
	}

	/**
	 * WHAT: The HD look.
	 * FUNCTION: return show;
	 * WHY: The plugin tells it what happened.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the HD look
	 * THROWS: Nothing.
	 */
	HdShow getShow()
	{
		return show;
	}

	/**
	 * WHAT: The time everything in the world runs on.
	 * FUNCTION: System.nanoTime() in seconds.
	 * WHY: Items, pops and the HD look all have to use the same clock.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds since some fixed moment
	 * THROWS: Nothing.
	 */
	static double seconds()
	{
		return System.nanoTime() / NANOS_PER_SECOND;
	}

	/**
	 * WHAT: Turns the rings on the ground on or off, in both looks.
	 * FUNCTION: Tells the original look's particles and the HD look.
	 * WHY: One setting for every ring.
	 * PRE: Client thread.
	 * POST: Rings already showing are gone when it's off.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setRings(boolean shown)
	{
		particles.rings = shown;
		show.setRings(shown);
	}

	/**
	 * WHAT: Sets which worldview and floor effects are drawn on.
	 * FUNCTION: It stores both; project() uses them to place things on screen. If they changed, the HD look and its
	 * items stop, because what was playing belongs to the old place.
	 * WHY: On a boat everything belongs to the boat's worldview, and on a different floor the projection must use
	 * that floor, or effects would appear in the wrong place.
	 * PRE: view is a worldview id; plane is the floor (0 to 3).
	 * POST: Drawing uses that view and floor from now on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void setView(int view, int plane)
	{
		boolean moved = this.view != view || this.plane != plane;
		if (moved && !show.isQuiet())
		{
			show.clear();
			props.clear(null);
		}
		this.view = view;
		this.plane = plane;
	}

	/** At most this many pops at once, so a fast activity doesn't stack a tower of them. */
	static final int MAX_POPS = 6;
	/** Pops starting this close together (seconds) share the screen, so they take separate rows. */
	static final double TOGETHER_SECONDS = 0.5;
	/** How far apart the rows are, in pixels. */
	static final int LANE_PIXELS = 18;

	/**
	 * WHAT: Shows a new item pop.
	 * FUNCTION: If MAX_POPS are already showing, pops.remove(0) drops the oldest. freeLane() finds a row that isn't
	 * busy, and the pop is added.
	 * WHY: Items often arrive together, and pops drawn on top of each other can't be read.
	 * PRE: Client thread.
	 * POST: The pop is showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void addPop(Pop pop)
	{
		if (pops.size() >= MAX_POPS)
		{
			pops.remove(0);
		}
		pop.lane = freeLane(pops, pop.start);
		pops.add(pop);
	}

	/**
	 * WHAT: The lowest free row for a new pop.
	 * FUNCTION: It collects the rows used by pops that started within TOGETHER_SECONDS, then counts up from 0 to
	 * the first free row.
	 * WHY: Pops that arrive together stack upward in neat rows instead of overlapping. Kept static so it can be
	 * tested.
	 * PRE: pops are the pops showing now; start is the new pop's start time.
	 * POST: Nothing changes.
	 * RETURN: the row number, 0 being the lowest
	 * THROWS: Nothing.
	 */
	static int freeLane(java.util.List<Pop> pops, double start)
	{
		java.util.Set<Integer> taken = new java.util.HashSet<>();
		for (Pop other : pops)
		{
			if (Math.abs(other.start - start) < TOGETHER_SECONDS)
			{
				taken.add(other.lane);
			}
		}
		int lane = 0;
		while (taken.contains(lane))
		{
			lane++;
		}
		return lane;
	}

	/**
	 * WHAT: Removes everything drawn.
	 * FUNCTION: It empties the particles, the pops, the HD look and the items in the world.
	 * WHY: Logging out, hopping worlds or a new map means none of it is in the right place any more.
	 * PRE: Client thread.
	 * POST: Nothing is drawn until new effects play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void clear()
	{
		particles.clear();
		pops.clear();
		show.clear();
		props.clear(null);
	}

	/**
	 * WHAT: Draws one frame of effects.
	 * FUNCTION: dt is the time since the last frame, from System.nanoTime(). Both looks move on by that much. If
	 * there's nothing to draw it returns straight away. Otherwise drawOriginal() and the HD look draw, each through
	 * guardedDraw(), so one that fails is skipped and the rest still show.
	 * WHY: RuneLite calls this every frame. Moving things by real time keeps the motion smooth whatever the frame
	 * rate is.
	 * PRE: Client thread. g is the game's graphics.
	 * POST: Particles have moved and finished pops are gone.
	 * RETURN: null, because this overlay doesn't take up a box of its own
	 * THROWS: Nothing.
	 */
	@Override
	public Dimension render(Graphics2D g)
	{
		long nanos = System.nanoTime();
		double dt = lastNanos == 0 ? 0 : (nanos - lastNanos) / NANOS_PER_SECOND;
		lastNanos = nanos;
		particles.update(dt);
		moveShow(dt);
		boolean quiet = show.isQuiet();
		if (particles.getLive().isEmpty() && pops.isEmpty() && quiet)
		{
			return null;
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		drawOriginal(g, nanos / NANOS_PER_SECOND);
		if (!quiet)
		{
			guardedDraw(g, () -> show.drawLight(g));
			guardedDraw(g, () -> show.drawWords(g, FontManager.getRunescapeBoldFont(), itemManager::getImage,
				gameArea()));
		}
		return null;
	}

	/**
	 * WHAT: Moves the HD look on by one frame.
	 * FUNCTION: Tells it where you are now, if you're still in the world view it plays in, and which way
	 * the camera faces there.
	 * WHY: Coins, ribbons and messages follow you while you walk.
	 * PRE: Client thread. dt is in seconds.
	 * POST: The HD look is up to date. If it fails it's cleared, so it can't fail again on every frame.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private void moveShow(double dt)
	{
		if (show.isQuiet())
		{
			return;
		}
		try
		{
			Player you = client.getLocalPlayer();
			LocalPoint at = you == null ? null : you.getLocalLocation();
			if (at != null && at.getWorldView() == view)
			{
				show.moveYou(at.getX(), at.getY());
			}
			show.update(dt, client.getCameraYaw() * Perspective.UNIT14 - boatTurn());
		}
		catch (RuntimeException e)
		{
			LOG.debug("Stopped the HD look after an error", e);
			show.clear();
		}
	}

	/**
	 * WHAT: How far the boat the HD look plays on is turned.
	 * FUNCTION: Asks the game where the boat's own east ends up in the main world. Off a boat there's no turn.
	 * WHY: Spots on a boat turn with it, but the camera's angle belongs to the main world. Without this the big heart
	 * would be side-on, and lights the wrong size, on a boat that has turned.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the turn in radians
	 * THROWS: Nothing.
	 */
	private double boatTurn()
	{
		if (view == WorldView.TOPLEVEL)
		{
			return 0;
		}
		WorldEntity boat = client.getTopLevelWorldView().worldEntities().byIndex(view);
		if (boat == null)
		{
			return 0;
		}
		return turnBetween(boat.transformToMainWorld(new LocalPoint(0, 0, view)),
			boat.transformToMainWorld(new LocalPoint(TURN_REACH, 0, view)));
	}

	/**
	 * WHAT: The direction from one spot to another.
	 * FUNCTION: The angle of the line between them: 0 is east and a quarter turn is north.
	 * WHY: Used by boatTurn(). Kept static so it can be tested.
	 * PRE: Either may be null.
	 * POST: Nothing changes.
	 * RETURN: the angle in radians, or 0 without both spots
	 * THROWS: Nothing.
	 */
	static double turnBetween(LocalPoint from, LocalPoint to)
	{
		return from == null || to == null ? 0 : Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
	}

	/**
	 * WHAT: The part of the screen the game is drawn on.
	 * FUNCTION: The viewport's corner and size, from the client.
	 * WHY: Messages are kept inside it.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the area, in pixels
	 * THROWS: Nothing.
	 */
	private Rectangle gameArea()
	{
		return new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(), client.getViewportWidth(),
			client.getViewportHeight());
	}

	/**
	 * WHAT: Draws the original look: every particle, then every pop.
	 * FUNCTION: Pops older than POP_SECONDS are removed. Each one is drawn through guardedDraw().
	 * WHY: Exactly as it was before the HD look came along.
	 * PRE: Client thread, while rendering. now is in seconds.
	 * POST: Finished pops are gone.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawOriginal(Graphics2D g, double now)
	{
		for (Particles.Particle p : particles.getLive())
		{
			guardedDraw(g, () -> drawParticle(g, p));
		}
		Iterator<Pop> it = pops.iterator();
		while (it.hasNext())
		{
			Pop pop = it.next();
			double age = (now - pop.start) / POP_SECONDS;
			if (age >= 1)
			{
				it.remove();
				continue;
			}
			guardedDraw(g, () -> drawPop(g, pop, age));
		}
	}

	/**
	 * WHAT: Draws one thing, and puts the drawing settings back afterwards even if it fails.
	 * FUNCTION: It saves g's transform, composite (transparency), paint and stroke, runs draw inside a try, and restores
	 * all four in finally. A RuntimeException is logged at debug level and that one thing is skipped.
	 * WHY: Drawing changes those settings as it goes; if one particle failed halfway, every later one would be drawn
	 * moved, tinted or see-through. This keeps one bad particle from spoiling the frame.
	 * PRE: Client thread, while rendering.
	 * POST: g's settings are as they were before.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void guardedDraw(Graphics2D g, Runnable draw)
	{
		AffineTransform transform = g.getTransform();
		Composite composite = g.getComposite();
		Paint paint = g.getPaint();
		Stroke stroke = g.getStroke();
		try
		{
			draw.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped drawing one effect after an error", e);
		}
		finally
		{
			g.setTransform(transform);
			g.setComposite(composite);
			g.setPaint(paint);
			g.setStroke(stroke);
		}
	}

	/**
	 * WHAT: Turns a spot in the world into a spot on the screen.
	 * FUNCTION: Perspective.localToCanvas() turns a world spot and height into a spot on your screen.
	 * WHY: Everything the overlay draws lives in the world but is painted on the flat screen.
	 * PRE: Client thread. (x, y) are local units; z is the height above the ground.
	 * POST: Nothing changes.
	 * RETURN: the screen point, or null when it's off screen or behind the camera
	 * THROWS: Nothing.
	 */
	private Point project(double x, double y, double z)
	{
		LocalPoint lp = new LocalPoint((int) x, (int) y, view);
		return Perspective.localToCanvas(client, lp, plane, (int) z);
	}

	/**
	 * WHAT: Where a spot in the world is on screen, for the HD look.
	 * FUNCTION: As project(), but as the kind of point the kit takes. A spot that isn't a real number, or that the game
	 * can't place, is nowhere.
	 * WHY: The kit asks for it hundreds of times a frame, so one bad spot mustn't stop the rest.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the spot on screen, or null if it isn't on it
	 * THROWS: Nothing.
	 */
	private Point2D projectSpot(double x, double y, double z)
	{
		if (!Double.isFinite(x + y + z))
		{
			return null;
		}
		try
		{
			Point at = project(x, y, z);
			return at == null ? null : new Point2D.Double(at.getX(), at.getY());
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not place a spot on screen", e);
			return null;
		}
	}

	/**
	 * WHAT: One of the named particle colours, faded.
	 * FUNCTION: It keeps the colour's red, green and blue, and sets its alpha to base.getAlpha() * fraction, so 1 is as
	 * solid as that particle gets and 0 is invisible.
	 * WHY: Every particle fades in and out; this keeps each colour named in one place.
	 * PRE: fraction is 0 to 1.
	 * POST: Nothing changes.
	 * RETURN: the faded colour
	 * THROWS: Nothing.
	 */
	private static Color shade(Color base, double fraction)
	{
		return new Color(base.getRed(), base.getGreen(), base.getBlue(), (int) (base.getAlpha() * fraction));
	}

	/**
	 * WHAT: Makes a see-through colour from a hex colour and an alpha.
	 * FUNCTION: It splits 0xRRGGBB into red, green and blue with shifts, and turns alpha (0 to 1) into 0 to 255.
	 * WHY: Ripples and glows carry their own colour and fade, so they need a colour with a changing alpha.
	 * PRE: alpha is clamped to 0..1.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static Color colour(int rgb, double alpha)
	{
		return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, (int) Math.round(255 * Math.max(0, Math.min(1, alpha))));
	}

	/**
	 * WHAT: Draws one particle in the style of its kind.
	 * FUNCTION: It projects the particle to the screen and works out alpha, which fades in fast and fades out over
	 * the last third of its life. Then a switch on p.kind draws its shape: CHIP is a small spinning rectangle,
	 * SPARK a short streak, DUST a soft round cloud, RIPPLE a flat ellipse that spreads out, GLOW a soft swelling
	 * light, COIN a gold disc that flips as it flies, HEART a swaying heart in the pet colour, and so on.
	 * WHY: Each kind has its own look so a burst of sparks looks nothing like a puff of dust or a splash.
	 * PRE: Client thread, while rendering.
	 * POST: The particle is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawParticle(Graphics2D g, Particles.Particle p)
	{
		Point at = project(p.x, p.y, p.z);
		if (at == null)
		{
			return;
		}
		double life = p.progress();
		// Fade in quickly, fade out over the last third.
		float alpha = (float) (Math.min(1, life / FADE_IN) * (life > FADE_OUT_FROM ? 1 - (life - FADE_OUT_FROM) / (1 - FADE_OUT_FROM) : 1));
		int x = at.getX();
		int y = at.getY();
		switch (p.kind)
		{
			case CHIP:
			{
				AffineTransform t = g.getTransform();
				g.translate(x, y);
				g.rotate(p.age * p.spin);
				g.setColor(shade(CHIP_COLOUR, alpha));
				g.fillRect(-3, -1, 6, 3);
				g.setTransform(t);
				break;
			}
			case SPARK:
			{
				Point tail = project(p.x - p.vx * SPARK_TAIL_SECONDS, p.y - p.vy * SPARK_TAIL_SECONDS, p.z - p.vz * SPARK_TAIL_SECONDS);
				g.setStroke(new BasicStroke(p.size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(shade(SPARK_TRAIL_COLOUR, alpha));
				if (tail != null)
				{
					g.draw(new Line2D.Double(tail.getX(), tail.getY(), x, y));
				}
				g.setColor(shade(SPARK_HEAD_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
				break;
			}
			case DUST:
			{
				double r = p.size * (0.6 + life);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 1f},
					new Color[]{shade(DUST_COLOUR, alpha), shade(DUST_COLOUR, 0)}));
				g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
				break;
			}
			case STEAM:
			case SMOKE:
			{
				// Puffs that swell as they rise: white steam, or dark smoke.
				boolean smoke = p.kind == Particles.Kind.SMOKE;
				double r = p.size * (0.5 + life * (smoke ? 1.5 : 1.2));
				Color c = smoke ? shade(SMOKE_COLOUR, alpha) : shade(STEAM_COLOUR, alpha);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 1f},
					new Color[]{c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
				g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
				break;
			}
			case DROPLET:
				g.setColor(shade(DROPLET_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - 1.2, y - 1.2, 2.4, 2.4));
				break;
			case EMBER:
			{
				float pulse = (float) Math.sin(life * Math.PI);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 4f, new float[]{0f, 1f},
					new Color[]{shade(EMBER_GLOW_COLOUR, pulse), shade(EMBER_GLOW_COLOUR, 0)}));
				g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
				g.setColor(shade(EMBER_CORE_COLOUR, pulse));
				g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
				break;
			}
			case BUBBLE:
				g.setStroke(new BasicStroke(1f));
				g.setColor(shade(BUBBLE_COLOUR, alpha));
				g.draw(new Ellipse2D.Double(x - p.size, y - p.size, p.size * 2, p.size * 2));
				g.setColor(shade(BUBBLE_SHINE_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - p.size * 0.5, y - p.size * 0.6, 1.2, 1.2));
				break;
			case GLINT:
			case STAR:
			{
				// A four-point twinkle that grows and shrinks.
				double r = 1 + p.size * Math.sin(life * Math.PI);
				g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.setColor(shade(GLINT_COLOUR, alpha));
				g.draw(new Line2D.Double(x - r, y, x + r, y));
				g.draw(new Line2D.Double(x, y - r, x, y + r));
				break;
			}
			case LEAF:
			{
				AffineTransform t = g.getTransform();
				g.translate(x, y);
				g.rotate(p.age * p.spin);
				g.setColor(shade(LEAF_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(-3, -1.3, 6, 2.6));
				g.setTransform(t);
				break;
			}
			case MOTE:
			{
				// A soft halo with a bright core, breathing as it rises.
				float glow = (float) Math.sin(life * Math.PI);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 6f, new float[]{0f, 1f},
					new Color[]{shade(MOTE_GLOW_COLOUR, glow), shade(MOTE_GLOW_COLOUR, 0)}));
				g.fill(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
				g.setColor(shade(MOTE_CORE_COLOUR, glow));
				g.fill(new Ellipse2D.Double(x - 1.2, y - 1.2, 2.4, 2.4));
				break;
			}
			case MAGIC:
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 4f, new float[]{0f, 1f},
					new Color[]{shade(MAGIC_GLOW_COLOUR, alpha), shade(MAGIC_GLOW_COLOUR, 0)}));
				g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
				g.setColor(shade(MAGIC_CORE_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - 1, y - 1, 2, 2));
				break;
			case SOIL:
				g.setColor(shade(SOIL_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - 1.5, y - 1.5, 3, 3));
				break;
			case STONE:
			{
				AffineTransform t = g.getTransform();
				g.translate(x, y);
				g.rotate(p.age * p.spin);
				g.setColor(shade(STONE_COLOUR, alpha));
				g.fillRect(-2, -2, 4, 3);
				g.setTransform(t);
				break;
			}
			case FALLING_LEAF:
			{
				// Swings side to side as it falls.
				AffineTransform t = g.getTransform();
				g.translate(x + Math.sin(p.age * 3 + p.spin) * 6, y);
				g.rotate(Math.sin(p.age * 2.5 + p.spin) * 0.9);
				g.setColor(shade(FALLING_LEAF_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(-3.5, -1.5, 7, 3));
				g.setTransform(t);
				break;
			}
			case RIPPLE:
			{
				if (!particles.rings)
				{
					// Ground rings was turned off: rings already spreading disappear at once.
					break;
				}
				// A flat ring on the ground or water, sized by projecting its edge.
				double r = p.size * (0.25 + 0.75 * Motion.easeOut(life));
				Point edge = project(p.x + r, p.y, p.z);
				if (edge != null)
				{
					double rx = Math.max(2, Math.hypot(edge.getX() - x, edge.getY() - y));
					g.setStroke(new BasicStroke(1.6f));
					g.setColor(colour(p.rgb, 0.8 * (1 - life)));
					g.draw(new Ellipse2D.Double(x - rx, y - rx * 0.42, rx * 2, rx * 0.84));
				}
				break;
			}
			case GLOW:
			{
				// A flash of light: swells and fades.
				double k = Math.sin(life * Math.PI);
				Point edge = project(p.x + p.size, p.y, p.z);
				double r = edge == null ? p.size / 4 : Math.max(4, Math.hypot(edge.getX() - x, edge.getY() - y)) * (0.6 + 0.4 * k);
				g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[]{0f, 0.4f, 1f},
					new Color[]{colour(p.rgb, 0.55 * k), colour(p.rgb, 0.2 * k), colour(p.rgb, 0)}));
				g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
				break;
			}
			case COIN:
			{
				// A gold disc that flips over as it flies: its width follows the flip, so it turns edge-on and back.
				double flip = Math.abs(Math.cos(p.age * COIN_FLIP_SPEED + p.spin));
				double w = Math.max(COIN_EDGE_PIXELS, p.size * flip);
				double h = p.size;
				g.setColor(shade(COIN_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(x - w, y - h, w * 2, h * 2));
				g.setStroke(new BasicStroke(1f));
				g.setColor(shade(COIN_RIM_COLOUR, alpha));
				g.draw(new Ellipse2D.Double(x - w, y - h, w * 2, h * 2));
				if (flip > 0.5)
				{
					g.setColor(shade(SHINE_COLOUR, alpha));
					g.fill(new Ellipse2D.Double(x - w * 0.45, y - h * 0.55, w * 0.5, h * 0.4));
				}
				break;
			}
			case HEART:
			{
				// Two round lobes and a point, swaying as it rises, in the pet colour.
				double s = p.size * (0.7 + 0.3 * Math.sin(life * Math.PI));
				AffineTransform t = g.getTransform();
				g.translate(x + Math.sin(p.age * HEART_SWAY_SPEED + p.spin) * HEART_SWAY_PIXELS, y);
				g.setColor(colour(p.rgb, alpha));
				g.fill(new Ellipse2D.Double(-s, -s * 0.5, s, s));
				g.fill(new Ellipse2D.Double(0, -s * 0.5, s, s));
				g.fill(new java.awt.Polygon(new int[]{(int) Math.round(-s * 0.97), (int) Math.round(s * 0.97), 0},
					new int[]{(int) Math.round(s * 0.15), (int) Math.round(s * 0.15), (int) Math.round(s * 1.2)}, 3));
				g.setColor(shade(SHINE_COLOUR, alpha));
				g.fill(new Ellipse2D.Double(-s * 0.7, -s * 0.3, s * 0.35, s * 0.3));
				g.setTransform(t);
				break;
			}
			default:
				g.setStroke(new BasicStroke(1.4f));
				g.setColor(shade(SHAVING_COLOUR, alpha));
				g.draw(new Arc2D.Double(x - 3.5, y - 2.5, 7, 5, p.spin * 20, 220, Arc2D.OPEN));
				break;
		}
	}

	/**
	 * WHAT: Draws one pop, rising and fading.
	 * FUNCTION: rise = Motion.smooth(age) * POP_RISE lifts it as it ages, starting POP_HEIGHT above its spot. It fades
	 * in fast and out over the second half, gives a little bounce as it appears, then draws the item's icon (if it
	 * has one) and the text with a black shadow. Text on its own is centred, so long lines don't lean to one side.
	 * WHY: Pops say what just happened at a glance, like "Great drop: Abyssal whip (1.5m)".
	 * PRE: Client thread, while rendering. age is 0..1 through the pop's life.
	 * POST: The pop is drawn.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void drawPop(Graphics2D g, Pop pop, double age)
	{
		double rise = Motion.smooth(age) * POP_RISE;
		Point at = project(pop.x, pop.y, POP_HEIGHT + rise);
		if (at == null)
		{
			return;
		}
		float alpha = (float) (age < 0.12 ? age / 0.12 : 1 - Motion.smooth((age - 0.55) / 0.45));
		// Bounces in, slightly overshooting.
		double scale = age < 0.18 ? 0.5 + 0.7 * Motion.smooth(age / 0.18) - 0.2 * Motion.smooth((age - 0.1) / 0.08) : 1;
		Composite old = g.getComposite();
		AffineTransform t = g.getTransform();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
		g.translate(at.getX(), at.getY() - pop.lane * LANE_PIXELS);
		g.scale(scale, scale);
		BufferedImage icon = pop.itemId > 0 ? itemManager.getImage(pop.itemId) : null;
		g.setFont(FontManager.getRunescapeBoldFont());
		// Text on its own is centred over its spot; with an icon, the icon sits on the left and the text follows it.
		int textX = -g.getFontMetrics().stringWidth(pop.text) / 2;
		if (icon != null)
		{
			g.drawImage(icon, -icon.getWidth() / 2 - 10, -icon.getHeight() / 2, null);
			textX = icon.getWidth() / 2 - 6;
		}
		g.setColor(Color.BLACK);
		g.drawString(pop.text, textX + 1, 5);
		g.setColor(Color.WHITE);
		g.drawString(pop.text, textX, 4);
		g.setTransform(t);
		g.setComposite(old);
	}
}
