package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Collections;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class LootingBagTest
{
	private static final Item EMPTY_SLOT = new Item(-1, 0);
	private static final Item BLOOD_RUNES = new Item(ItemID.BLOODRUNE, 500);

	private final LootingBag lootingBag = new LootingBag();

	private static ItemContainer containerOf(Item... items)
	{
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenReturn(items);
		return container;
	}

	@Test
	public void recognisesOpenAndClosedBags()
	{
		assertTrue(LootingBag.isLootingBag(ItemID.LOOTING_BAG));
		assertTrue(LootingBag.isLootingBag(ItemID.LOOTING_BAG_OPEN));
		assertFalse(LootingBag.isLootingBag(ItemID.BLOODRUNE));
	}

	@Test
	public void contentsAreUnknownUntilTheGameSendsThem()
	{
		assertFalse(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void remembersContentsWithoutEmptySlots()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(EMPTY_SLOT, BLOOD_RUNES));

		assertTrue(lootingBag.isKnown());
		assertEquals(Collections.singletonList(BLOOD_RUNES), lootingBag.getItems());
	}

	@Test
	public void emptyBagIsKnown()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(EMPTY_SLOT));

		assertTrue(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void keepsContentsWhileEitherBagIsCarried()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(BLOOD_RUNES));
		lootingBag.onContainerChanged(InventoryID.INV, containerOf(new Item(ItemID.LOOTING_BAG, 1)));
		lootingBag.onContainerChanged(InventoryID.INV, containerOf(new Item(ItemID.LOOTING_BAG_OPEN, 1)));
		lootingBag.onContainerChanged(InventoryID.WORN, containerOf(EMPTY_SLOT));

		assertEquals(Collections.singletonList(BLOOD_RUNES), lootingBag.getItems());
	}

	@Test
	public void forgetsContentsWhenBagLeavesInventory()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(BLOOD_RUNES));
		lootingBag.onContainerChanged(InventoryID.INV, containerOf(EMPTY_SLOT));

		assertFalse(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}
}
