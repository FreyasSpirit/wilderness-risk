package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Before;
import org.junit.Test;

public class RunePouchTest
{
	private static final int DEATH_RUNE_TYPE = 7;
	private static final int BLOOD_RUNE_TYPE = 8;

	private final Client client = mock(Client.class);

	@Before
	public void setUp()
	{
		EnumComposition runeItemIds = mock(EnumComposition.class);
		when(runeItemIds.getIntValue(DEATH_RUNE_TYPE)).thenReturn(ItemID.DEATHRUNE);
		when(runeItemIds.getIntValue(BLOOD_RUNE_TYPE)).thenReturn(ItemID.BLOODRUNE);
		when(client.getEnum(EnumID.RUNEPOUCH_RUNE)).thenReturn(runeItemIds);
	}

	private void setSlot(int typeVarbit, int type, int quantityVarbit, int quantity)
	{
		when(client.getVarbitValue(typeVarbit)).thenReturn(type);
		when(client.getVarbitValue(quantityVarbit)).thenReturn(quantity);
	}

	@Test
	public void recognisesEveryRunePouch()
	{
		assertTrue(RunePouch.isRunePouch(ItemID.BH_RUNE_POUCH));
		assertTrue(RunePouch.isRunePouch(ItemID.BH_RUNE_POUCH_TROUVER));
		assertTrue(RunePouch.isRunePouch(ItemID.DIVINE_RUNE_POUCH));
		assertTrue(RunePouch.isRunePouch(ItemID.DIVINE_RUNE_POUCH_TROUVER));
		assertFalse(RunePouch.isRunePouch(ItemID.DEATHRUNE));
	}

	@Test
	public void emptyPouchHasNoRunes()
	{
		assertEquals(Collections.emptyList(), RunePouch.getRunes(client));
	}

	@Test
	public void readsFirstAndLastSlots()
	{
		setSlot(VarbitID.RUNE_POUCH_TYPE_1, DEATH_RUNE_TYPE, VarbitID.RUNE_POUCH_QUANTITY_1, 16_000);
		setSlot(VarbitID.RUNE_POUCH_TYPE_6, BLOOD_RUNE_TYPE, VarbitID.RUNE_POUCH_QUANTITY_6, 5);

		assertEquals(
			Arrays.asList(new Item(ItemID.DEATHRUNE, 16_000), new Item(ItemID.BLOODRUNE, 5)),
			RunePouch.getRunes(client));
	}

	@Test
	public void skipsSlotWithTypeButNoQuantity()
	{
		setSlot(VarbitID.RUNE_POUCH_TYPE_1, DEATH_RUNE_TYPE, VarbitID.RUNE_POUCH_QUANTITY_1, 0);

		assertEquals(Collections.emptyList(), RunePouch.getRunes(client));
	}
}
