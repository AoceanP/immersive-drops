# Immersive Drops

Big drops and pets are the moments everyone grinds for, and the game marks them with a single line of chat. Immersive Drops gives them a celebration around your character: a beam of light on the loot, a burst around you, the item itself rising out of the pile, and a puff of light as a new pet appears beside you. Everything is drawn on your client only: nobody else sees it, and nothing changes how the game plays.

Part of the Immersive series, with Immersive Skilling, Immersive Questing and Immersive Diaries.

## What you'll see

- **Good drop** (100k by default): a beam in green rises from the loot, with sparks and a ring around you.
- **Great drop** (1m by default): an orange beam, a ceremony around you in your chosen style, and the item rises out of the loot and spins.
- **Huge drop** (10m by default): a tall purple pillar of light showering stars, the biggest ceremony, and the item rising from the loot.
- **Pet:** a big pink celebration around you with "New pet!", then a puff of light right on your pet as it appears, with "Welcome, Baby mole!". A pet that goes into your backpack gets "New pet! It's in your backpack", and one you already own gets a smaller "You would have got a pet!".
- **New collection log slot:** a gold burst with "New collection log: ..." and the item's icon. This catches rare untradeables that have no price.

Every drop shows a pop such as "Great drop: Abyssal whip (1.5m)".

## How it works

- **Drops:** RuneLite already tells plugins exactly what a monster or player dropped. Immersive Drops prices each item with RuneLite's own prices and uses the most valuable stack to pick the tier. Raid chests, clues and other rewards come from RuneLite's Loot Tracker, which is on by default.
- **Pets:** the game always posts the same line when a pet drops ("You have a funny feeling like you're being followed."), so the pet moment is never a guess.
- **Collection log:** the game's "New item added to your collection log" line. Turn on the game's collection log chat message in the in-game settings for this one.

## Styles

Pick how great drops, huge drops and pets look, with the Style buttons in the panel or in the settings:

- **Classic:** one big moment: a glow around you, a ring across the ground and a burst of sparkles.
- **Fireworks:** shells burst in the air around you one after another.
- **Starfall:** a soft light above you, stars drifting down, and motes rising from your feet.

## Sidebar panel

- **Effect size slider:** make every effect smaller or bigger, from 25% to 300%.
- **Style buttons:** Classic, Fireworks or Starfall.
- **Preview a drop:** plays a drop beside you, good, then great, then huge.
- **Preview a pet** and **Collection log:** play those moments where you stand.
- **Report bug** and **Suggest:** open a new GitHub issue. Bug reports come with the plugin version filled in.

## Settings

- **Drops:** Drop effects (on), Good drop from (100,000), Great drop from (1,000,000), Huge drop from (10,000,000), Scale with the tier (on), Beam on the loot (on), Item rises (on). Set a value to 0 to turn that tier off.
- **Pets and collection log:** Pet effects (on), Pets you already have (on), New collection log slot (on)
- **Look:** Style, Effect size, a colour for each tier and for pets, Ground rings (on)
- **Panel:** Sidebar panel (on)

## Fair play

Immersive Drops only reacts to loot RuneLite has already seen and the game's own chat messages. It doesn't highlight loot for you to find, doesn't change your character, other players or NPCs, and doesn't automate anything.

## Feedback

Use the **Report bug** or **Suggest** buttons in the panel, or open an issue on GitHub.
