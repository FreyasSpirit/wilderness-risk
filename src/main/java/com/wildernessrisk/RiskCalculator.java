package com.wildernessrisk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import lombok.Value;

/**
 * Works out what is kept and what is lost on a Wilderness death.
 * <p>
 * The game keeps the items with the highest Grand Exchange value, using the alchemy value
 * for items that have no GE price. It picks one unit at a time, so a stack can contribute
 * at most one unit per kept slot. Everything not kept is counted towards risk using its
 * GE value plus what it costs to repair.
 */
final class RiskCalculator
{
	private RiskCalculator()
	{
	}

	@Value
	static class Entry
	{
		String name;
		int quantity;
		/** High alchemy value per unit; ranks items that have no GE price. */
		long alchemyPrice;
		/** GE value per unit, or 0 if it has none. */
		long gePrice;
		/** Coins to repair one unit if it isn't kept, or 0 if it doesn't break. */
		long repairCost;

		/** Value per unit that the game ranks items by when choosing which to keep. */
		long getKeepValue()
		{
			return gePrice > 0 ? gePrice : alchemyPrice;
		}

		/** What losing one unit costs the player. */
		long getLossValue()
		{
			return gePrice + repairCost;
		}
	}

	@Value
	static class Result
	{
		/** GE value of everything carried. Leaves out repair costs, so the risk can be higher than this. */
		long totalValue;
		long risk;
		List<Entry> kept;
	}

	static int keptItemCount(boolean skulled, boolean protectItem, boolean highRiskWorld)
	{
		int kept = skulled ? 0 : 3;
		if (protectItem && !highRiskWorld)
		{
			kept++;
		}
		return kept;
	}

	/**
	 * Splits the carried items into kept and lost.
	 *
	 * @param items items that can be kept, in inventory order
	 * @param alwaysLost items that are lost even if a kept slot is free, such as runes in a pouch
	 * @param keepCount how many items are kept
	 */
	static Result calculate(List<Entry> items, List<Entry> alwaysLost, int keepCount)
	{
		long total = 0;
		long risk = 0;
		for (Entry item : alwaysLost)
		{
			total += item.getGePrice() * item.getQuantity();
			risk += item.getLossValue() * item.getQuantity();
		}

		List<Entry> units = new ArrayList<>();
		for (Entry item : items)
		{
			if (item.getQuantity() <= 0)
			{
				continue;
			}
			total += item.getGePrice() * item.getQuantity();
			risk += item.getLossValue() * item.getQuantity();

			int candidates = Math.min(item.getQuantity(), keepCount);
			for (int i = 0; i < candidates; i++)
			{
				units.add(new Entry(item.getName(), 1, item.getAlchemyPrice(), item.getGePrice(),
					item.getRepairCost()));
			}
		}

		// The sort is stable, so items of equal value stay in inventory order, as in the game.
		units.sort(Comparator.comparingLong(Entry::getKeepValue).reversed());

		List<Entry> kept = units.size() > keepCount
			? new ArrayList<>(units.subList(0, keepCount))
			: units;

		for (Entry e : kept)
		{
			risk -= e.getLossValue();
		}

		return new Result(total, risk, Collections.unmodifiableList(kept));
	}
}
