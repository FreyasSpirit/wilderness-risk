package com.wildernessrisk;

import net.runelite.api.gameval.ItemID;

/** Values the game ranks items by when they have no GE price. */
final class KeepValues
{
	/**
	 * The game keeps the dragon defender over items worth far more than its alchemy value, but the exact value it uses
	 * isn't published. This is an estimate: the repair cost, which is also how the game values the Avernic defender.
	 * In game, the dragon defender was kept over a dragonfruit tree seed with a guide price of 151,365.
	 */
	private static final long DRAGON_DEFENDER = 240_000;

	private KeepValues()
	{
	}

	/** Returns the alchemy value, except for items that the game values differently. */
	static long withoutGePrice(int itemId, long alchemyPrice)
	{
		switch (itemId)
		{
			case ItemID.DRAGON_PARRYINGDAGGER:
			case ItemID.DRAGON_PARRYINGDAGGER_TROUVER:
				return DRAGON_DEFENDER;
			default:
				return alchemyPrice;
		}
	}
}
