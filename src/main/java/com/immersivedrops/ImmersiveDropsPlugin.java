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
import com.immersivedrops.kit.core.GameUnits;
import com.immersivedrops.kit.props.Prop;
import com.immersivedrops.kit.props.PropGroup;
import com.immersivedrops.kit.props.Props;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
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
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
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
 * FUNCTION: RuneLite's loot events (onNpcLootReceived, onPlayerLootReceived, onLootReceived) list what dropped. loot()
 * prices each stack with ItemManager, and Drops.tierFor() sorts the best one into good, great or huge. dropMoment()
 * then plays a beam on the loot, the celebration in your style (Treasure, Beacon or Comet), the item rising out of the
 * loot, a message, and for a huge drop a chat line. onChatMessage() reads the game's pet lines for petMoment() (hearts,
 * a chat line, and more hearts on the pet when it appears) and the collection log line for logMoment(). Each moment
 * plays in the HD look (HdShow) or the original one (Celebrations and DropOverlay), whichever you picked.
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
	static final String PLUGIN_VERSION = "1.1.1";
	/** Where the sidebar button sits among the others; higher goes lower down. */
	static final int PANEL_PRIORITY = 9;
	/** Percent to a multiplier: the Effect size slider is in percent. */
	static final double PERCENT = 100.0;
	/** Keeps only the red, green and blue of a colour, as 0xRRGGBB. */
	static final int RGB_MASK = 0xFFFFFF;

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

	/** Pets get this much bigger than the Effect size, since they're the rarest drop of all. */
	static final double PET_SCALE = 1.4;
	/** The same for the HD look. Its hearts already open wider, so it needs less. */
	static final double HD_PET_SCALE = 1.05;
	/** How many game ticks to wait for a new pet to appear beside you after its message. */
	static final int PET_WAIT_TICKS = 5;

	/** A new collection log slot is always gold. */
	static final int LOG_COLOUR = 0xFFD84A;
	/** What the message for a new collection log slot starts with. */
	static final String LOG_LEAD = "New collection log: ";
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

	@Inject
	private ChatMessageManager chatMessageManager;

	private NavigationButton navButton;
	private DropPanel panel;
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
	 * FUNCTION: It adds the overlay, and clears it on the client thread with onClientThread(). Then it
	 * builds the sidebar panel with its NavigationButton, which shows if config.showPanel() is on, and
	 * starts fresh with resetState().
	 * WHY: RuneLite calls this when the plugin is turned on.
	 * PRE: Called by RuneLite.
	 * POST: The plugin is listening to game events.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Override
	protected void startUp()
	{
		onClientThread("startUp", () ->
		{
			overlay.clear();
			overlay.setRings(config.groundRings());
		});
		overlayManager.add(overlay);
		panel = new DropPanel(this, config, configManager);
		navButton = NavigationButton.builder()
			.tooltip("Immersive Drops")
			.icon(panelIcon())
			.priority(PANEL_PRIORITY)
			.panel(panel)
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
		onClientThread("shutDown", () ->
		{
			overlay.clear();
			overlay.getProps().shutDown();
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
	 * FUNCTION: Anything other than LOGGED_IN means old positions are useless, so overlay.clear() removes everything,
	 * and a pet being watched for is forgotten.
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
				petMoment(pet, false);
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
	 * WHAT: Moves the items in the world, once a frame.
	 * FUNCTION: Props.update() moves each along its path, turns and resizes it, and removes it when done.
	 * WHY: Running every frame keeps it gliding smoothly.
	 * PRE: Client thread.
	 * POST: Props are in their new places.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		safely("onBeforeRender", () -> overlay.getProps().update(DropOverlay.seconds()));
	}

	/**
	 * WHAT: Applies HD look and Ground rings at once, and shows or hides the sidebar button when
	 * "Sidebar panel" changes.
	 * FUNCTION: It ignores other plugins' settings (CONFIG_GROUP). For hdLook, what's playing stops and the panel's
	 * button changes its words. For groundRings, the overlay follows it and so does the panel's switch. For showPanel,
	 * clientToolbar.addNavigation() or removeNavigation() puts the button in or takes it out.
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
			if (!ImmersiveDropsConfig.CONFIG_GROUP.equals(event.getGroup()))
			{
				return;
			}
			DropPanel shown = panel;
			if ("hdLook".equals(event.getKey()))
			{
				// The two looks never play at once: whatever is showing stops, and the panel's button agrees.
				boolean on = config.hdLook();
				onClientThread("look", overlay::clear);
				if (shown != null)
				{
					SwingUtilities.invokeLater(() -> safely("look button", () -> shown.showLook(on)));
				}
				return;
			}
			if ("groundRings".equals(event.getKey()))
			{
				// Applies at once: new rings stop, rings already showing vanish, and the panel's switch agrees.
				boolean on = config.groundRings();
				onClientThread("rings", () -> overlay.setRings(on));
				if (shown != null)
				{
					SwingUtilities.invokeLater(() -> safely("ring switch", () -> shown.showRings(on)));
				}
				return;
			}
			if (!"showPanel".equals(event.getKey()) || navButton == null)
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
	 * then huge. It plays even if Drop effects is off, and never posts a chat message.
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
			LocalPoint beside = new LocalPoint(at.getX() + GameUnits.TILE_SIZE, at.getY(), at.getWorldView());
			long value = Drops.stackValue(itemManager.getItemPrice(itemId), 1);
			dropMoment(PREVIEW_TIERS[step], itemId, 1, value, beside, true);
		});
	}

	/**
	 * WHAT: Plays a pet celebration, for the panel's Preview a pet button.
	 * FUNCTION: onClientThread() hops to the client thread. Each click plays the next Drops.Pet: a new follower (with
	 * the puff on your current follower, or one tile east of you if you have none), one in your backpack, then one
	 * you already have. Previews never post a chat message.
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
			petMoment(pet, true);
			if (pet == Drops.Pet.FOLLOWER)
			{
				NPC follower = client.getFollower();
				LocalPoint you = player.getLocalLocation();
				LocalPoint at = follower != null && follower.getLocalLocation() != null ? follower.getLocalLocation()
					: new LocalPoint(you.getX() + GameUnits.TILE_SIZE, you.getY(), you.getWorldView());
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
		dropMoment(tier, itemManager.canonicalize(best.getId()), best.getQuantity(), bestValue, tile, false);
	}

	/**
	 * WHAT: A drop's moment, in the look you picked, and maybe a chat line.
	 * FUNCTION: It gathers what both looks need: where the loot is, the tier's colour, and the size, which is the
	 * Effect size times the tier's own size if Scale with the tier is on. Then hdDrop() or originalDrop() plays it. A
	 * huge drop that isn't a preview posts "Huge drop! Abyssal whip worth 1.5m." if Huge drop message is on.
	 * WHY: Each tier should feel bigger than the last, and the loot itself should be part of it.
	 * PRE: Client thread. tier isn't NONE. tile may be null. If it is, or if it's in another world view than you
	 * (you're on a boat and the loot isn't), the loot effects play where you stand.
	 * POST: The moment plays, and maybe a chat line is added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void dropMoment(Drops.Tier tier, int itemId, int quantity, long value, LocalPoint tile, boolean preview)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		LocalPoint me = player.getLocalLocation();
		prepare(wv, me);
		LocalPoint loot = tile != null && tile.getWorldView() == me.getWorldView() ? tile : me;
		double size = effectSize() * (config.scaleWithTier() ? tier.scale : 1.0);
		DropScene scene = new DropScene(loot.getX(), loot.getY(), tierColour(tier), size, effectSize(), tier.step());
		String name = client.getItemDefinition(itemId).getName();
		if (config.hdLook())
		{
			hdDrop(tier, scene, wv, itemId, Drops.itemText(name, quantity), value);
		}
		else
		{
			originalDrop(tier, scene, wv, me, itemId, Drops.popText(tier, name, quantity, value));
		}
		if (tier == Drops.Tier.HUGE && !preview && config.hugeMessage())
		{
			say("Huge drop! ", Drops.hugeChat(name, quantity, value));
		}
	}

	/**
	 * WHAT: Gets the overlay ready for a new moment.
	 * FUNCTION: Tells it which world view and floor you're on, where you are, and whether rings are shown.
	 * WHY: Every moment around you starts with this.
	 * PRE: Client thread. wv and me aren't null.
	 * POST: The overlay draws in the right place.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void prepare(WorldView wv, LocalPoint me)
	{
		overlay.setView(wv.getId(), wv.getPlane());
		overlay.setRings(config.groundRings());
		overlay.getShow().moveYou(me.getX(), me.getY());
	}

	/**
	 * WHAT: A drop in the HD look.
	 * FUNCTION: HdShow plays your style with the beam and the floating item if those are on, and its message. The same
	 * settings decide what plays as in the original look.
	 * WHY: The HD look changes how a drop looks, never when it plays.
	 * PRE: Client thread, after prepare(). itemText is the item's name, with how many for a stack.
	 * POST: The build-up starts.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void hdDrop(Drops.Tier tier, DropScene scene, WorldView wv, int itemId, String itemText, long value)
	{
		HdShow show = overlay.getShow();
		int floating = config.itemRises() ? itemId : HdShow.NO_ITEM;
		show.drop(scene, config.effectStyle(), config.lootBeam(), floating, wv.getId(), wv.getPlane());
		show.dropWords(scene, config.effectStyle(), tier.label, itemText, value, itemId);
	}

	/**
	 * WHAT: A drop in the original look.
	 * FUNCTION: With Beam on the loot on, beam() rises from the loot (a taller pillar for huge). Celebrations.play()
	 * plays your style between you and the loot. With Item rises on, great and huge drops lift the item out of the loot
	 * with riseItem(). The pop reads like "Great drop: Abyssal whip (1.5m)".
	 * WHY: Exactly as it was before the HD look, for anyone who prefers it.
	 * PRE: Client thread, after prepare(). me is where you are.
	 * POST: Particles, maybe a prop and a pop are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void originalDrop(Drops.Tier tier, DropScene scene, WorldView wv, LocalPoint me, int itemId, String popText)
	{
		Particles p = overlay.getParticles();
		if (config.lootBeam())
		{
			beam(p, scene.lootX, scene.lootY, scene.rgb, scene.size, tier == Drops.Tier.HUGE);
		}
		Celebrations.play(config.effectStyle(), p, me.getX(), me.getY(), scene.lootX, scene.lootY, scene.rgb,
			scene.size,
			tier);
		if (tier != Drops.Tier.GOOD && config.itemRises())
		{
			riseItem(itemId, scene.lootX, scene.lootY, wv);
		}
		overlay.addPop(new DropOverlay.Pop(itemId, popText, me.getX(), me.getY(), wv.getPlane(),
			DropOverlay.seconds()));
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
	 * RISE_SECONDS, spinning at RISE_SPIN. It hovers until HOVER_SECONDS later, and Prop.resize() grows it in and
	 * shrinks it out.
	 * WHY: Seeing the actual item come out of the pile makes the drop feel real.
	 * PRE: Client thread. (x, y) is where the drop landed.
	 * POST: A prop may be added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void riseItem(int itemId, double x, double y, WorldView wv)
	{
		Props props = overlay.getProps();
		props.setView(wv.getId());
		double now = DropOverlay.seconds();
		Prop prop = props.launch(props.getModels().item(itemId, GameUnits.NORMAL_SCALE, 0), PropGroup.FLOATING,
			wv.getPlane(), x, y, RISE_START_HEIGHT, x, y, RISE_HEIGHT, 0, RISE_SECONDS, false, 0, now);
		if (prop != null)
		{
			prop.spinPerSecond = RISE_SPIN;
			prop.expires = now + RISE_SECONDS + HOVER_SECONDS;
			prop.resize(itemId, GameUnits.NORMAL_SCALE, RISE_GROW_SECONDS, RISE_SHRINK_SECONDS);
		}
	}

	/**
	 * WHAT: A pet's celebration around you, and its chat line.
	 * FUNCTION: HdShow.pet() or Celebrations.pet() plays hearts in the pet colour, a bit bigger than the Effect size
	 * (fewer hearts for a pet you already have). The message says "New pet!", "New pet! It's in your backpack" or "You
	 * would have got a pet!", and unless it's a preview, Pet message posts Drops.petChat() in your chat.
	 * WHY: A pet is the rarest thing there is, and it's loved, so it gets hearts rather than sparks.
	 * PRE: Client thread.
	 * POST: Particles, a pop and maybe a chat line are added.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void petMoment(Drops.Pet pet, boolean preview)
	{
		Player player = client.getLocalPlayer();
		if (player == null || player.getLocalLocation() == null)
		{
			return;
		}
		WorldView wv = viewOf(player);
		LocalPoint me = player.getLocalLocation();
		prepare(wv, me);
		int colour = rgb(config.petColour());
		boolean again = pet == Drops.Pet.DUPLICATE;
		String text = pet == Drops.Pet.FOLLOWER ? "New pet!" : pet == Drops.Pet.BACKPACK ? "New pet! It's in your backpack"
			: "You would have got a pet!";
		if (config.hdLook())
		{
			overlay.getShow().pet(colour, effectSize() * HD_PET_SCALE, again, text);
		}
		else
		{
			Celebrations.pet(overlay.getParticles(), me.getX(), me.getY(), colour, effectSize() * PET_SCALE, again);
			overlay.addPop(new DropOverlay.Pop(-1, text, me.getX(), me.getY(), wv.getPlane(), DropOverlay.seconds()));
		}
		if (!preview && config.petMessage())
		{
			say("", Drops.petChat(pet));
		}
	}

	/**
	 * WHAT: A puff of hearts where your new pet appears.
	 * FUNCTION: HdShow.petArrives() or Celebrations.petArrives() at (x, y) in the pet colour, and a message saying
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
		int colour = rgb(config.petColour());
		String text = name == null || name.isEmpty() ? "Welcome!" : "Welcome, " + Drops.stripTags(name) + "!";
		if (config.hdLook())
		{
			overlay.getShow().petArrives(x, y, colour, effectSize(), text);
		}
		else
		{
			Celebrations.petArrives(overlay.getParticles(), x, y, colour, effectSize());
			overlay.addPop(new DropOverlay.Pop(-1, text, x, y, wv.getPlane(), DropOverlay.seconds()));
		}
	}

	/**
	 * WHAT: A gold celebration for a new collection log slot.
	 * FUNCTION: HdShow.log() opens the log book above you and drops the item in, or Celebrations.collectionLog() throws
	 * a gold crown. The message says "New collection log: Abyssal whip", with the item's icon if it was just looted
	 * (itemId above 0).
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
		LocalPoint me = player.getLocalLocation();
		prepare(wv, me);
		if (config.hdLook())
		{
			overlay.getShow().log(LOG_COLOUR, effectSize(), LOG_LEAD, item, itemId, wv.getId(), wv.getPlane());
		}
		else
		{
			Celebrations.collectionLog(overlay.getParticles(), me.getX(), me.getY(), LOG_COLOUR, effectSize());
			overlay.addPop(new DropOverlay.Pop(itemId, LOG_LEAD + item, me.getX(), me.getY(), wv.getPlane(),
				DropOverlay.seconds()));
		}
	}

	/**
	 * WHAT: Posts a line in your chat box, with its start highlighted.
	 * FUNCTION: ChatMessageBuilder writes lead in ChatColorType.HIGHLIGHT and rest in the normal colour, and
	 * chatMessageManager.queue() adds it as a game message. It's only shown to you.
	 * WHY: Huge drops and pets are worth a line to look back on.
	 * PRE: lead and rest are not null; lead may be empty.
	 * POST: The line is queued for the chat box.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	private void say(String lead, String rest)
	{
		String message = new ChatMessageBuilder().append(ChatColorType.HIGHLIGHT).append(lead)
			.append(ChatColorType.NORMAL).append(rest).build();
		chatMessageManager.queue(QueuedMessage.builder().type(ChatMessageType.GAMEMESSAGE).runeLiteFormattedMessage(message).build());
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
}
