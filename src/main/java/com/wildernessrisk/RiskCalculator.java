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
 * GE value.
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
		/** GE value per unit, or 0 if it has none; what the risk is measured in. */
		long gePrice;

		/** Value per unit that the game ranks items by when choosing which to keep. */
		long getKeepValue()
		{
			return gePrice > 0 ? gePrice : alchemyPrice;
		}
	}

	@Value
	static class Result
	{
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
		for (Entry item : alwaysLost)
		{
			total += item.getGePrice() * item.getQuantity();
		}

		List<Entry> units = new ArrayList<>();
		for (Entry item : items)
		{
			if (item.getQuantity() <= 0)
			{
				continue;
			}
			total += item.getGePrice() * item.getQuantity();

			int candidates = Math.min(item.getQuantity(), keepCount);
			for (int i = 0; i < candidates; i++)
			{
				units.add(new Entry(item.getName(), 1, item.getAlchemyPrice(), item.getGePrice()));
			}
		}

		// The sort is stable, so items of equal value stay in inventory order, as in the game.
		units.sort(Comparator.comparingLong(Entry::getKeepValue).reversed());

		List<Entry> kept = units.size() > keepCount
			? new ArrayList<>(units.subList(0, keepCount))
			: units;

		long keptValue = 0;
		for (Entry e : kept)
		{
			keptValue += e.getGePrice();
		}

		return new Result(total, total - keptValue, Collections.unmodifiableList(kept));
	}
}
