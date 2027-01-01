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

The game keeps your items with the highest Grand Exchange value, one item at a time. Untradeable items that break are ranked by their repair cost, and other items with no GE price by their own value, which is higher than their alchemy value. A stack counts as one item per slot, so 3 slots can hold 3 of the same item. Everything else counts as risk, valued at its Grand Exchange price.

GE prices come from RuneLite's own price data, the same prices used for bank value and loot tracker totals. The plugin makes no network requests of its own.

## Blocking risky entry

Turn on **Block risky entry** to stop yourself from entering the Wilderness with too much on you. While you are outside the Wilderness and your risk is above your limit, the plugin cancels the click and says why in chat:

> Wilderness Risk: entry blocked. Risking 3.2M, limit is 1M.

It uses the same calculation as the skull, so skulls, Protect Item, high-risk worlds, rune pouches and looting bags all count. Repair costs are counted as they are above level 20 Wilderness, where they are highest. Nothing is ever blocked while you are in the Wilderness.

If RuneLite hasn't loaded item prices yet, entry is blocked whenever you carry more items than you would keep, because the risk is unknown.

**This is a safety net, not a guarantee.** It covers:

- **Tablets and scrolls**: Annakarl, Carrallanger, Dareeyak, Ghorrock, Cemetery, Ice Plateau and Wilderness crabs tablets, revenant cave scrolls, and revenant cave scrolls in a master scroll book
- **Spells**: Cemetery, Ice Plateau (and its group version, including accepting it from another player), Annakarl, Carrallanger, Dareeyak and Ghorrock teleports
- **Items**: burning amulets, Wilderness swords 3 and 4, and the black chinchompa teleport of Hunter and max capes
- **Your house**: portals to the Wilderness, the Wilderness obelisk, and the portal nexus
- **Ways in on foot**: the Wilderness ditch, the gates in Edgeville Dungeon, leaving Ferox Enclave, the one-way climbs from Trollheim and the God Wars Dungeon entrance, the magic door in Entrana's dungeon, and the exits of the Corporeal Beast's cave and the Chaos Altar. At Trollheim, the first climb of the path is blocked already, because the path leads nowhere else. Climbing back is always allowed.
- **Levers and canoes**: the levers in Ardougne, Edgeville and the Mage Arena bank, and canoes to the Wilderness Pond
- **The game's Wilderness warnings**: the "Enter Wilderness" button and "Teleport to level 32 Wilderness?" dialogs

It doesn't cover:

- **The ditch beside the Black Knights' Fortress, from some tiles**: near the edges of the safe land there, the plugin can't always tell which side you are on, so it allows the crossing
- **The King Black Dragon's lair**: its lever back to the Wilderness is left alone, so that you can't get trapped there
- **Number keys** when a canoe or the Chaos Altar asks if you are sure. Clicking "Yes, I'm brave." is blocked.
- **Routes that only exist on Bounty Hunter worlds, or in Leagues and Deadman**
- **Number keys** in the teleport menus of the Hunter and max capes and in "Teleport to level 32 Wilderness?" dialogs. The plugin only sees mouse clicks there. For example, pressing 7 and then 1 in the max cape's menu takes you to the black chinchompas, even above your limit.
- **Hotkeys in the portal nexus menu if the "Enter Wilderness" warning doesn't appear**. After a hotkey, only the warning's button can be blocked
- **An unchecked looting bag**: its contents aren't counted, so check it first

These are covered, but haven't been tried in the game yet. They have only been checked with automated tests and the game's item, spell and object IDs:

- **Tablets and scrolls**: all the tablets, and revenant cave scrolls used outside a master scroll book
- **Spells**: every one except Cemetery Teleport, and accepting another player's Tele Group Ice Plateau
- **Items**: burning amulets, Wilderness sword 3 and the Hunter cape
- **Your house**: the portals, the Wilderness obelisk, and a portal nexus in another player's house
- **Some warnings**: clicking "Yes" in "Teleport to level 32 Wilderness?" and in the God Wars Dungeon warning, and "Yes, I'm brave." for a canoe

## Settings

| Setting | Default | Description |
|---|---|---|
| Show on PvP worlds | On | Also show your risk anywhere on PvP worlds, not just in the Wilderness |
| Always show with a clue | Off | Show your risk anywhere while a clue scroll is in your inventory |
| Always assume skulled | Off | Calculate risk as if you were skulled |
| List kept items in tooltip | On | List the items you would keep in the hover tooltip |
| Grey / Green / Blue / Red skull | 100K / 500K / 1M / 10M | Risk at which each skull is shown |
| Block risky entry | Off | Cancel clicks that would take you into the Wilderness while your risk is above the limit |
| Block above | 1M | The highest risk you can enter the Wilderness with |

## Limitations

- **Some untradeable items still count as 0 GP**, such as Moon armour, whose repair cost depends on your Smithing level, and quest rewards like barrows gloves.
- **Untradeable items destroyed above level 20 Wilderness**, such as an unlocked infernal cape, count as their repair cost because they have no GE price.
- Repair costs are copied from the [OSRS Wiki](https://oldschool.runescape.wiki/w/(broken)), so they can be out of date after a game update. The wiki doesn't say whether locked items use up a kept slot; the plugin assumes they don't.
- **The total won't exactly match the game's Items Kept on Death window.** The game uses GE guide prices, while RuneLite can use actively traded prices. The game's total can also include untradeable items that you keep or that go to your gravestone, which this plugin counts as 0.
- Prices are RuneLite's latest snapshot, so a fast-moving item's price may lag behind the market.
- **Check your looting bag once to count its contents**, and again after logging in, taking it out of the bank or depositing its contents. The bank's "Empty containers" button is recognised automatically. After that, the plugin estimates what goes in from the items you take or use on the bag, because the game only sends the contents at certain times. Other ways of filling it, such as the Wilderness Agility Course dispenser, aren't counted until you check it again.
