package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class KeepValuesTest
{
	// The kept items in these tests match the game's Items Kept on Death window.
	private static final List<RiskCalculator.Entry> MELEE_GEAR = Arrays.asList(
		entry("Dragon scimitar", ItemID.DRAGON_SCIMITAR, 100_000, 59_300, 0),
		entry("Dragon defender", ItemID.DRAGON_PARRYINGDAGGER, 68_007, 0, 240_000),
		entry("Barrows gloves", ItemID.HUNDRED_GAUNTLETS_LEVEL_10, 100_000, 0, 0),
		entry("Berserker ring (i)", ItemID.NZONE_BERZERKER_RING, 10_000, 3_390_000, 0));

	private static RiskCalculator.Entry entry(String name, int itemId, long value, long gePrice, long repairCost)
	{
		return new RiskCalculator.Entry(name, 1, KeepValues.withoutGePrice(itemId, value * 6 / 10), gePrice,
			repairCost, false);
	}

	private static List<String> keptNames(RiskCalculator.Result result)
	{
		return result.getKept().stream().map(RiskCalculator.Entry::getName).collect(Collectors.toList());
	}

	@Test
	public void dragonDefenderIsKeptOverDragonScimitar()
	{
		RiskCalculator.Result r = RiskCalculator.calculate(MELEE_GEAR, Collections.emptyList(), 3);
		assertEquals(Arrays.asList("Berserker ring (i)", "Dragon defender", "Barrows gloves"), keptNames(r));
		assertEquals(59_300, r.getRisk());
		assertEquals(0, r.getRepairCost());
	}

	@Test
	public void protectItemAlsoKeepsTheScimitar()
	{
		RiskCalculator.Result r = RiskCalculator.calculate(MELEE_GEAR, Collections.emptyList(), 4);
		assertEquals(
			Arrays.asList("Berserker ring (i)", "Dragon defender", "Barrows gloves", "Dragon scimitar"),
			keptNames(r));
		assertEquals(0, r.getRisk());
	}

	@Test
	public void dragonDefenderIsKeptOverDragonBattleaxe()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			entry("Dragon axe", ItemID.DRAGON_AXE, 55_000, 74_000, 0),
			entry("Dragon battleaxe", ItemID.DRAGON_BATTLEAXE, 200_000, 120_000, 0),
			entry("Dragon defender", ItemID.DRAGON_PARRYINGDAGGER, 68_007, 0, 240_000),
			entry("Tome of fire (empty)", ItemID.TOME_OF_FIRE_UNCHARGED, 0, 1_180_000, 0),
			entry("Berserker ring (i)", ItemID.NZONE_BERZERKER_RING, 10_000, 3_330_000, 0));
		RiskCalculator.Result r = RiskCalculator.calculate(items, Collections.emptyList(), 3);
		assertEquals(Arrays.asList("Berserker ring (i)", "Tome of fire (empty)", "Dragon defender"), keptNames(r));
		assertEquals(194_000, r.getRisk());
	}

	@Test
	public void otherItemsUseTheirAlchemyValue()
	{
		assertEquals(60_000, KeepValues.withoutGePrice(ItemID.HUNDRED_GAUNTLETS_LEVEL_10, 60_000));
	}
}
