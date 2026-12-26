# Wilderness Risk

A [RuneLite](https://runelite.net) plugin that shows how much GP you would lose if you died in the Wilderness, as a coloured Deadman skull above your character's head.

<img src="docs/skull-brown.png" alt="Brown skull"> <img src="docs/skull-grey.png" alt="Grey skull"> <img src="docs/skull-green.png" alt="Green skull"> <img src="docs/skull-blue.png" alt="Blue skull"> <img src="docs/skull-red.png" alt="Red skull">

## What it does

While you are in the Wilderness, a skull is drawn above your head. Its colour shows how much you are risking, and the amount is shown just above it. If you already have a PK skull or an overhead prayer, the risk skull sits above them.

<table align="center">
  <tr>
    <td align="center"><img src="docs/example-brown.png" width="240" alt="Player with a brown skull above their head and the amount 48.6K shown above it"></td>
    <td align="center"><img src="docs/example-red.png" width="240" alt="Player with a red skull above their head and the amount 373M shown above it"></td>
  </tr>
  <tr>
    <td align="center">Low risk: 48.6K (brown)</td>
    <td align="center">High risk: 373M (red)</td>
  </tr>
</table>

Hover over the skull for a breakdown:

- **Risk**: the GE value you would lose on death, plus the cost of repairing broken items
- **Carried**: the total GE value of your inventory and equipment
- **Repairs**: how much of the risk is repair costs, shown when there are any
- **Lost for good**: untradeable items you would lose permanently, such as an unlocked infernal cape above level 20 Wilderness
- **Skulled** and **Protect Item** status
- **Looting bag**: whether its contents are counted, shown while you carry one
- **Kept**: which items you would keep (optional)

The risk is recalculated every game tick, so it keeps up as you pick up loot, get skulled or switch Protect Item on and off.

## Risk tiers

| Skull | Tier | Default risk |
|:---:|---|---|
| <img src="docs/skull-brown.png" alt="Brown skull"> | Brown | under 100K |
| <img src="docs/skull-grey.png" alt="Grey skull"> | Grey | 100K+ |
| <img src="docs/skull-green.png" alt="Green skull"> | Green | 500K+ |
| <img src="docs/skull-blue.png" alt="Blue skull"> | Blue | 1M+ |
| <img src="docs/skull-red.png" alt="Red skull"> | Red | 10M+ |

All thresholds can be changed in the plugin settings.

## How risk is calculated

The plugin follows the game's item-keeping rules on death:

- **Unskulled**: you keep your 3 most valuable items.
- **Skulled**: you keep nothing.
- **Protect Item**: keeps 1 extra item. It is disabled on high-risk worlds.
- **High-risk worlds**: you keep nothing, even if you are unskulled. To avoid entering the Wilderness on one by accident, we recommend the [Wilderness Warnings](https://runelite.net/plugin-hub/show/wilderness-warnings) plugin.
- **Rune pouch**: the runes inside are always lost to another player, even if the pouch is locked.
- **Looting bag**: the bag and everything in it are always lost to another player.
- **Untradeable items that break**, such as fire capes, defenders and void: the repair cost counts as risk unless the item is one of those you keep.
- **Locked items**: these always count their repair cost, which is a flat 500K above level 20 Wilderness. The Trouver parchment stays on the item, so it isn't counted.
- **Ornament kits** on defenders and void are lost when the item breaks, so their GE price is counted too.

The game keeps your items with the highest Grand Exchange value, one item at a time. Items with no GE price are ranked by their alchemy value instead. A stack counts as one item per slot, so 3 slots can hold 3 of the same item. Everything else counts as risk, valued at its Grand Exchange price.

GE prices come from RuneLite's own price data, the same prices used for bank value and loot tracker totals. The plugin makes no network requests of its own.

## Settings

| Setting | Default | Description |
|---|---|---|
| Show on PvP worlds | On | Also show your risk anywhere on PvP worlds, not just in the Wilderness |
| Always show with a clue | Off | Show your risk anywhere while a clue scroll is in your inventory |
| Always assume skulled | Off | Calculate risk as if you were skulled |
| List kept items in tooltip | On | List the items you would keep in the hover tooltip |
| Grey / Green / Blue / Red skull | 100K / 500K / 1M / 10M | Risk at which each skull is shown |

## Limitations

- **Some untradeable items still count as 0 GP**, such as Moon armour, whose repair cost depends on your Smithing level, and quest rewards like barrows gloves.
- **Untradeable items destroyed above level 20 Wilderness**, such as an unlocked infernal cape, count as their repair cost because they have no GE price.
- Repair costs are copied from the [OSRS Wiki](https://oldschool.runescape.wiki/w/(broken)), so they can be out of date after a game update. The wiki doesn't say whether locked items use up a kept slot; the plugin assumes they don't.
- **The total won't exactly match the game's Items Kept on Death window.** The game uses GE guide prices, while RuneLite can use actively traded prices. The game's total can also include untradeable items that you keep or that go to your gravestone, which this plugin counts as 0.
- Prices are RuneLite's latest snapshot, so a fast-moving item's price may lag behind the market.
- **Check your looting bag once to count its contents**, and again after logging in, taking it out of the bank or depositing its contents. The bank's "Empty containers" button is recognised automatically. After that, the plugin estimates what goes in from the items you take or use on the bag, because the game only sends the contents at certain times. Other ways of filling it, such as the Wilderness Agility Course dispenser, aren't counted until you check it again.
