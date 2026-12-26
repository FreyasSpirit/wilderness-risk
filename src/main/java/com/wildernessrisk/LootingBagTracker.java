package com.wildernessrisk;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;

/**
 * Estimates what goes into the looting bag between checks, because the game doesn't send the bag's contents when an
 * item is added.
 * <p>
 * An item the player takes, but which doesn't reach their inventory, must have gone into the open bag. An item used on
 * the bag went in if it then left the inventory. Mistakes last only until the bag is next checked.
 */
@Slf4j
@RequiredArgsConstructor
final class LootingBagTracker
{
	/** How long an earlier click still counts after a newer one, because the game responds a little later. */
	private static final int CLICK_GRACE_TICKS = 2;
	/** The same for Telekinetic Grab, which can't be cancelled once cast and takes several ticks to land. */
	private static final int TELEGRAB_GRACE_TICKS = 10;
	/** Ticks to wait after an item leaves the ground for it to reach the inventory. */
	private static final int INVENTORY_DELAY_TICKS = 1;
	/** Items on tables are taken from the next tile. */
	private static final int MAX_TAKE_DISTANCE = 1;

	private final LootingBag lootingBag;

	private final List<Click> clicks = new ArrayList<>();
	private final List<Pickup> pickups = new ArrayList<>();
	/** The inventory at the end of the previous tick. */
	private Item[] previousInventory = new Item[0];
	/** Whether the game has sent the bag's contents, or said it was emptied, since the previous tick. */
	private boolean bagUpdated;
	private int lastTick;

	/** A click that may put an item in the bag. */
	@RequiredArgsConstructor
	private static final class Click
	{
		private final int itemId;
		/** Where the item is on the ground, or null if it is being used on the bag from the inventory. */
		private final WorldPoint groundLocation;
		private final boolean telegrab;
		private int expiryTick = Integer.MAX_VALUE;

		/** Makes the click stop counting after a grace period from the given tick, unless it already expires sooner. */
		private void expireAfter(int tick)
		{
			final int graceTicks = telegrab ? TELEGRAB_GRACE_TICKS : CLICK_GRACE_TICKS;
			expiryTick = Math.min(expiryTick, tick + graceTicks);
		}
	}

	/** An item the player picked up that is in either the inventory or the bag. */
	@RequiredArgsConstructor
	private static final class Pickup
	{
		private final int itemId;
		private final int quantity;
		private final int inventoryCountBefore;
		private int reachedInventory;
		private int ticksWaited;
	}

	/** Records a click to take an item from the ground, by hand or with Telekinetic Grab. */
	void onTakeClicked(int itemId, WorldPoint location, boolean telegrab, int tick)
	{
		onOtherClick(false, tick);
		clicks.add(new Click(itemId, location, telegrab));
		log.debug("Tick {}: taking item {} at {}, telegrab: {}", tick, itemId, location, telegrab);
	}

	/** Records that an inventory item was used on the bag. */
	void onUsedOnBag(int itemId, int tick)
	{
		onOtherClick(true, tick);
		clicks.add(new Click(itemId, null, false));
	}

	/**
	 * Records any other click, which may replace what the player was doing.
	 *
	 * @param onInterface whether it was on an interface, such as a side panel tab, instead of in the game world
	 */
	void onOtherClick(boolean onInterface, int tick)
	{
		for (Click click : clicks)
		{
			// Interface clicks don't stop the player taking an item, but they can close the deposit menu.
			if (onInterface && click.groundLocation != null)
			{
				continue;
			}
			click.expireAfter(tick);
		}
	}

	/** Records that an inventory item was eaten, dropped, equipped or similar, so it isn't being deposited. */
	void onInventoryItemClicked(int itemId)
	{
		clicks.removeIf(click -> click.groundLocation == null && click.itemId == itemId);
	}

	/** Checks whether an item that left the ground is one the player was taking. */
	void onItemDespawned(int itemId, int quantity, WorldPoint location, WorldPoint playerLocation)
	{
		if (count(previousInventory, ItemID.LOOTING_BAG_OPEN) == 0)
		{
			return;
		}

		for (Iterator<Click> iterator = clicks.iterator(); iterator.hasNext(); )
		{
			final Click click = iterator.next();
			if (click.itemId == itemId
				&& location.equals(click.groundLocation)
				&& (click.telegrab || location.distanceTo(playerLocation) <= MAX_TAKE_DISTANCE))
			{
				iterator.remove();
				expireRepeatedClicks(click);
				pickups.add(new Pickup(itemId, quantity, count(previousInventory, itemId)));
				log.debug("Took {} of item {} from {}", quantity, itemId, location);
				return;
			}
		}
	}

	/** Updates the bag after an item container has changed. */
	void onContainerChanged(int containerId, ItemContainer container)
	{
		lootingBag.onContainerChanged(containerId, container);
		if (containerId == InventoryID.LOOTING_BAG)
		{
			bagUpdated = true;
		}
	}

	/** Records that the game said the bag was emptied. */
	void onBagEmptied()
	{
		lootingBag.setEmpty();
		bagUpdated = true;
	}

	/** Adds what went into the bag to its contents. Must be called every tick to keep up with the inventory. */
	void onGameTick(ItemContainer inventoryContainer, int tick)
	{
		final Item[] inventory = inventoryContainer == null ? new Item[0] : inventoryContainer.getItems();
		if (bagUpdated)
		{
			pickups.clear();
		}
		addPickups(inventory);
		addDeposits(inventory);
		bagUpdated = false;
		lastTick = tick;
		clicks.removeIf(click -> tick >= click.expiryTick);
		previousInventory = inventory.clone();
	}

	/** Forgets everything, including the bag's contents, for example because another account may log in. */
	void reset()
	{
		lootingBag.forget();
		clicks.clear();
		pickups.clear();
		previousInventory = new Item[0];
		bagUpdated = false;
	}

	/**
	 * Expires other clicks on the same item and tile soon. They may be for a second identical item, but if they were
	 * only repeated clicks, they would later match an item that someone else takes.
	 */
	private void expireRepeatedClicks(Click taken)
	{
		for (Click click : clicks)
		{
			if (click.itemId == taken.itemId && taken.groundLocation.equals(click.groundLocation))
			{
				click.expireAfter(lastTick + 1);
			}
		}
	}

	private void addPickups(Item[] inventory)
	{
		for (Iterator<Pickup> iterator = pickups.iterator(); iterator.hasNext(); )
		{
			final Pickup pickup = iterator.next();
			// Checked every tick, because the item could be equipped or used the tick after it arrives.
			pickup.reachedInventory = Math.max(pickup.reachedInventory,
				count(inventory, pickup.itemId) - pickup.inventoryCountBefore);
			if (pickup.ticksWaited++ < INVENTORY_DELAY_TICKS)
			{
				continue;
			}
			iterator.remove();

			log.debug("{} of {} of item {} reached the inventory",
				pickup.reachedInventory, pickup.quantity, pickup.itemId);
			lootingBag.addItem(pickup.itemId, pickup.quantity - pickup.reachedInventory);
		}
	}

	private void addDeposits(Item[] inventory)
	{
		for (Iterator<Click> iterator = clicks.iterator(); iterator.hasNext(); )
		{
			final Click click = iterator.next();
			if (click.groundLocation != null)
			{
				continue;
			}

			// Waits for the item to leave, because the game may first ask how many to deposit.
			final int deposited = count(previousInventory, click.itemId) - count(inventory, click.itemId);
			if (deposited > 0)
			{
				iterator.remove();
				// If the game has just sent the contents, they already include this.
				if (!bagUpdated)
				{
					lootingBag.addItem(click.itemId, deposited);
				}
			}
		}
	}

	private static int count(Item[] items, int itemId)
	{
		int count = 0;
		for (Item item : items)
		{
			if (item.getId() == itemId)
			{
				count += item.getQuantity();
			}
		}
		return count;
	}
}
