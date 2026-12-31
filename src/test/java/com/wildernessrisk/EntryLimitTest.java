package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class EntryLimitTest
{
	private static final String UNKNOWN_RISK_MESSAGE =
		"Wilderness Risk: entry blocked. Item prices haven't loaded, so risk is unknown.";

	private static RiskCalculator.Result resultWithRisk(long risk)
	{
		return calculate(risk, 1, 0);
	}

	private static RiskCalculator.Result calculate(long price, int quantity, int keepCount)
	{
		final List<RiskCalculator.Entry> items =
			Collections.singletonList(new RiskCalculator.Entry("Item", quantity, 0, price, 0, false));
		return RiskCalculator.calculate(items, Collections.emptyList(), keepCount);
	}

	@Test
	public void saysRiskAndLimit()
	{
		assertEquals("Wilderness Risk: entry blocked. Risking 3.2M, limit is 1M.",
			EntryLimit.getBlockMessage(resultWithRisk(3_200_000), 1_000_000, true));
	}

	@Test
	public void allowsRiskUpToTheLimit()
	{
		assertNull(EntryLimit.getBlockMessage(resultWithRisk(1_000_000), 1_000_000, true));
		assertNull(EntryLimit.getBlockMessage(resultWithRisk(0), 0, true));
	}

	@Test
	public void showsExactAmountsThatWouldRoundToTheSameText()
	{
		assertEquals("Wilderness Risk: entry blocked. Risking 1,000,001, limit is 1,000,000.",
			EntryLimit.getBlockMessage(resultWithRisk(1_000_001), 1_000_000, true));
	}

	@Test
	public void limitOfZeroBlocksAnyRisk()
	{
		assertEquals("Wilderness Risk: entry blocked. Risking 1, limit is 0.",
			EntryLimit.getBlockMessage(resultWithRisk(1), 0, true));
	}

	@Test
	public void unloadedPricesBlockWhenSomethingWouldBeLost()
	{
		assertEquals(UNKNOWN_RISK_MESSAGE, EntryLimit.getBlockMessage(calculate(0, 4, 3), 1_000_000, false));
	}

	@Test
	public void unloadedPricesAllowWhenEverythingIsKept()
	{
		assertNull(EntryLimit.getBlockMessage(calculate(0, 3, 3), 1_000_000, false));
	}
}
