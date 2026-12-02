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

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.events.PlayerLootReceived;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.http.api.loottracker.LootRecordType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: Immersive Drops: a celebration around your character for valuable drops, pets and new collection log slots.
 * FUNCTION: RuneLite's loot events (onNpcLootReceived, onPlayerLootReceived, onLootReceived) list what dropped.
 * loot() prices each stack with ItemManager, and Drops.tierFor() sorts the best one into good, great or huge.
 * dropMoment() then plays a beam on the loot, sparks or a full ceremony around you, the item rising out of the loot,
 * and a pop. onChatMessage() reads the game's pet lines for petMoment() (with a puff of light on the pet when it
 * appears) and the collection log line for logMoment().
 * WHY: Big drops and pets are the moments people grind for, and the game marks them with one line of chat. This only
 * reacts to what the game already told you, changes nothing, and only you can see it.
 * PRE: RuneLite starts and stops it; every game event arrives on the client thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
@PluginDescriptor(
	name = "Immersive Drops",
	description = "Visual only: a celebration around you for valuable drops, pets and new collection log slots",
	tags = {"immersive", "drops", "loot", "pet", "rare", "collection log", "visual", "cosmetic", "effects"}
)
public class ImmersiveDropsPlugin extends Plugin
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(ImmersiveDropsPlugin.class);

	/** The size of the blank sidebar icon used if the real one can't be loaded. */
	static final int FALLBACK_ICON_PIXELS = 16;
	/** This release, for bug reports. A test keeps it equal to runelite-plugin.properties. */
	static final String PLUGIN_VERSION = "1.0.0";
	/** Where the sidebar button sits among the others; higher goes lower down. */
	static final int PANEL_PRIORITY = 9;
	/** Percent to a multiplier: the Effect size slider is in percent. */
	static final double PERCENT = 100.0;
	/** Keeps only the red, green and blue of a colour, as 0xRRGGBB. */
	static final int RGB_MASK = 0xFFFFFF;

	/** A good drop: the glow and ring around you, the sparks, and how long they last. */
	static final int GLOW_HEIGHT = 120;
	static final float GOOD_GLOW_SIZE = 110f;
	static final float GOOD_RING_SIZE = 160f;
	static final double GOOD_SECONDS = 1.0;
	static final int GOOD_SPARKS = 16;
	static final int GOOD_GLINTS = 10;

	/** The beam on the loot: how many glows stack up, how far apart, how wide, and how long it lasts. */
	static final int BEAM_STEPS = 6;
	static final int PILLAR_STEPS = 12;
	static final int BEAM_STEP_HEIGHT = 40;
	static final float BEAM_WIDTH = 60f;
	static final double BEAM_SECONDS = 2.2;
	static final float BEAM_RING_SIZE = 120f;
	static final int BEAM_GLINTS = 10;
	static final int PILLAR_STARS = 18;

	/** The item rising from the loot: how high, how long it rises, how long it hovers, and how fast it spins. */
	static final int RISE_START_HEIGHT = 10;
	static final int RISE_HEIGHT = 140;
	static final double RISE_SECONDS = 0.8;
	static final double HOVER_SECONDS = 1.2;
	static final double RISE_SPIN = 300;
	static final double RISE_GROW_SECONDS = 0.2;
	static final double RISE_SHRINK_SECONDS = 0.3;

	/** Pets: how big the ceremony is, and how much smaller for one you already have. */
	static final double PET_SCALE = 1.8;
	static final double DUPLICATE_SCALE = 0.8;
	/** How many game ticks to wait for a new pet to appear beside you after its message. */
	static final int PET_WAIT_TICKS = 5;
	/** The puff as your pet appears: its glow, ring, motes and stars. */
	static final int PUFF_HEIGHT = 60;
	static final float PUFF_GLOW_SIZE = 120f;
	static final double PUFF_SECONDS = 1.2;
	static final float PUFF_RING_SIZE = 140f;
	static final int PUFF_MOTES = 18;
	static final int PUFF_STARS = 12;

	/** A new collection log slot: always gold, with its glow, ring, stars and glints. */
	static final int LOG_COLOUR = 0xFFD84A;
	static final float LOG_GLOW_SIZE = 150f;
	static final double LOG_SECONDS = 1.6;
	static final float LOG_RING_SIZE = 200f;
	static final int LOG_STARS = 20;
	static final int LOG_GLINTS = 14;
	/** How many ticks a looted item's name is remembered, so a collection log pop can show its icon. */
	static final int RECENT_LOOT_TICKS = 10;

	/** The items the Preview a drop button shows, one per tier: good, great, huge. */
	static final int[] PREVIEW_ITEMS = {ItemID.RUNE_PLATEBODY, ItemID.ABYSSAL_WHIP, ItemID.DRAGON_WARHAMMER};
	static final Drops.Tier[] PREVIEW_TIERS = {Drops.Tier.GOOD, Drops.Tier.GREAT, Drops.Tier.HUGE};
	/** The item the collection log preview shows. */
	static final int PREVIEW_LOG_ITEM = ItemID.ABYSSAL_WHIP;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ImmersiveDropsConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private DropOverlay overlay;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ItemManager itemManager;

	private NavigationButton navButton;
	private Props props;
	// Which tier and pet message the Preview buttons show next.
	private int previewDropIndex;
	private int previewPetIndex;
	// Your follower as of the last tick, and the tick until which a new pet is being watched for (-1 when not).
	private NPC lastFollower;
	private NPC followerBefore;
	private int petWatchUntil = -1;
	// Names of items looted in the last few ticks, lower case, to their item id and the tick, for collection log icons.
	private final Map<String, int[]> recentLoot = new HashMap<>();

	/**
	 * WHAT: Runs a piece of the plugin and catches anything unexpected, so one surprise can't break the game client.
	 * FUNCTION: job.run() does the work inside a try. A RuntimeException (a bug, or game data that wasn't what we
	 * expected) is caught and logged at debug level with what, the name of the step, so it can be traced without
	 * filling anyone's log. Errors like running out of memory are not caught; those should never be hidden.
	 * WHY: Every event and button goes through here. It's a visual-only plugin, so the right response to a surprise is
	 * to skip that one effect and carry on.
	 * PRE: what names the step, for the log.
	 * POST: The job has run, or was skipped after an error.
	 * RETURN: Nothing.
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private static void safely(String what, Runnable job)
	{
		try
		{
			job.run();
		}
		catch (RuntimeException e)
		{
			LOG.debug("Skipped {} after an error", what, e);
		}
	}

	/**
	 * WHAT: Runs a piece of the plugin on the client thread, inside safely().
	 * FUNCTION: clientThread.invokeLater() moves the job to the client thread, where game data may be read, and
	 * safely() catches anything unexpected there.
	 * WHY: The panel's buttons run on Swing's thread, and shutting down tidies props that only the client thread may
	 * touch.
	 * PRE: Any thread.
	 * POST: The job is queued.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void onClientThread(String what, Runnable job)
	{
		clientThread.invokeLater(() -> safely(what, job));
	}

	/**
	 * WHAT: Gives RuneLite the plugin's settings.
	 * FUNCTION: configManager.getConfig(ImmersiveDropsConfig.class) makes the settings object, and @Provides lets
	 * RuneLite hand it to anything that asks.
	 * WHY: That's how the plugin reads your choices.
	 * PRE: Called by RuneLite's injector.
	 * POST: Nothing changes.
	 * RETURN: the settings
	 * THROWS: Nothing.
	 */
	@Provides
	ImmersiveDropsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ImmersiveDropsConfig.class);
	}

	/**
	 * WHAT: The sidebar button's picture, or a blank one if it can't be loaded.
	 * FUNCTION: ImageUtil.loadImageResource(getClass(), "panel_icon.png") reads the picture from the plugin's jar. If
	 * that throws, or gives null, it logs at debug level and returns a blank FALLBACK_ICON_PIXELS square instead.
	 * WHY: A missing or broken picture should cost you the icon, not the whole plugin failing to start.
	 * PRE: Called from startUp().
	 * POST: Nothing changes.
	 * RETURN: the icon, never null
	 * THROWS: Nothing; RuntimeExceptions are caught.
	 */
	private BufferedImage panelIcon()
	{
		try
		{
			BufferedImage icon = ImageUtil.loadImageResource(getClass(), "panel_icon.png");
			if (icon != null)
			{
				return icon;
			}
		}
		catch (RuntimeException e)
		{
			LOG.debug("Could not load the sidebar icon", e);
		}
		return new BufferedImage(FALLBACK_ICON_PIXELS, FALLBACK_ICON_PIXELS, BufferedImage.TYPE_INT_ARGB);
	}

	/**
	 * WHAT: Starts the plugin.
	 * FUNCTION: It makes the prop manager, clears and adds the overlay, then builds the sidebar panel with its
	 * NavigationButton, which shows if config.showPanel() is on, and starts fresh with resetState().
	 * WHY: RuneLite calls this when the plugin is turned on.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		props = new Props(client);
		overlay.clear();
		overlayManager.add(overlay);
		navButton = NavigationButton.builder()
			.tooltip("Immersive Drops")
			.icon(panelIcon())
			.priority(PANEL_PRIORITY)
			.panel(new DropPanel(this, config, configManager))
			.build();
		if (config.showPanel())
		{
			clientToolbar.addNavigation(navButton);
		}
		resetState();
	}

	/**
	 * WHAT: Stops the plugin and removes everything it made.
	 * FUNCTION: It removes the overlay and the sidebar button, then removes every prop and clears the overlay on the
	 * client thread with onClientThread().
	 * WHY: Turning the plugin off must leave nothing behind.
	 * PRE: Called by RuneLite.
	 * POST: Nothing the plugin made is left showing.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		Props toClear = props;
		onClientThread("shutDown", () ->
		{
			if (toClear != null)
			{
				toClear.shutDown();
			}
			overlay.clear();
		});
	}

	/**
	 * WHAT: Starts fresh: previews from the start, no pet being watched for, and no remembered loot.
	 * FUNCTION: It zeroes both preview counters, forgets your follower and petWatchUntil, and empties recentLoot.
	 * WHY: A fresh start whenever the plugin starts.
	 * PRE: None.
	 * POST: The next drop preview is a good drop.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void resetState()
	{
		previewDropIndex = 0;
		previewPetIndex = 0;
		lastFollower = null;
		followerBefore = null;
		petWatchUntil = -1;
		recentLoot.clear();
	}

	/**
	 * WHAT: Clears effects when you log out, hop or load a new area.
	 * FUNCTION: Anything other than LOGGED_IN means old positions are useless, so props.clear(null) and overlay.clear()
	 * remove everything, and a pet being watched for is forgotten.
	 * WHY: Effects only make sense in the area that was loaded.
	 * PRE: Client thread.
	 * POST: Effects are cleared.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		safely("onGameStateChanged", () ->
		{
			if (event.getGameState() == GameState.LOGGED_IN)
			{
				return;
			}
			if (props != null)
			{
				props.clear(null);
			}
			overlay.clear();
			petWatchUntil = -1;
			lastFollower = null;
		});
	}

	/**
	 * WHAT: Loot from a monster you killed.
	 * FUNCTION: loot() checks the items, with the monster's tile as the place the loot landed if an item has none.
	 * WHY: Most drops come from monsters; RuneLite tells us exactly what dropped.
	 * PRE: Client thread.
	 * POST: An effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onNpcLootReceived(NpcLootReceived event)
	{
		safely("onNpcLootReceived", () ->
		{
			NPC npc = event.getNpc();
			loot(event.getItems(), npc == null ? null : npc.getLocalLocation());
		});
	}

	/**
	 * WHAT: Loot from a player you killed.
	 * FUNCTION: loot() checks the items, with the player's tile as the place the loot landed if an item has none.
	 * WHY: PvP loot can be the biggest drop of all.
	 * PRE: Client thread.
	 * POST: An effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onPlayerLootReceived(PlayerLootReceived event)
	{
		safely("onPlayerLootReceived", () ->
		{
			Player victim = event.getPlayer();
			loot(event.getItems(), victim == null ? null : victim.getLocalLocation());
		});
	}

	/**
	 * WHAT: Loot from raids, clues, chests, pickpocketing and other rewards.
	 * FUNCTION: Monster and player loot are skipped (they arrive through the two events above), and everything else
	 * goes to loot() with no tile, so it plays around you.
	 * WHY: A raid purple or a clue's mega-rare are drops too, but they don't land on the ground. This event comes from
	 * RuneLite's Loot Tracker, so it needs that plugin on (it is by default).
	 * PRE: Client thread.
	 * POST: An effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onLootReceived(LootReceived event)
	{
		safely("onLootReceived", () ->
		{
			if (event.getType() == LootRecordType.NPC || event.getType() == LootRecordType.PLAYER)
			{
				return;
			}
			loot(event.getItems(), null);
		});
	}

	/**
	 * WHAT: Reads the game's pet and collection log chat lines.
	 * FUNCTION: Only game messages are checked. Drops.petMessage() spots a pet; a new one starts watching for it to
	 * appear (followerBefore, petWatchUntil) and petMoment() plays. Drops.collectionLogItem() spots a new collection
	 * log slot for logMoment().
	 * WHY: The game announces pets and new slots in chat, so nothing has to be guessed.
	 * PRE: Client thread.
	 * POST: An effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		safely("onChatMessage", () ->
		{
			if (event.getType() != ChatMessageType.GAMEMESSAGE)
			{
				return;
			}
			Drops.Pet pet = Drops.petMessage(event.getMessage());
			if (pet != null)
			{
				if (!config.petEffects() || (pet == Drops.Pet.DUPLICATE && !config.duplicatePets()))
				{
					return;
				}
				if (pet == Drops.Pet.FOLLOWER)
				{
					// The pet can appear on this tick or the next few; lastFollower is who was there before.
					followerBefore = lastFollower;
					petWatchUntil = client.getTickCount() + PET_WAIT_TICKS;
				}
				petMoment(pet);
				return;
			}
			String item = Drops.collectionLogItem(event.getMessage());
			if (item != null && config.collectionLog())
			{
				logMoment(item, recentItem(item));
			}
		});
	}

	/**
	 * WHAT: Watches for your new pet to appear, and remembers your follower each tick.
	 * FUNCTION: While petWatchUntil hasn't passed, a follower that isn't followerBefore is the new pet, so petArrives()
	 * plays a puff on it and the watch ends. Then lastFollower is updated, and old recentLoot entries are dropped.
	 * WHY: The pet appears a moment after its message; a puff of light right on it is the best part.
	 * PRE: Client thread.
	 * POST: The puff may play; lastFollower is current.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		safely("onGameTick", () ->
		{
			int tick = client.getTickCount();
			NPC follower = client.getFollower();
			if (petWatchUntil >= 0)
			{
				if (follower != null && follower != followerBefore && follower.getLocalLocation() != null)
				{
					petWatchUntil = -1;
					LocalPoint at = follower.getLocalLocation();
					petArrives(at.getX(), at.getY(), follower.getName());
				}
				else if (tick > petWatchUntil)
				{
					petWatchUntil = -1;
				}
			}
			lastFollower = follower;
			recentLoot.values().removeIf(v -> tick - v[1] > RECENT_LOOT_TICKS);
		});
	}

	/**
	 * WHAT: Moves the rising items, once a frame.
	 * FUNCTION: props.update(seconds()) moves each along its path, spins and shrinks it, and removes it when done.
	 * WHY: Running every frame keeps it gliding smoothly.
	 * PRE: Client thread.
	 * POST: Props are in their new places.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		safely("onBeforeRender", () ->
		{
			if (props != null)
			{
				props.update(seconds());
			}
		});
	}

	/**
	 * WHAT: Shows or hides the sidebar button when "Sidebar panel" changes.
	 * FUNCTION: It ignores other plugins' settings (CONFIG_GROUP). For showPanel, clientToolbar.addNavigation() or
	 * removeNavigation() puts the button in or takes it out.
	 * WHY: The setting should work straight away.
	 * PRE: Any thread.
	 * POST: The sidebar matches the setting.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		safely("onConfigChanged", () ->
		{
			if (!ImmersiveDropsConfig.CONFIG_GROUP.equals(event.getGroup()) || !"showPanel".equals(event.getKey())
				|| navButton == null)
			{
				return;
			}
			if (config.showPanel())
			{
				clientToolbar.addNavigation(navButton);
			}
			else
			{
				clientToolbar.removeNavigation(navButton);
			}
		});
	}

	/**
	 * WHAT: Plays a drop where you stand, for the panel's Preview a drop button.
	 * FUNCTION: onClientThread() hops to the client thread. If you're logged in, it plays dropMoment() for the next
	 * tier in PREVIEW_TIERS with its PREVIEW_ITEMS item, landing one tile east of you, so each click shows good, great
	 * then huge. It plays even if Drop effects is off.
	 * WHY: So you can see every tier without waiting for the drop.
	 * PRE: Any thread.
	 * POST: An effect plays when you're logged in; the next click shows the next tier.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewDrop()
	{
		onClientThread("previewDrop", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || player.getLocalLocation() == null)
			{
				return;
			}
			int step = previewDropIndex++ % PREVIEW_TIERS.length;
			int itemId = PREVIEW_ITEMS[step];
			LocalPoint at = player.getLocalLocation();
			LocalPoint beside = new LocalPoint(at.getX() + Units.TILE_SIZE, at.getY(), at.getWorldView());
			long value = Drops.stackValue(itemManager.getItemPrice(itemId), 1);
			dropMoment(PREVIEW_TIERS[step], itemId, 1, value, beside);
		});
	}

	/**
	 * WHAT: Plays a pet celebration, for the panel's Preview a pet button.
	 * FUNCTION: onClientThread() hops to the client thread. Each click plays the next Drops.Pet: a new follower (with
	 * the puff on your current follower, or one tile east of you if you have none), one in your backpack, then one
	 * you already have.
	 * WHY: So you can see the pet moment without the drop.
	 * PRE: Any thread.
	 * POST: An effect plays when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewPet()
	{
		onClientThread("previewPet", () ->
		{
			Player player = client.getLocalPlayer();
			if (client.getGameState() != GameState.LOGGED_IN || player == null || player.getLocalLocation() == null)
			{
				return;
			}
			Drops.Pet[] pets = Drops.Pet.values();
			Drops.Pet pet = pets[previewPetIndex++ % pets.length];
			petMoment(pet);
			if (pet == Drops.Pet.FOLLOWER)
			{
				NPC follower = client.getFollower();
				LocalPoint at = follower != null && follower.getLocalLocation() != null ? follower.getLocalLocation()
					: new LocalPoint(player.getLocalLocation().getX() + Units.TILE_SIZE, player.getLocalLocation().getY(),
					player.getLocalLocation().getWorldView());
				petArrives(at.getX(), at.getY(), follower != null ? follower.getName() : null);
			}
		});
	}

	/**
	 * WHAT: Plays a new collection log slot, for the panel's Preview collection log button.
	 * FUNCTION: onClientThread() hops to the client thread and plays logMoment() with PREVIEW_LOG_ITEM.
	 * WHY: So you can see the collection log burst without a new slot.
	 * PRE: Any thread.
	 * POST: An effect plays when you're logged in.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void previewLog()
	{
		onClientThread("previewLog", () ->
		{
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				return;
			}
			logMoment(client.getItemDefinition(PREVIEW_LOG_ITEM).getName(), PREVIEW_LOG_ITEM);
		});
	}

	/**
	 * WHAT: Checks a loot drop and plays its moment if it's worth one.
	 * FUNCTION: Each stack is priced with itemManager.getItemPrice() and Drops.stackValue(); every name goes into
	 * recentLoot for collection log icons. The most valuable stack is sorted with Drops.tierFor() and your three
	 * values. If it reaches a tier and Drop effects is on, dropMoment() plays at that stack's tile, or fallback, or
	 * where you stand.
	 * WHY: One drop can hold many items; the best one decides how big the moment is.
	 * PRE: Client thread. items may be null; fallback may be null.
	 * POST: recentLoot is updated; an effect may play.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void loot(Collection<ItemStack> items, LocalPoint fallback)
	{
		if (items == null || items.isEmpty())
		{
			return;
		}
		ItemStack best = null;
		long bestValue = 0;
		int tick = client.getTickCount();
		for (ItemStack stack : items)
		{
			if (stack == null || stack.getId() <= 0)
			{
				continue;
			}
			int id = itemManager.canonicalize(stack.getId());
			String name = client.getItemDefinition(id).getName();
			if (name != null)
			{
				recentLoot.put(name.toLowerCase(Locale.ROOT), new int[]{id, tick});
			}
			long value = Drops.stackValue(itemManager.getItemPrice(stack.getId()), stack.getQuantity());
			if (value > bestValue)
			{
				best = stack;
				bestValue = value;
			}
		}
		if (best == null || !config.dropEffects())
		{
			return;
		}
		Drops.Tier tier = Drops.tierFor(bestValue, config.goodValue(), config.greatValue(), config.hugeValue());
		if (tier == Drops.Tier.NONE)
		{
			return;
		}
		LocalPoint tile = best.getLocation() != null ? best.getLocation() : fallback;
		dropMoment(tier, itemManager.canonicalize(best.getId()), best.getQuantity(), bestValue, tile);
	}

	/**
	 * WHAT: A drop's moment: a beam on the loot, an effect around you, the item rising, and a pop.
	 * FUNCTION: colour is the tier's, and size is the Effect size times the tier's scale (if Scale with the tier is
	 * on). With Beam on the loot on, beam() rises from tile (a taller pillar for huge). A good drop gets a glow, ring and
	 * sparks around you; great and huge get Ceremonies.play() in your style. With Item rises on, great and huge drops
	 * lift the item out of the loot with riseItem(). The pop reads like "Great drop: Abyssal whip (1.5m)".
	 * WHY: Each tier should feel bigger than the last, and the loot itself should be part of it.
	 * PRE: Client thread. tier isn't NONE. tile may be null (then the loot effects play where you stand).
	 * POST: Particles, maybe a prop, and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void dropMoment(Drops.Tier tier, int itemId, int quantity, long value, LocalPoint tile)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint me = player.getLocalLocation();
		LocalPoint loot = tile != null ? tile : me;
		int colour = tierColour(tier);
		double size = effectSize() * (config.scaleWithTier() ? tier.scale : 1.0);
		Particles p = overlay.getParticles();
		p.rings = config.groundRings();
		if (config.lootBeam())
		{
			beam(p, loot.getX(), loot.getY(), colour, size, tier == Drops.Tier.HUGE);
		}
		if (tier == Drops.Tier.GOOD)
		{
			p.single(Particles.Kind.GLOW, me.getX(), me.getY(), GLOW_HEIGHT, colour, (float) (GOOD_GLOW_SIZE * size), GOOD_SECONDS);
			p.single(Particles.Kind.RIPPLE, me.getX(), me.getY(), 0, colour, (float) (GOOD_RING_SIZE * size), GOOD_SECONDS);
			p.burst(Particles.Kind.SPARK, me.getX(), me.getY(), GLOW_HEIGHT, GOOD_SPARKS, size);
			p.burst(Particles.Kind.GLINT, me.getX(), me.getY(), GLOW_HEIGHT, GOOD_GLINTS, size);
		}
		else
		{
			Ceremonies.play(config.effectStyle(), p, me.getX(), me.getY(), colour, size, Particles.Kind.GLINT, Particles.Kind.SPARK);
			if (config.itemRises())
			{
				riseItem(itemId, loot, wv);
			}
		}
		String name = client.getItemDefinition(itemId).getName();
		overlay.addPop(new DropOverlay.Pop(itemId, Drops.popText(tier, name, quantity, value), me.getX(), me.getY(),
			wv.getPlane(), seconds()));
	}

	/**
	 * WHAT: A beam of light rising from the loot.
	 * FUNCTION: BEAM_STEPS glows (PILLAR_STEPS for a pillar) are stacked BEAM_STEP_HEIGHT apart above (x, y), with a
	 * ring at the bottom and glints at the top. A pillar also showers PILLAR_STARS stars from its top.
	 * WHY: It marks where the drop is, like a light coming off the loot.
	 * PRE: Client thread.
	 * POST: Particles are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private static void beam(Particles p, double x, double y, int colour, double size, boolean pillar)
	{
		int steps = pillar ? PILLAR_STEPS : BEAM_STEPS;
		for (int i = 0; i < steps; i++)
		{
			p.single(Particles.Kind.GLOW, x, y, i * BEAM_STEP_HEIGHT, colour, (float) (BEAM_WIDTH * size), BEAM_SECONDS);
		}
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (BEAM_RING_SIZE * size), BEAM_SECONDS);
		int top = steps * BEAM_STEP_HEIGHT;
		p.burst(Particles.Kind.GLINT, x, y, top, BEAM_GLINTS, size);
		if (pillar)
		{
			p.burst(Particles.Kind.STAR, x, y, top, PILLAR_STARS, size);
		}
	}

	/**
	 * WHAT: The item rises out of the loot, spins and hovers, then shrinks away.
	 * FUNCTION: props.launch() lifts the item's model from RISE_START_HEIGHT to RISE_HEIGHT above the loot over
	 * RISE_SECONDS, spinning at RISE_SPIN. It hovers until HOVER_SECONDS later, and Props.resize() grows it in and
	 * shrinks it out.
	 * WHY: Seeing the actual item come out of the pile makes the drop feel real.
	 * PRE: Client thread. loot is where the drop landed.
	 * POST: A prop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void riseItem(int itemId, LocalPoint loot, WorldView wv)
	{
		if (props == null)
		{
			return;
		}
		props.setView(wv.getId());
		double now = seconds();
		Props.Prop prop = props.launch(props.itemModel(itemId, Units.NORMAL_SCALE, 0), Props.Group.FLOATING, wv.getPlane(),
			loot.getX(), loot.getY(), RISE_START_HEIGHT, loot.getX(), loot.getY(), RISE_HEIGHT, 0, RISE_SECONDS, false, 0, now);
		if (prop != null)
		{
			prop.spinPerSecond = RISE_SPIN;
			prop.expires = now + RISE_SECONDS + HOVER_SECONDS;
			Props.resize(prop, itemId, Units.NORMAL_SCALE, RISE_GROW_SECONDS, RISE_SHRINK_SECONDS);
		}
	}

	/**
	 * WHAT: A pet's celebration around you.
	 * FUNCTION: Ceremonies.play() in your style and the pet colour, sized PET_SCALE times the Effect size (or
	 * DUPLICATE_SCALE for a pet you already have), with stars and motes. The pop says "New pet!", "New pet! It's in
	 * your backpack" or "You would have got a pet!".
	 * WHY: A pet is the rarest thing there is; it should be the biggest moment.
	 * PRE: Client thread.
	 * POST: Particles and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void petMoment(Drops.Pet pet)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint me = player.getLocalLocation();
		double size = effectSize() * (pet == Drops.Pet.DUPLICATE ? DUPLICATE_SCALE : PET_SCALE);
		Particles p = overlay.getParticles();
		p.rings = config.groundRings();
		Ceremonies.play(config.effectStyle(), p, me.getX(), me.getY(), rgb(config.petColour()), size,
			Particles.Kind.STAR, Particles.Kind.MOTE);
		String text = pet == Drops.Pet.FOLLOWER ? "New pet!" : pet == Drops.Pet.BACKPACK ? "New pet! It's in your backpack"
			: "You would have got a pet!";
		overlay.addPop(new DropOverlay.Pop(-1, text, me.getX(), me.getY(), wv.getPlane(), seconds()));
	}

	/**
	 * WHAT: A puff of light where your new pet appears.
	 * FUNCTION: A glow and ring in the pet colour at (x, y), with motes and stars bursting out, and a pop saying
	 * "Welcome, Baby mole!" (or just "Welcome!" if the name isn't known).
	 * WHY: The moment the pet shows up beside you is the best part.
	 * PRE: Client thread. (x, y) is the pet's spot.
	 * POST: Particles and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void petArrives(double x, double y, String name)
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		double size = effectSize();
		int colour = rgb(config.petColour());
		Particles p = overlay.getParticles();
		p.single(Particles.Kind.GLOW, x, y, PUFF_HEIGHT, colour, (float) (PUFF_GLOW_SIZE * size), PUFF_SECONDS);
		p.single(Particles.Kind.RIPPLE, x, y, 0, colour, (float) (PUFF_RING_SIZE * size), PUFF_SECONDS);
		p.burst(Particles.Kind.MOTE, x, y, PUFF_HEIGHT, PUFF_MOTES, size);
		p.burst(Particles.Kind.STAR, x, y, PUFF_HEIGHT, PUFF_STARS, size);
		String text = name == null || name.isEmpty() ? "Welcome!" : "Welcome, " + Drops.stripTags(name) + "!";
		overlay.addPop(new DropOverlay.Pop(-1, text, x, y, wv.getPlane(), seconds()));
	}

	/**
	 * WHAT: A gold burst for a new collection log slot.
	 * FUNCTION: A gold glow and ring around you, with stars and glints, and a pop "New collection log: Abyssal whip"
	 * with the item's icon if it was just looted (itemId above 0).
	 * WHY: A new slot matters even for an item with no price.
	 * PRE: Client thread. itemId is -1 when the icon isn't known.
	 * POST: Particles and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void logMoment(String item, int itemId)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		overlay.setView(wv.getId(), wv.getPlane());
		LocalPoint me = player.getLocalLocation();
		double size = effectSize();
		Particles p = overlay.getParticles();
		p.rings = config.groundRings();
		p.single(Particles.Kind.GLOW, me.getX(), me.getY(), GLOW_HEIGHT, LOG_COLOUR, (float) (LOG_GLOW_SIZE * size), LOG_SECONDS);
		p.single(Particles.Kind.RIPPLE, me.getX(), me.getY(), 0, LOG_COLOUR, (float) (LOG_RING_SIZE * size), LOG_SECONDS);
		p.burst(Particles.Kind.STAR, me.getX(), me.getY(), GLOW_HEIGHT, LOG_STARS, size);
		p.burst(Particles.Kind.GLINT, me.getX(), me.getY(), GLOW_HEIGHT, LOG_GLINTS, size);
		overlay.addPop(new DropOverlay.Pop(itemId, "New collection log: " + item, me.getX(), me.getY(), wv.getPlane(),
			seconds()));
	}

	/**
	 * WHAT: The item id of something you just looted, by name.
	 * FUNCTION: recentLoot.get() with the lower case name; -1 if it wasn't looted in the last RECENT_LOOT_TICKS.
	 * WHY: The collection log line only gives a name, but the icon makes the pop much clearer.
	 * PRE: name is not null.
	 * POST: Nothing changes.
	 * RETURN: the item id, or -1
	 * THROWS: Nothing.
	 */
	private int recentItem(String name)
	{
		int[] seen = recentLoot.get(name.toLowerCase(Locale.ROOT));
		return seen == null ? -1 : seen[0];
	}

	/**
	 * WHAT: The colour for a tier, from your settings.
	 * FUNCTION: GOOD, GREAT or HUGE picks goodColour(), greatColour() or hugeColour(), turned into 0xRRGGBB by rgb().
	 * WHY: Each tier has its own colour so they can be told apart.
	 * PRE: tier isn't NONE.
	 * POST: Nothing changes.
	 * RETURN: the colour, as 0xRRGGBB
	 * THROWS: Nothing.
	 */
	private int tierColour(Drops.Tier tier)
	{
		Color c = tier == Drops.Tier.HUGE ? config.hugeColour() : tier == Drops.Tier.GREAT ? config.greatColour()
			: config.goodColour();
		return rgb(c);
	}

	/**
	 * WHAT: A colour as 0xRRGGBB, with gold if it's missing.
	 * FUNCTION: c.getRGB() & RGB_MASK keeps just the colour; null gives LOG_COLOUR.
	 * WHY: A hand-edited settings file could hold nothing.
	 * PRE: c may be null.
	 * POST: Nothing changes.
	 * RETURN: the colour
	 * THROWS: Nothing.
	 */
	private static int rgb(Color c)
	{
		return c == null ? LOG_COLOUR : c.getRGB() & RGB_MASK;
	}

	/**
	 * WHAT: The Effect size slider as a multiplier.
	 * FUNCTION: config.effectSize() is kept between MIN_EFFECT_SIZE and MAX_EFFECT_SIZE (a hand-edited settings file
	 * could hold anything), then / PERCENT turns 150% into 1.5.
	 * WHY: Every glow and burst is multiplied by it.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the multiplier
	 * THROWS: Nothing.
	 */
	private double effectSize()
	{
		int clamped = Math.max(ImmersiveDropsConfig.MIN_EFFECT_SIZE, Math.min(ImmersiveDropsConfig.MAX_EFFECT_SIZE,
			config.effectSize()));
		return clamped / PERCENT;
	}

	/**
	 * WHAT: The worldview you're in: the main world, or your Sailing boat.
	 * FUNCTION: player.getWorldView(), or client.getTopLevelWorldView() if that's missing.
	 * WHY: On a boat, positions belong to the boat.
	 * PRE: Client thread.
	 * POST: Nothing changes.
	 * RETURN: the worldview
	 * THROWS: Nothing.
	 */
	private WorldView viewOf(Player player)
	{
		WorldView wv = player == null ? null : player.getWorldView();
		return wv != null ? wv : client.getTopLevelWorldView();
	}

	/**
	 * WHAT: The current time in seconds.
	 * FUNCTION: System.nanoTime() / 1e9 turns nanoseconds into seconds.
	 * WHY: Every animation is timed on this one clock.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: seconds, with fractions
	 * THROWS: Nothing.
	 */
	private static double seconds()
	{
		return System.nanoTime() / 1e9;
	}
}
