package com.wildernessrisk;

import java.util.Collection;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemMapping;

/**
 * Values the game ranks items by when they have no GE price and don't break.
 * <p>
 * These are the item's full value, not its alchemy value, apart from a few items with a value of their own. Those were
 * read from "Guide risk value" in the game's Items Kept on Death window on 1 January 2027.
 */
final class KeepValues
{
	private static final long BARROWS_GLOVES = 74_400;
	/** The legs are 30,011, and the hood and gloves 60,020 together. The other pieces weren't checked. */
	private static final long GRACEFUL = 30_010;

	private KeepValues()
	{
	}

	/** Returns what the game ranks an item without a GE price by, given the item's full value. */
	static long withoutGePrice(int itemId, long value)
	{
		if (itemId == ItemID.HUNDRED_GAUNTLETS_LEVEL_10)
		{
			return BARROWS_GLOVES;
		}
		return isGraceful(itemId) ? GRACEFUL : value;
	}

	/**
	 * Returns whether RuneLite's price for an item can be used. RuneLite prices graceful by the marks of grace it costs,
	 * but the game doesn't rank it by that, and it isn't dropped to the killer.
	 */
	static boolean hasGePrice(int itemId)
	{
		return !isGraceful(itemId);
	}

	/** Leaves out trailblazer graceful: its price includes the ornament kit, which is dropped to the killer. */
	private static boolean isGraceful(int itemId)
	{
		final Collection<ItemMapping> mappings = ItemMapping.map(itemId);
		return mappings != null && mappings.stream().allMatch(mapping -> mapping.getTradeableItem() == ItemID.GRACE);
	}
}
