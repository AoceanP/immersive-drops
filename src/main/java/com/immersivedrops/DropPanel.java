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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * WHAT: The sidebar panel: the plugin's name, the look button, the size slider, the Ground rings switch, the styles,
 * three Preview buttons, and Report bug and Suggest buttons.
 * FUNCTION: The constructor stacks a header, the look button, the slider, the switch, the style buttons, Preview a
 * drop, a row with Preview a pet and Collection log, and a row with the two feedback buttons. Report bug opens
 * bugLink(), a new GitHub issue with the version and a few questions filled in. Suggest opens a new issue tagged as an
 * idea. The panel never reads the game; the Preview buttons ask the plugin, which hops to the client thread itself.
 * WHY: An easy way for people to report problems or share ideas, and to see every moment without waiting for the drop.
 * PRE: Built on the Swing thread.
 * POST: Not applicable.
 * RETURN: Not applicable.
 * THROWS: Nothing.
 */
class DropPanel extends PluginPanel
{
	/** Logs at debug level only, as the Plugin Hub asks. */
	private static final Logger LOG = LoggerFactory.getLogger(DropPanel.class);

	/** The page for a new GitHub issue on this plugin. */
	private static final String ISSUES_LINK = "https://github.com/AoceanP/immersive-drops/issues/new";
	/** The darker colour behind buttons. */
	private static final Color BUTTON_COLOUR = new Color(22, 22, 22);
	/** The chosen style's button. */
	private static final Color CHOSEN_COLOUR = new Color(88, 62, 28);
	/** A button under the mouse. */
	private static final Color HOVER_COLOUR = new Color(44, 44, 44);
	/** The colour of the line under the title. */
	private static final Color SUBTLE_COLOUR = new Color(118, 118, 118);
	/** How round the button corners are. */
	private static final int BUTTON_ROUND = 8;
	/** Space around the panel's edge and between its parts, in pixels. */
	private static final int EDGE_GAP = 10;
	private static final int ROW_GAP = 6;
	private static final int BUTTON_GAP = 4;
	/** Padding inside a button, top and bottom then left and right. */
	private static final int BUTTON_PAD_Y = 4;
	private static final int BUTTON_PAD_X = 6;
	/** The slider moves in steps of this many percent. */
	private static final int SLIDER_STEP = 5;
	/** A switch that's on, and one that's off: the same colours as Immersive Skilling's panel. */
	private static final Color ON_COLOUR = new Color(96, 220, 140);
	private static final Color OFF_COLOUR = new Color(70, 70, 70);
	/** A switch's size, the height of its track, and the gap around its knob, in pixels. */
	private static final int SWITCH_WIDTH = 28;
	private static final int SWITCH_HEIGHT = 16;
	private static final int TRACK_HEIGHT = 14;
	private static final int KNOB_GAP = 2;

	/** The Ground rings switch, kept so it can follow the setting when it's changed in RuneLite's settings. */
	private final Toggle ringsSwitch = new Toggle();
	/** The look button, kept so its words can follow the setting. */
	private final JLabel lookButton;

	/**
	 * WHAT: Builds the panel.
	 * FUNCTION: A DynamicGridLayout stacks the rows: the title with a small line under it, the look button, the Effect
	 * size slider, the Ground rings switch, the Style buttons, Preview a drop (plugin::previewDrop), a row with Preview
	 * a pet (plugin::previewPet) and Collection log (plugin::previewLog), then Report bug and Suggest, which open their
	 * links with LinkBrowser.browse().
	 * WHY: Built once when the plugin starts.
	 * PRE: Swing thread. plugin is the running plugin.
	 * POST: The panel is ready to show in the sidebar.
	 * RETURN: Nothing (a constructor).
	 * THROWS: Nothing.
	 */
	DropPanel(ImmersiveDropsPlugin plugin, ImmersiveDropsConfig config, ConfigManager configManager)
	{
		super(false);
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel stack = new JPanel(new DynamicGridLayout(0, 1, 0, ROW_GAP));
		stack.setBackground(ColorScheme.DARK_GRAY_COLOR);
		stack.setBorder(BorderFactory.createEmptyBorder(EDGE_GAP, EDGE_GAP, EDGE_GAP, EDGE_GAP));

		JPanel titles = new JPanel(new GridLayout(2, 1));
		titles.setOpaque(false);
		titles.add(label("Immersive Drops", Color.WHITE, true));
		titles.add(label("Visual only. Only you can see it.", SUBTLE_COLOUR, false));
		stack.add(titles);

		lookButton = buildLookButton(config, configManager);
		showLook(config.hdLook());
		stack.add(lookButton);
		stack.add(slider(config, configManager));
		stack.add(ringsRow(config, configManager));
		stack.add(styles(config, configManager));

		stack.add(button("Preview a drop", "Plays a drop beside you: good, then great, then huge", plugin::previewDrop));

		JPanel previews = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		previews.setOpaque(false);
		previews.add(button("Preview a pet", "Plays a pet celebration: a new pet, one in your backpack, then one you already have",
			plugin::previewPet));
		previews.add(button("Collection log", "Plays the burst for a new collection log slot", plugin::previewLog));
		stack.add(previews);

		JPanel feedback = new JPanel(new GridLayout(1, 2, BUTTON_GAP, 0));
		feedback.setOpaque(false);
		feedback.add(button("Report bug", "Opens the plugin's GitHub page to report a bug",
			() -> LinkBrowser.browse(bugLink())));
		feedback.add(button("Suggest", "Opens the plugin's GitHub page to suggest an idea",
			() -> LinkBrowser.browse(ISSUES_LINK + "?labels=enhancement")));
		stack.add(feedback);

		add(stack, BorderLayout.NORTH);
	}

	/**
	 * WHAT: The button that switches between the HD look and the original one.
	 * FUNCTION: Clicking it saves the opposite of the HD look setting. The plugin hears about it and calls showLook().
	 * WHY: It's right at the top, so nobody who misses the old look has to search for it.
	 * PRE: Swing thread.
	 * POST: Nothing changes until you click it.
	 * RETURN: the button, without its words
	 * THROWS: Nothing.
	 */
	private static JLabel buildLookButton(ImmersiveDropsConfig config, ConfigManager configManager)
	{
		return button("", "Switches between the HD look and the original one. Nothing else changes",
			() -> configManager.setConfiguration(ImmersiveDropsConfig.CONFIG_GROUP, "hdLook", !config.hdLook()));
	}

	/**
	 * WHAT: The words on the look button.
	 * FUNCTION: They say what pressing it does: "Use original look" while HD is on, and "Use HD look" while it's off.
	 * WHY: A button should say what it will do.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the words
	 * THROWS: Nothing.
	 */
	static String lookText(boolean hd)
	{
		return hd ? "Use original look" : "Use HD look";
	}

	/**
	 * WHAT: Makes the look button match the setting.
	 * FUNCTION: Sets its words to lookText().
	 * WHY: The setting can also be changed in RuneLite's settings, and the panel should agree.
	 * PRE: Swing thread.
	 * POST: The button says what it will do.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void showLook(boolean hd)
	{
		lookButton.setText(lookText(hd));
	}

	/**
	 * WHAT: The Effect size slider, from 25% to 300%, with its value shown beside its name.
	 * FUNCTION: It starts at your saved size, kept inside the slider\'s range. A JSlider runs from MIN_EFFECT_SIZE to MAX_EFFECT_SIZE, starting at config.effectSize(). While you drag,
	 * the label beside "Effect size" follows it. When you let go (getValueIsAdjusting() is false), the value is rounded
	 * to the nearest SLIDER_STEP and saved with configManager.setConfiguration(), so it's the same setting as in
	 * RuneLite's settings.
	 * WHY: A slider is the quickest way to make every effect bigger or smaller.
	 * PRE: Swing thread.
	 * POST: Nothing changes until you move it.
	 * RETURN: the slider row
	 * THROWS: Nothing.
	 */
	private static JPanel slider(ImmersiveDropsConfig config, ConfigManager configManager)
	{
		JPanel row = new JPanel(new BorderLayout(0, BUTTON_GAP));
		row.setOpaque(false);
		JLabel value = label(config.effectSize() + "%", Color.WHITE, false);
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(label("Effect size", SUBTLE_COLOUR, false), BorderLayout.WEST);
		top.add(value, BorderLayout.EAST);
		row.add(top, BorderLayout.NORTH);
		// A hand-edited settings file can hold any number, and JSlider throws if it's out of range.
		int start = Math.max(ImmersiveDropsConfig.MIN_EFFECT_SIZE, Math.min(ImmersiveDropsConfig.MAX_EFFECT_SIZE, config.effectSize()));
		JSlider bar = new JSlider(ImmersiveDropsConfig.MIN_EFFECT_SIZE, ImmersiveDropsConfig.MAX_EFFECT_SIZE, start);
		bar.setOpaque(false);
		bar.setToolTipText("How big every effect is");
		bar.addChangeListener(e ->
		{
			try
			{
				int v = Math.round(bar.getValue() / (float) SLIDER_STEP) * SLIDER_STEP;
				value.setText(v + "%");
				if (!bar.getValueIsAdjusting())
				{
					configManager.setConfiguration(ImmersiveDropsConfig.CONFIG_GROUP, "effectSize", v);
				}
			}
			catch (RuntimeException ex)
			{
				LOG.debug("Effect size slider failed", ex);
			}
		});
		row.add(bar, BorderLayout.CENTER);
		return row;
	}

	/**
	 * WHAT: Three buttons for picking how drops celebrate: Treasure, Beacon and Comet.
	 * FUNCTION: There's one button per EffectStyle, side by side. The chosen one is CHOSEN_COLOUR. Clicking a button
	 * saves its style with configManager.setConfiguration() (the same setting as in RuneLite's settings) and
	 * recolours the buttons so the new choice stands out.
	 * WHY: Quicker than finding the dropdown in the settings, and it shows every choice at once.
	 * PRE: Swing thread.
	 * POST: Nothing changes until you click one.
	 * RETURN: the row of buttons, with "Style" above it
	 * THROWS: Nothing.
	 */
	private static JPanel styles(ImmersiveDropsConfig config, ConfigManager configManager)
	{
		JPanel row = new JPanel(new BorderLayout(0, BUTTON_GAP));
		row.setOpaque(false);
		row.add(label("Style", SUBTLE_COLOUR, false), BorderLayout.NORTH);
		ImmersiveDropsConfig.EffectStyle[] options = ImmersiveDropsConfig.EffectStyle.values();
		JPanel buttons = new JPanel(new GridLayout(1, options.length, BUTTON_GAP, 0));
		buttons.setOpaque(false);
		JLabel[] cells = new JLabel[options.length];
		for (int i = 0; i < options.length; i++)
		{
			ImmersiveDropsConfig.EffectStyle option = options[i];
			cells[i] = button(option.toString(), "Use the " + option + " style", () ->
			{
				configManager.setConfiguration(ImmersiveDropsConfig.CONFIG_GROUP, "effectStyle", option.name());
				for (int j = 0; j < cells.length; j++)
				{
					cells[j].setBackground(options[j] == option ? CHOSEN_COLOUR : BUTTON_COLOUR);
				}
			});
			cells[i].setBackground(option == config.effectStyle() ? CHOSEN_COLOUR : BUTTON_COLOUR);
			buttons.add(cells[i]);
		}
		row.add(buttons, BorderLayout.CENTER);
		return row;
	}

	/**
	 * WHAT: The Ground rings row: its name on the left and an on/off switch on the right.
	 * FUNCTION: ringsSwitch starts at config.groundRings(). Clicking it saves the opposite with
	 * configManager.setConfiguration(), the same setting as in RuneLite's settings, and flips the switch to match.
	 * WHY: Some people don't like the circles on the ground. Immersive Skilling has this switch in its panel, so the
	 * whole series does.
	 * PRE: Swing thread.
	 * POST: Nothing changes until you click it.
	 * RETURN: the row
	 * THROWS: Nothing.
	 */
	private JPanel ringsRow(ImmersiveDropsConfig config, ConfigManager configManager)
	{
		JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
		row.setOpaque(false);
		row.add(label("Ground rings", SUBTLE_COLOUR, false), BorderLayout.CENTER);
		ringsSwitch.setOn(config.groundRings());
		ringsSwitch.setToolTipText("Show or hide the rings that spread across the ground");
		ringsSwitch.addMouseListener(new MouseAdapter()
		{
			/**
			 * WHAT: Flips Ground rings when you click the switch.
			 * FUNCTION: It saves the opposite of the current setting and shows the switch the new way.
			 * WHY: Writing straight to RuneLite's settings keeps the panel and the settings screen in agreement.
			 * PRE: Swing thread.
			 * POST: The setting is saved and the switch repainted.
			 * RETURN: Nothing.
			 * THROWS: Nothing; RuntimeExceptions are caught.
			 */
			@Override
			public void mouseReleased(MouseEvent e)
			{
				try
				{
					boolean on = !config.groundRings();
					configManager.setConfiguration(ImmersiveDropsConfig.CONFIG_GROUP, "groundRings", on);
					ringsSwitch.setOn(on);
				}
				catch (RuntimeException ex)
				{
					LOG.debug("Ground rings switch failed", ex);
				}
			}
		});
		row.add(ringsSwitch, BorderLayout.EAST);
		return row;
	}

	/**
	 * WHAT: Shows the Ground rings switch as on or off.
	 * FUNCTION: ringsSwitch.setOn(on) repaints it.
	 * WHY: When the setting is changed in RuneLite's settings, the plugin calls this so the panel agrees.
	 * PRE: Swing thread.
	 * POST: The switch shows on.
	 * RETURN: Nothing.
	 * THROWS: Nothing.
	 */
	void showRings(boolean on)
	{
		ringsSwitch.setOn(on);
	}

	/**
	 * WHAT: The link for a new bug report, with the version and a few questions filled in.
	 * FUNCTION: It writes the version and two questions into body, runs it through encode(), and adds it to
	 * ISSUES_LINK with ?labels=bug.
	 * WHY: Reports are much more useful when they say which version and which drop.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the full link
	 * THROWS: Nothing.
	 */
	static String bugLink()
	{
		String body = "Plugin version: " + ImmersiveDropsPlugin.PLUGIN_VERSION + "\n\n"
			+ "What happened:\n\n"
			+ "Which drop, pet or monster:\n";
		return ISSUES_LINK + "?labels=bug&body=" + encode(body);
	}

	/**
	 * WHAT: Makes text safe to put in a link.
	 * FUNCTION: Letters, digits and -_.~ stay as they are. Everything else becomes %XX using
	 * String.format("%%%02X", (int) c), which is how links carry spaces and line breaks.
	 * WHY: The questions have spaces, colons and line breaks that would break the link.
	 * PRE: text is not null.
	 * POST: Nothing changes.
	 * RETURN: the encoded text
	 * THROWS: Nothing.
	 */
	static String encode(String text)
	{
		StringBuilder out = new StringBuilder();
		for (char c : text.toCharArray())
		{
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || "-_.~".indexOf(c) >= 0)
			{
				out.append(c);
			}
			else
			{
				out.append(String.format("%%%02X", (int) c));
			}
		}
		return out.toString();
	}

	/**
	 * WHAT: A label in RuneScape's font.
	 * FUNCTION: FontManager.getRunescapeBoldFont() when bold is true, getRunescapeSmallFont() otherwise.
	 * WHY: So the panel feels like part of the game.
	 * PRE: None.
	 * POST: Nothing changes.
	 * RETURN: the label
	 * THROWS: Nothing.
	 */
	private static JLabel label(String text, Color colour, boolean bold)
	{
		JLabel l = new JLabel(text);
		l.setFont(bold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeSmallFont());
		l.setForeground(colour);
		return l;
	}

	/**
	 * WHAT: A rounded button that lights up under the mouse and runs an action when clicked.
	 * FUNCTION: A RoundLabel styled as a button. On hover it turns HOVER_COLOUR and back to BUTTON_COLOUR when the
	 * mouse leaves. On release it runs onClick, but only for a left click that's still on the button, and catches
	 * anything that goes wrong so one failing button can't break the panel.
	 * WHY: Swing's own buttons don't match RuneLite's dark look.
	 * PRE: Swing thread.
	 * POST: Nothing changes.
	 * RETURN: the button
	 * THROWS: Nothing.
	 */
	private static JLabel button(String text, String tooltip, Runnable onClick)
	{
		RoundLabel b = new RoundLabel(text, BUTTON_ROUND);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setForeground(Color.WHITE);
		b.setBackground(BUTTON_COLOUR);
		b.setToolTipText(tooltip);
		b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		b.setBorder(BorderFactory.createEmptyBorder(BUTTON_PAD_Y, BUTTON_PAD_X, BUTTON_PAD_Y, BUTTON_PAD_X));
		b.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				b.setBackground(HOVER_COLOUR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				b.setBackground(BUTTON_COLOUR);
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (b.contains(e.getPoint()) && e.getButton() == MouseEvent.BUTTON1)
				{
					try
					{
						onClick.run();
					}
					catch (RuntimeException ex)
					{
						// A button that fails (say, no web browser for Report bug) mustn't break the panel.
						LOG.debug("Panel button {} failed", text, ex);
					}
				}
			}
		});
		return b;
	}

	/**
	 * WHAT: A label on a rounded background, used for the buttons.
	 * FUNCTION: paintComponent() fills a RoundRectangle2D in the background colour, then draws the text on top.
	 * WHY: Rounded buttons match the rest of RuneLite's sidebar.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class RoundLabel extends JLabel
	{
		private final int radius;

		/**
		 * WHAT: Makes a rounded, centred label.
		 * FUNCTION: setOpaque(false) because it paints its own rounded background.
		 * WHY: Used by button().
		 * PRE: None.
		 * POST: The label is ready.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		RoundLabel(String text, int radius)
		{
			super(text, SwingConstants.CENTER);
			this.radius = radius;
			setOpaque(false);
		}

		/**
		 * WHAT: Paints the rounded background, then the text.
		 * FUNCTION: It fills the rounded shape in getBackground(), then super.paintComponent(g) draws the text.
		 * WHY: Custom painting gives the rounded corners.
		 * PRE: Swing thread.
		 * POST: The label is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(getBackground());
			g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));
			g2.dispose();
			super.paintComponent(g);
		}
	}

	/**
	 * WHAT: An on/off switch, the same as Immersive Skilling's.
	 * FUNCTION: on decides the look: ON_COLOUR with the knob on the right, or OFF_COLOUR with it on the left.
	 * WHY: A checkbox looks out of place in RuneLite's dark sidebar; a switch reads at a glance.
	 * PRE: Not applicable.
	 * POST: Not applicable.
	 * RETURN: Not applicable.
	 * THROWS: Nothing.
	 */
	static class Toggle extends JComponent
	{
		private boolean on;

		/**
		 * WHAT: Makes a switch.
		 * FUNCTION: SWITCH_WIDTH by SWITCH_HEIGHT makes it a small pill, with a hand cursor.
		 * WHY: The size fits neatly at the end of a row.
		 * PRE: None.
		 * POST: The switch is ready, showing off until setOn() is called.
		 * RETURN: Nothing (a constructor).
		 * THROWS: Nothing.
		 */
		Toggle()
		{
			setPreferredSize(new Dimension(SWITCH_WIDTH, SWITCH_HEIGHT));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		/**
		 * WHAT: Shows the switch as on or off.
		 * FUNCTION: It stores on and repaints.
		 * WHY: Called when you click it and when the setting changes elsewhere.
		 * PRE: Swing thread.
		 * POST: The switch repaints.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		void setOn(boolean on)
		{
			this.on = on;
			repaint();
		}

		/**
		 * WHAT: Whether the switch shows on.
		 * FUNCTION: return on;
		 * WHY: For tests and anything that needs to read it.
		 * PRE: None.
		 * POST: Nothing changes.
		 * RETURN: true when on
		 * THROWS: Nothing.
		 */
		boolean isOn()
		{
			return on;
		}

		/**
		 * WHAT: Paints the switch.
		 * FUNCTION: It fills a rounded track TRACK_HEIGHT tall in ON_COLOUR or OFF_COLOUR, then a white knob KNOB_GAP in
		 * from the right (on) or the left (off).
		 * WHY: Custom painting is how the switch is drawn.
		 * PRE: Swing thread.
		 * POST: The switch is painted.
		 * RETURN: Nothing.
		 * THROWS: Nothing.
		 */
		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int y = (getHeight() - TRACK_HEIGHT) / 2;
			int w = getWidth();
			g2.setColor(on ? ON_COLOUR : OFF_COLOUR);
			g2.fill(new RoundRectangle2D.Float(0, y, w, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT));
			g2.setColor(Color.WHITE);
			int knob = TRACK_HEIGHT - KNOB_GAP * 2;
			g2.fill(new Ellipse2D.Float(on ? w - TRACK_HEIGHT + KNOB_GAP : KNOB_GAP, y + KNOB_GAP, knob, knob));
			g2.dispose();
		}
	}
}
