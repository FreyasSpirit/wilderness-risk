package com.wildernessrisk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;

/**
 * Remembers what was in the player's looting bag when the game last sent its contents.
 * <p>
 * Unlike the inventory, the bag's contents aren't always available: the client only learns
 * them when the game sends the bag's container, such as when the player checks the bag.
 * Until then they are unknown, which is different from the bag being empty.
 */
final class LootingBag
{
	/** Sent after using the bank's "Empty containers" button. The game doesn't send the bag's contents for it. */
	private static final String CONTAINERS_EMPTIED_MESSAGE = "You empty all of your containers into the bank.";
	/** Total shown in the bag's window when nothing is in it. */
	private static final String EMPTY_TOTAL = "Value: -";

	// null means the contents are unknown.
	private List<Item> contents;
	/** Whether items have been added by addItem since the game last sent the contents. */
	private boolean estimated;
	private boolean emptyWindowWasOpen;
	/** Whether the game has sent the contents since the last call to checkForEmptyBag. */
	private boolean containerJustSent;

	/** Returns whether the item is a looting bag, open or closed. */
	static boolean isLootingBag(int itemId)
	{
		return itemId == ItemID.LOOTING_BAG || itemId == ItemID.LOOTING_BAG_OPEN;
	}

	/** Returns whether a game message says the bag was emptied into the bank. */
	static boolean isEmptiedMessage(String message)
	{
		return CONTAINERS_EMPTIED_MESSAGE.equals(message);
	}

	/** Returns whether a click may move items from the bag to the bank. */
	static boolean isBankingClick(int componentId, String option, int itemId)
	{
		return componentId == InterfaceID.Bankside.LOOTINGBAG_BANKALL
			|| componentId == InterfaceID.Bankside.LOOTINGBAG_ITEMS
			|| componentId == InterfaceID.BankDepositbox.DEPOSIT_LOOTINGBAG
			|| (isLootingBag(itemId) && option.startsWith("Empty"));
	}

	/** Updates the remembered contents after an item container has changed. */
	void onContainerChanged(int containerId, ItemContainer container)
	{
		if (containerId == InventoryID.LOOTING_BAG)
		{
			setContents(copyItems(container));
			containerJustSent = true;
		}
		else if (containerId == InventoryID.INV && !containsLootingBag(container))
		{
			// The bag was banked, destroyed or lost, so its contents may differ when one is next carried.
			forget();
		}
	}

	/**
	 * Records that the bag is empty if its window is open and says so. The game may not send a container for an
	 * empty bag, so onContainerChanged alone would leave it unknown. Must be called once per tick.
	 */
	void checkForEmptyBag(Client client)
	{
		final Widget total = client.getWidget(InterfaceID.WildernessLootingbag.TOTAL);
		final boolean emptyWindowIsOpen =
			total != null && !total.isHidden() && EMPTY_TOTAL.equalsIgnoreCase(total.getText());
		// Only when the window opens: if it stays open, its text doesn't change when an item is picked up.
		final boolean justOpened = emptyWindowIsOpen && !emptyWindowWasOpen;

		// The text can lag while the window loads, so contents sent in the same tick win. The client's stored
		// container isn't used, because it can still hold items from before the bag was emptied.
		if (justOpened && !containerJustSent)
		{
			setEmpty();
		}
		emptyWindowWasOpen = emptyWindowIsOpen;
		containerJustSent = false;
	}

	/** Records that the bag has nothing in it. */
	void setEmpty()
	{
		setContents(new ArrayList<>());
	}

	/** Adds an item the game hasn't reported yet. Does nothing if the rest of the contents are unknown. */
	void addItem(int itemId, int quantity)
	{
		if (isKnown() && quantity > 0)
		{
			contents.add(new Item(itemId, quantity));
			estimated = true;
		}
	}

	private void setContents(List<Item> items)
	{
		contents = items;
		estimated = false;
	}

	/** Forgets the contents, for example because another account may log in. */
	void forget()
	{
		setContents(null);
	}

	boolean isKnown()
	{
		return contents != null;
	}

	/** Returns whether the contents include items that were added since the game last sent them. */
	boolean isEstimated()
	{
		return estimated;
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
