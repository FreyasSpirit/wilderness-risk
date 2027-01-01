package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class RiskCalculatorTest
{
	private static final List<RiskCalculator.Entry> NOTHING = Collections.emptyList();

	private static RiskCalculator.Entry item(String name, int qty, long value, long ge)
	{
		return new RiskCalculator.Entry(name, qty, value, ge, 0, false);
	}

	private static RiskCalculator.Entry breakable(String name, long value, long ge, long repairCost)
	{
		return new RiskCalculator.Entry(name, 1, value, ge, repairCost, false);
	}

	private static RiskCalculator.Entry destroyable(String name, long value)
	{
		return new RiskCalculator.Entry(name, 1, value, 0, 225_000, true);
	}

	@Test
	public void keptCount()
	{
		assertEquals(3, RiskCalculator.keptItemCount(false, false, false));
		assertEquals(4, RiskCalculator.keptItemCount(false, true, false));
		assertEquals(0, RiskCalculator.keptItemCount(true, false, false));
		assertEquals(1, RiskCalculator.keptItemCount(true, true, false));
	}

	@Test
	public void nothingIsKeptOnHighRiskWorlds()
	{
		assertEquals(0, RiskCalculator.keptItemCount(false, false, true));
		assertEquals(0, RiskCalculator.keptItemCount(false, true, true));
		assertEquals(0, RiskCalculator.keptItemCount(true, false, true));
		assertEquals(0, RiskCalculator.keptItemCount(true, true, true));
	}

	@Test
	public void skulledLosesEverything()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Whip", 1, 120_001, 1_500_000),
			item("Coins", 50_000, 1, 1));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 0);
		assertEquals(1_550_000, r.getRisk());
		assertEquals(0, r.getKept().size());
	}

	@Test
	public void keptChosenByGePriceNotValue()
	{
		// The shield has the higher value, but the bow's GE price is what counts.
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Bow", 1, 100, 5_000_000),
			item("Shield", 1, 50_000, 100_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 1);
		assertEquals("Bow", r.getKept().get(0).getName());
		assertEquals(100_000, r.getRisk());
	}

	@Test
	public void itemWithoutGePriceIsRankedByValue()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Shield", 1, 50_000, 40_000),
			item("Untradeable cape", 1, 60_000, 0));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 1);
		assertEquals("Untradeable cape", r.getKept().get(0).getName());
		assertEquals(40_000, r.getRisk());
	}

	@Test
	public void equalValuesAreKeptInInventoryOrder()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("First", 1, 10, 1_000),
			item("Second", 1, 20, 1_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 1);
		assertEquals("First", r.getKept().get(0).getName());
	}

	@Test
	public void alwaysLostItemsAreNeverKept()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(item("Shield", 1, 50_000, 100));
		List<RiskCalculator.Entry> runes = Arrays.asList(item("Blood rune", 1_000, 240, 300));
		// Two kept slots are free and the rune is worth more than the shield, but it is still lost.
		RiskCalculator.Result r = RiskCalculator.calculate(items, runes, 3);
		assertEquals(1, r.getKept().size());
		assertEquals("Shield", r.getKept().get(0).getName());
		assertEquals(300_000, r.getRisk());
		assertEquals(300_100, r.getTotalValue());
	}

	@Test
	public void repairCostCountsAsRiskButNotCarriedValue()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			breakable("Fire cape", 60_000, 0, 150_000),
			breakable("Dragon defender (t)", 40_000, 1_000_000, 240_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 0);
		assertEquals(1_390_000, r.getRisk());
		assertEquals(390_000, r.getRepairCost());
		assertEquals(1_000_000, r.getTotalValue());
	}

	@Test
	public void keptItemNeedsNoRepair()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(breakable("Fire cape", 60_000, 0, 150_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 1);
		assertEquals(0, r.getRisk());
		assertEquals(0, r.getRepairCost());
	}

	@Test
	public void itemThatBreaksIsRankedByRepairCost()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Rune item", 1, 50_000, 70_000),
			breakable("Fire cape", 65_007, 0, 150_000),
			breakable("Rune defender", 65_004, 0, 35_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 1);
		assertEquals("Fire cape", r.getKept().get(0).getName());
		assertEquals(105_000, r.getRisk());

		r = RiskCalculator.calculate(items, NOTHING, 2);
		assertEquals("Rune item", r.getKept().get(1).getName());
		assertEquals(35_000, r.getRisk());
	}

	@Test
	public void ornamentKitAddsToRepairCostWhenRanking()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Rune item", 1, 50_000, 70_000),
			breakable("Rune defender (t)", 65_004, 40_000, 35_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 1);
		assertEquals("Rune defender (t)", r.getKept().get(0).getName());
	}

	@Test
	public void lockedItemIsRepairedWithoutUsingAKeptSlot()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(item("Whip", 1, 72_000, 1_500_000));
		List<RiskCalculator.Entry> locked = Arrays.asList(breakable("Infernal cape (l)", 60_000, 0, 500_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, locked, 1);
		assertEquals("Whip", r.getKept().get(0).getName());
		assertEquals(500_000, r.getRisk());
		assertEquals(500_000, r.getRepairCost());
	}

	@Test
	public void destroyedListsOnlyItemsThatAreNotKept()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			destroyable("Infernal cape", 60_000),
			destroyable("Fighter torso", 50_000),
			destroyable("Infernal cape", 60_000),
			breakable("Fire cape", 40_000, 0, 150_000));
		assertEquals(
			Arrays.asList("Infernal cape", "Fighter torso", "Infernal cape"),
			RiskCalculator.calculate(items, NOTHING, 0).getDestroyed());
		assertEquals(
			Arrays.asList("Fighter torso", "Infernal cape"),
			RiskCalculator.calculate(items, NOTHING, 1).getDestroyed());
	}

	@Test
	public void stackKeepsOneUnitPerSlot()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Dragon dart", 1000, 5_000, 2_000),
			item("Rune scimitar", 1, 25_600, 15_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, NOTHING, 3);
		// The scimitar is worth more so it's kept first, plus 2 darts.
		assertEquals(3, r.getKept().size());
		assertEquals("Rune scimitar", r.getKept().get(0).getName());
		assertEquals(998 * 2_000, r.getRisk());
	}
}
