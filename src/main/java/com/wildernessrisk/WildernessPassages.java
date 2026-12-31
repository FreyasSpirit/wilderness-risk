package com.wildernessrisk;

import net.runelite.api.Client;
import net.runelite.api.coords.WorldArea;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.ObjectID;

/**
 * Recognises the ditch, levers, exits and other objects that take the player into the Wilderness.
 * <p>
 * The plugin never blocks a click made inside the Wilderness, so most objects need no check for the direction. The
 * exceptions are those whose Wilderness side doesn't count as inside: blocking there could stop an escape.
 */
final class WildernessPassages
{
	/** How far an object can be from the expected place, because most passages have several clickable tiles. */
	private static final int NEARBY_DISTANCE = 5;

	/** The gates into the Wilderness part of Edgeville Dungeon. The same gates are used elsewhere too. */
	private static final WorldPoint EDGEVILLE_DUNGEON_GATES = new WorldPoint(3131, 9917, 0);
	private static final WorldPoint ENTRANA_MAGIC_DOOR = new WorldPoint(2874, 9750, 0);
	private static final WorldPoint GOD_WARS_ROCKS = new WorldPoint(2943, 3768, 0);

	/** The last safe tiles south of the Wilderness ditch. */
	private static final int DITCH_SOUTH_SIDE_Y = 3520;
	/**
	 * Safe land that is further north than the rest, beside the Black Knights' Fortress. The ditch on its west side is
	 * crossed from east to west. This leaves out the edges, where some tiles are in the Wilderness.
	 */
	private static final WorldArea DITCH_NORTHERN_SAFE_AREA = new WorldArea(2997, 3521, 34, 13, 0);

	private WildernessPassages()
	{
	}

	/** Returns whether using the first option of the clicked object takes a player who is outside the Wilderness into it. */
	static boolean isEntry(Client client, MenuOptionClicked event)
	{
		switch (event.getId())
		{
			// The levers in Ardougne, Edgeville and the Mage Arena bank.
			case ObjectID.WILDINLEVER:
			case ObjectID.EDGEVILLE_WILDY_LEVER:
			case ObjectID.MAGEARENA_LEVER_FROM_CELLAR:
			case ObjectID.CORP_CAVE_EXIT:
			// The barriers of Ferox Enclave. Entering it is never blocked, because the outside counts as inside.
			case ObjectID.WILDY_HUB_ENTRY_BARRIER:
			case ObjectID.WILDY_HUB_ENTRY_BARRIER_M:
				return true;
			case ObjectID.DITCH_WILDERNESS_COVER:
			case ObjectID.DITCH_WILDERNESS_COVER_MEMBERS:
				return isOnSafeSideOfDitch(playerLocation(client));
			case ObjectID.TROLLHEIM_WILDY_CLIMB_ROCKS:
				// Three climbs in a row lead east to the Wilderness and nowhere else, so all are blocked. Climbing back
				// west is allowed, so that the player can't get stuck between them.
				return objectLocation(client, event).getX() >= playerLocation(client).getX();
			case ObjectID.GODWARS_CLIMBING_ROCKS_PLAIN_DOWN:
				return isNearby(client, event, GOD_WARS_ROCKS);
			case ObjectID.ZANARISMAGICDOOR:
				return isNearby(client, event, ENTRANA_MAGIC_DOOR);
			case ObjectID.MEMBERGATEL:
			case ObjectID.MEMBERGATER:
				// The first tiles north of the gates don't count as inside the Wilderness, so check the direction.
				return isNearby(client, event, EDGEVILLE_DUNGEON_GATES)
					&& playerLocation(client).getY() <= EDGEVILLE_DUNGEON_GATES.getY();
			default:
				return false;
		}
	}

	/**
	 * Returns whether the player would enter the Wilderness by crossing the ditch. The first tiles across it don't count
	 * as inside, so this goes by where the player stands. In doubt it returns false, to never block an escape.
	 */
	private static boolean isOnSafeSideOfDitch(WorldPoint player)
	{
		return player.getY() <= DITCH_SOUTH_SIDE_Y || DITCH_NORTHERN_SAFE_AREA.contains(player);
	}

	private static boolean isNearby(Client client, MenuOptionClicked event, WorldPoint expected)
	{
		return objectLocation(client, event).distanceTo(expected) <= NEARBY_DISTANCE;
	}

	private static WorldPoint playerLocation(Client client)
	{
		return client.getLocalPlayer().getWorldLocation();
	}

	private static WorldPoint objectLocation(Client client, MenuOptionClicked event)
	{
		return WorldPoint.fromScene(client.getWorldView(event.getMenuEntry().getWorldViewId()),
			event.getParam0(), event.getParam1(), playerLocation(client).getPlane());
	}
}
