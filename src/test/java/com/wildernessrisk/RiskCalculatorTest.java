package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class RiskCalculatorTest
{
	private static RiskCalculator.Entry item(String name, int qty, long store, long ge)
	{
		return new RiskCalculator.Entry(name, qty, store, ge);
	}

	@Test
	public void keptCount()
	{
		assertEquals(3, RiskCalculator.keptItemCount(false, false, false));
		assertEquals(4, RiskCalculator.keptItemCount(false, true, false));
		assertEquals(0, RiskCalculator.keptItemCount(true, false, false));
		assertEquals(1, RiskCalculator.keptItemCount(true, true, false));
		assertEquals(0, RiskCalculator.keptItemCount(true, true, true));
	}

	@Test
	public void skulledLosesEverything()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Whip", 1, 120_001, 1_500_000),
			item("Coins", 50_000, 1, 1));
		RiskCalculator.Result r = RiskCalculator.calculate(items, 0);
		assertEquals(1_550_000, r.getRisk());
		assertEquals(0, r.getKept().size());
	}

	@Test
	public void keptChosenByStoreValueNotGe()
	{
		// Bow has the higher GE price but lower store value, so the shield is kept instead.
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Bow", 1, 100, 5_000_000),
			item("Shield", 1, 50_000, 100_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, 1);
		assertEquals("Shield", r.getKept().get(0).getName());
		assertEquals(5_000_000, r.getRisk());
	}

	@Test
	public void stackKeepsOneUnitPerSlot()
	{
		List<RiskCalculator.Entry> items = Arrays.asList(
			item("Dragon dart", 1000, 5_000, 2_000),
			item("Rune scimitar", 1, 25_600, 15_000));
		RiskCalculator.Result r = RiskCalculator.calculate(items, 3);
		// 3 darts kept (store 5000 each) — scimitar is higher so it's kept first, plus 2 darts.
		assertEquals(3, r.getKept().size());
		assertEquals("Rune scimitar", r.getKept().get(0).getName());
		assertEquals(998 * 2_000, r.getRisk());
	}
}
