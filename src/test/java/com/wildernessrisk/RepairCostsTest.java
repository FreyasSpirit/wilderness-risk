package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.function.IntToLongFunction;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class RepairCostsTest
{
	private static final int LEVEL_20 = 20;
	private static final int LEVEL_21 = 21;
	private static final long STAFF_PRICE = 63_000;
	private static final long KIT_PRICE = 1_000_000;

	private static final IntToLongFunction PRICES = itemId ->
	{
		switch (itemId)
		{
			case ItemID.STAFF_OF_ZAROS:
				return STAFF_PRICE;
			case ItemID.LEAGUE_3_VOID_KIT:
			case ItemID.DD_ORNAMENT_KIT:
				return KIT_PRICE;
			default:
				throw new AssertionError("Unexpected price lookup for item " + itemId);
		}
	};

	private static long cost(int itemId, int wildernessLevel)
	{
		return RepairCosts.forItem(itemId).getCost(wildernessLevel, PRICES);
	}

	@Test
	public void breakableItemCostsTheSameAtAnyLevel()
	{
		assertEquals(150_000, cost(ItemID.TZHAAR_CAPE_FIRE, LEVEL_20));
		assertEquals(150_000, cost(ItemID.TZHAAR_CAPE_FIRE, LEVEL_21));
		assertFalse(RepairCosts.forItem(ItemID.TZHAAR_CAPE_FIRE).isDestroyedAt(LEVEL_21));
	}

	@Test
	public void discontinuedLockedItemActsLikeTheNormalItem()
	{
		assertEquals(
			RepairCosts.forItem(ItemID.TZHAAR_CAPE_FIRE),
			RepairCosts.forItem(ItemID.TZHAAR_CAPE_FIRE_TROUVER));
	}

	@Test
	public void unlockedItemIsDestroyedOnlyAboveLevel20()
	{
		RepairCosts.Repair infernalCape = RepairCosts.forItem(ItemID.INFERNAL_CAPE);
		assertFalse(infernalCape.isLocked());
		assertFalse(infernalCape.isDestroyedAt(LEVEL_20));
		assertTrue(infernalCape.isDestroyedAt(LEVEL_21));
		assertEquals(225_000, infernalCape.getCost(LEVEL_21, PRICES));
	}

	@Test
	public void lockedItemIsMangledOnlyAboveLevel20()
	{
		RepairCosts.Repair infernalCape = RepairCosts.forItem(ItemID.INFERNAL_CAPE_TROUVER);
		assertTrue(infernalCape.isLocked());
		assertFalse(infernalCape.isDestroyedAt(LEVEL_21));
		assertEquals(225_000, infernalCape.getCost(LEVEL_20, PRICES));
		assertEquals(500_000, infernalCape.getCost(LEVEL_21, PRICES));
	}

	@Test
	public void sceptreAddsStaffPriceExceptWhenMangled()
	{
		assertEquals(200_000 + STAFF_PRICE, cost(ItemID.ANCIENT_SCEPTRE_BLOOD, LEVEL_20));
		assertEquals(200_000 + STAFF_PRICE, cost(ItemID.ANCIENT_SCEPTRE_BLOOD_TROUVER, LEVEL_20));
		assertEquals(500_000, cost(ItemID.ANCIENT_SCEPTRE_BLOOD_TROUVER, LEVEL_21));
	}

	@Test
	public void ornamentKitIsPricedSeparately()
	{
		assertEquals(250_000, cost(ItemID.LEAGUE_3_VOID_KNIGHT_TOP_ELITE, LEVEL_20));
		assertEquals(KIT_PRICE,
			RepairCosts.forItem(ItemID.LEAGUE_3_VOID_KNIGHT_TOP_ELITE).getOrnamentKitPrice(PRICES));
		assertEquals(KIT_PRICE, RepairCosts.forItem(ItemID.DRAGON_PARRYINGDAGGER_T).getOrnamentKitPrice(PRICES));
		assertEquals(0, RepairCosts.forItem(ItemID.DRAGON_PARRYINGDAGGER).getOrnamentKitPrice(PRICES));
	}

	@Test
	public void itemThatDoesNotBreakHasNoRepair()
	{
		assertNull(RepairCosts.forItem(ItemID.ABYSSAL_WHIP));
		assertNull(RepairCosts.forItem(ItemID.CASTLEWARS_SWORD));
	}
}
