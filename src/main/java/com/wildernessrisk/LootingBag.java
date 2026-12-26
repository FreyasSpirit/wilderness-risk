package com.wildernessrisk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;

/**
 * Remembers what was in the player's looting bag when the game last sent its contents.
 * <p>
 * Unlike the inventory, the bag's contents aren't always available: the client only learns
 * them when the game sends the bag's container, such as when the player checks the bag.
 * Until then they are unknown, which is different from the bag being empty.
 */
final class LootingBag
{
	// null means the contents are unknown.
	private List<Item> contents;

	/** Returns whether the item is a looting bag, open or closed. */
	static boolean isLootingBag(int itemId)
	{
		return itemId == ItemID.LOOTING_BAG || itemId == ItemID.LOOTING_BAG_OPEN;
	}

	/** Updates the remembered contents after an item container has changed. */
	void onContainerChanged(int containerId, ItemContainer container)
	{
		if (containerId == InventoryID.LOOTING_BAG)
		{
			contents = copyItems(container);
		}
		else if (containerId == InventoryID.INV && !containsLootingBag(container))
		{
			// The bag was banked, destroyed or lost, so its contents may differ when one is next carried.
			forget();
		}
	}

	/** Forgets the contents, for example because another account may log in. */
	void forget()
	{
		contents = null;
	}

	boolean isKnown()
	{
		return contents != null;
	}

	/** Returns the last known contents, or an empty list if they are unknown. */
	List<Item> getItems()
	{
		return isKnown() ? Collections.unmodifiableList(contents) : Collections.emptyList();
	}

	private static List<Item> copyItems(ItemContainer container)
	{
		final List<Item> items = new ArrayList<>();
		for (Item item : container.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				items.add(item);
			}
		}
		return items;
	}

	/** Returns whether the inventory has a looting bag in it. */
	static boolean containsLootingBag(ItemContainer inventory)
	{
		for (Item item : inventory.getItems())
		{
			if (isLootingBag(item.getId()))
			{
				return true;
			}
		}
		return false;
	}
}
