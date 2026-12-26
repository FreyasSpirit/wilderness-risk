package com.wildernessrisk;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.Item;
import net.runelite.api.annotations.Varbit;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/**
 * Reads the runes stored in the player's rune pouch.
 * <p>
 * The contents are not in an item container. The game stores them in one pair of varbits
 * per slot: the rune type, which the RUNEPOUCH_RUNE enum maps to an item ID, and the quantity.
 */
final class RunePouch
{
	private static final int[] TYPE_VARBITS = {
		VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
		VarbitID.RUNE_POUCH_TYPE_4, VarbitID.RUNE_POUCH_TYPE_5, VarbitID.RUNE_POUCH_TYPE_6
	};
	private static final int[] QUANTITY_VARBITS = {
		VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2, VarbitID.RUNE_POUCH_QUANTITY_3,
		VarbitID.RUNE_POUCH_QUANTITY_4, VarbitID.RUNE_POUCH_QUANTITY_5, VarbitID.RUNE_POUCH_QUANTITY_6
	};

	private RunePouch()
	{
	}

	/** Returns whether the item is a rune pouch: normal or divine, locked or unlocked. */
	static boolean isRunePouch(int itemId)
	{
		return itemId == ItemID.BH_RUNE_POUCH
			|| itemId == ItemID.BH_RUNE_POUCH_TROUVER
			|| itemId == ItemID.DIVINE_RUNE_POUCH
			|| itemId == ItemID.DIVINE_RUNE_POUCH_TROUVER;
	}

	/**
	 * Returns the runes in the pouch, one item per filled slot. This doesn't check that the
	 * player is carrying the pouch, so callers must do that first.
	 */
	static List<Item> getRunes(Client client)
	{
		final EnumComposition runeItemIds = client.getEnum(EnumID.RUNEPOUCH_RUNE);
		final List<Item> runes = new ArrayList<>();
		for (int i = 0; i < TYPE_VARBITS.length; i++)
		{
			@Varbit final int typeVarbit = TYPE_VARBITS[i];
			@Varbit final int quantityVarbit = QUANTITY_VARBITS[i];
			final int type = client.getVarbitValue(typeVarbit);
			final int quantity = client.getVarbitValue(quantityVarbit);
			if (type != 0 && quantity > 0)
			{
				runes.add(new Item(runeItemIds.getIntValue(type), quantity));
			}
		}
		return runes;
	}
}
