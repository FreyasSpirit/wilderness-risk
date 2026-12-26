package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Collections;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import org.junit.Test;

public class LootingBagTest
{
	private static final Item EMPTY_SLOT = new Item(-1, 0);
	private static final Item BLOOD_RUNES = new Item(ItemID.BLOODRUNE, 500);

	private final LootingBag lootingBag = new LootingBag();
	private final Client client = mock(Client.class);

	private static ItemContainer containerOf(Item... items)
	{
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenReturn(items);
		return container;
	}

	private void openBagWindow(String totalText)
	{
		Widget total = mock(Widget.class);
		when(total.getText()).thenReturn(totalText);
		when(client.getWidget(InterfaceID.WildernessLootingbag.TOTAL)).thenReturn(total);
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
	public void emptyBagIsKnownWithoutAContainer()
	{
		openBagWindow("Value: -");
		lootingBag.checkForEmptyBag(client);
		lootingBag.checkForEmptyBag(client);

		assertTrue(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void staysUnknownWhileWindowIsClosedOrShowsAValue()
	{
		lootingBag.checkForEmptyBag(client);
		assertFalse(lootingBag.isKnown());

		openBagWindow("Value: 150,000 coins");
		lootingBag.checkForEmptyBag(client);
		assertFalse(lootingBag.isKnown());
	}

	@Test
	public void emptyTextIsIgnoredWhileTheWindowLoads()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(BLOOD_RUNES));
		openBagWindow("Value: -");
		lootingBag.checkForEmptyBag(client);
		openBagWindow("Value: 150,000 coins");
		lootingBag.checkForEmptyBag(client);

		assertEquals(Collections.singletonList(BLOOD_RUNES), lootingBag.getItems());
	}

	@Test
	public void emptiedBagIsKnownToBeEmptyWhenChecked()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(BLOOD_RUNES));
		openBagWindow("Value: -");
		lootingBag.checkForEmptyBag(client);
		lootingBag.checkForEmptyBag(client);

		assertTrue(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void itemAddedWhileTheEmptyWindowIsOpenIsKept()
	{
		openBagWindow("Value: -");
		lootingBag.checkForEmptyBag(client);
		lootingBag.checkForEmptyBag(client);
		lootingBag.addItem(ItemID.BLOODRUNE, 500);
		lootingBag.checkForEmptyBag(client);

		assertEquals(Collections.singletonList(BLOOD_RUNES), lootingBag.getItems());
	}

	@Test
	public void emptyingAllContainersEmptiesTheBag()
	{
		lootingBag.onContainerChanged(InventoryID.LOOTING_BAG, containerOf(BLOOD_RUNES));
		lootingBag.setEmpty();

		assertTrue(LootingBag.isEmptiedMessage("You empty all of your containers into the bank."));
		assertFalse(LootingBag.isEmptiedMessage("You have nothing to empty."));
		assertTrue(lootingBag.isKnown());
		assertEquals(Collections.emptyList(), lootingBag.getItems());
	}

	@Test
	public void recognisesClicksThatBankTheContents()
	{
		int inventory = InterfaceID.Bankside.ITEMS;
		assertTrue(LootingBag.isBankingClick(InterfaceID.Bankside.LOOTINGBAG_BANKALL, "Deposit loot", -1));
		assertTrue(LootingBag.isBankingClick(InterfaceID.Bankside.LOOTINGBAG_ITEMS, "Deposit-1", ItemID.BLOODRUNE));
		assertTrue(LootingBag.isBankingClick(InterfaceID.BankDepositbox.DEPOSIT_LOOTINGBAG, "Deposit", -1));
		assertTrue(LootingBag.isBankingClick(inventory, "Empty", ItemID.LOOTING_BAG_OPEN));
		assertFalse(LootingBag.isBankingClick(inventory, "View", ItemID.LOOTING_BAG_OPEN));
		assertFalse(LootingBag.isBankingClick(inventory, "Empty", ItemID.BUCKET_WATER));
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
