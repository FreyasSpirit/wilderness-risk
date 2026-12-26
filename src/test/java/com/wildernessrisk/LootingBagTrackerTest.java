package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import org.junit.Before;
import org.junit.Test;

public class LootingBagTrackerTest
{
	private static final Item OPEN_BAG = new Item(ItemID.LOOTING_BAG_OPEN, 1);
	private static final Item CLOSED_BAG = new Item(ItemID.LOOTING_BAG, 1);
	private static final Item TEN_COINS = new Item(ItemID.COINS, 10);
	private static final WorldPoint TILE = new WorldPoint(3100, 3600, 0);
	private static final WorldPoint FAR_TILE = new WorldPoint(3105, 3600, 0);

	private final LootingBag lootingBag = new LootingBag();
	private final LootingBagTracker tracker = new LootingBagTracker(lootingBag);
	private int tick;

	private static ItemContainer containerOf(Item... items)
	{
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenReturn(items);
		return container;
	}

	private void nextTick(Item... inventory)
	{
		tick++;
		tracker.onGameTick(containerOf(inventory), tick);
	}

	@Before
	public void checkEmptyBag()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf());
		nextTick(OPEN_BAG);
	}

	@Test
	public void takenItemThatSkipsTheInventoryIsInTheBag()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(TEN_COINS), lootingBag.getItems());
		assertTrue(lootingBag.isEstimated());
	}

	@Test
	public void takenItemThatReachesTheInventoryIsNotInTheBag()
	{
		tracker.onTakeClicked(ItemID.SHARK, TILE, false, tick);
		tracker.onItemDespawned(ItemID.SHARK, 1, TILE, TILE);
		nextTick(OPEN_BAG);
		// The inventory may only update a tick later.
		nextTick(OPEN_BAG, new Item(ItemID.SHARK, 1));

		assertEquals(Collections.emptyList(), lootingBag.getItems());
		assertFalse(lootingBag.isEstimated());
	}

	@Test
	public void clickingTheNextItemEarlyStillCountsBoth()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onTakeClicked(ItemID.BLOODRUNE, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		tracker.onItemDespawned(ItemID.BLOODRUNE, 5, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Arrays.asList(TEN_COINS, new Item(ItemID.BLOODRUNE, 5)), lootingBag.getItems());
	}

	@Test
	public void ignoresItemsThePlayerDidNotTake()
	{
		// Never clicked.
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		// Clicked, but someone else took it while the player was still walking there.
		tracker.onTakeClicked(ItemID.BLOODRUNE, TILE, false, tick);
		tracker.onItemDespawned(ItemID.BLOODRUNE, 5, TILE, FAR_TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void clickIsForgottenAfterThePlayerDoesSomethingElse()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onOtherClick(false, tick);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void interfaceClicksDoNotStopTakingAnItem()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onOtherClick(true, tick);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(TEN_COINS), lootingBag.getItems());
	}

	@Test
	public void interfaceClickCancelsAnUnfinishedDeposit()
	{
		Item sharks = new Item(ItemID.SHARK, 1);
		nextTick(OPEN_BAG, sharks, sharks);
		tracker.onUsedOnBag(ItemID.SHARK, tick);
		tracker.onOtherClick(true, tick);
		nextTick(OPEN_BAG, sharks, sharks);
		nextTick(OPEN_BAG, sharks, sharks);
		// Eaten, not deposited.
		nextTick(OPEN_BAG, sharks);

		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void telegrabWorksFromADistance()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, true, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, FAR_TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(TEN_COINS), lootingBag.getItems());
	}

	@Test
	public void telegrabStillCountsAfterClickingElsewhereDuringTheCast()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, true, tick);
		tracker.onOtherClick(false, tick);
		for (int i = 0; i < 5; i++)
		{
			nextTick(OPEN_BAG);
		}
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, FAR_TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(TEN_COINS), lootingBag.getItems());
	}

	@Test
	public void closedBagTakesNothing()
	{
		nextTick(CLOSED_BAG);
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(CLOSED_BAG);
		nextTick(CLOSED_BAG);

		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void depositCountsWhatLeavesTheInventoryAfterTheQuantityMenu()
	{
		nextTick(CLOSED_BAG, new Item(ItemID.BLOODRUNE, 100));
		tracker.onUsedOnBag(ItemID.BLOODRUNE, tick);
		nextTick(CLOSED_BAG, new Item(ItemID.BLOODRUNE, 100));
		nextTick(CLOSED_BAG, new Item(ItemID.BLOODRUNE, 100));
		nextTick(CLOSED_BAG, new Item(ItemID.BLOODRUNE, 95));
		// Later losses aren't deposits.
		nextTick(CLOSED_BAG, new Item(ItemID.BLOODRUNE, 50));

		assertEquals(Collections.singletonList(new Item(ItemID.BLOODRUNE, 5)), lootingBag.getItems());
	}

	@Test
	public void contentsSentByTheGameReplaceTheEstimate()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(TEN_COINS));
		tracker.onBagUpdated();
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(TEN_COINS), lootingBag.getItems());
		assertFalse(lootingBag.isEstimated());
	}

	@Test
	public void depositAlreadyInTheSentContentsIsNotAddedAgain()
	{
		Item bloodRunes = new Item(ItemID.BLOODRUNE, 500);
		nextTick(OPEN_BAG, bloodRunes);
		tracker.onUsedOnBag(ItemID.BLOODRUNE, tick);
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(bloodRunes));
		tracker.onBagUpdated();
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(bloodRunes), lootingBag.getItems());
	}

	@Test
	public void itemDroppedAfterCancellingADepositIsNotInTheBag()
	{
		nextTick(OPEN_BAG, new Item(ItemID.BLOODRUNE, 1_000));
		tracker.onUsedOnBag(ItemID.BLOODRUNE, tick);
		nextTick(OPEN_BAG, new Item(ItemID.BLOODRUNE, 1_000));
		tracker.onInventoryItemClicked(ItemID.BLOODRUNE);
		nextTick(OPEN_BAG);

		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void itemEquippedRightAfterReachingTheInventoryIsNotInTheBag()
	{
		tracker.onTakeClicked(ItemID.ABYSSAL_WHIP, TILE, false, tick);
		tracker.onItemDespawned(ItemID.ABYSSAL_WHIP, 1, TILE, TILE);
		nextTick(OPEN_BAG, new Item(ItemID.ABYSSAL_WHIP, 1));
		nextTick(OPEN_BAG);

		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void repeatedClickDoesNotCountSomeoneElsesPickupLater()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		for (int i = 0; i < 5; i++)
		{
			nextTick(OPEN_BAG);
		}
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Collections.singletonList(TEN_COINS), lootingBag.getItems());
	}

	@Test
	public void twoIdenticalItemsTakenQuicklyBothCount()
	{
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertEquals(Arrays.asList(TEN_COINS, TEN_COINS), lootingBag.getItems());
	}

	@Test
	public void unknownBagStaysUnknown()
	{
		lootingBag.forget();
		tracker.onTakeClicked(ItemID.COINS, TILE, false, tick);
		tracker.onItemDespawned(ItemID.COINS, 10, TILE, TILE);
		nextTick(OPEN_BAG);
		nextTick(OPEN_BAG);

		assertFalse(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}
}
