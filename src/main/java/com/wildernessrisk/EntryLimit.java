package com.wildernessrisk;

import javax.annotation.Nullable;
import net.runelite.client.util.QuantityFormatter;

/** Decides whether the player is risking too much to enter the Wilderness. */
final class EntryLimit
{
	private EntryLimit()
	{
	}

	/**
	 * Returns the message that says why entry is blocked, or null if it is allowed.
	 *
	 * @param result what a death in the Wilderness would cost
	 * @param limit the highest risk that is allowed, in gp
	 * @param pricesLoaded whether GE prices are available; if not, the risk in the result is too low
	 */
	@Nullable
	static String getBlockMessage(RiskCalculator.Result result, long limit, boolean pricesLoaded)
	{
		if (!pricesLoaded)
		{
			return result.isAnythingAtRisk()
				? "Wilderness Risk: entry blocked. Item prices haven't loaded, so risk is unknown."
				: null;
		}

		final long risk = result.getRisk();
		if (risk <= limit)
		{
			return null;
		}

		String riskText = QuantityFormatter.quantityToStackSize(risk);
		String limitText = QuantityFormatter.quantityToStackSize(limit);
		if (riskText.equals(limitText))
		{
			// "Risking 1M, limit is 1M" would look like a mistake.
			riskText = QuantityFormatter.formatNumber(risk);
			limitText = QuantityFormatter.formatNumber(limit);
		}
		return "Wilderness Risk: entry blocked. Risking " + riskText + ", limit is " + limitText + ".";
	}
}
