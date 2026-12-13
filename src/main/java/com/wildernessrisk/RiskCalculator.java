package com.wildernessrisk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import lombok.Value;

/**
 * Works out what is kept and what is lost on a Wilderness death.
 * <p>
 * The game picks kept items by their store (alchemy base) value, one unit at a time,
 * so a stack can contribute at most one unit per kept slot. Everything not kept is
 * counted towards risk using its Grand Exchange value.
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
		/** Store value per unit; decides which items are kept. */
		long storePrice;
		/** GE value per unit; what the risk is measured in. */
		long gePrice;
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

	static Result calculate(List<Entry> items, int keepCount)
	{
		long total = 0;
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
				units.add(new Entry(item.getName(), 1, item.getStorePrice(), item.getGePrice()));
			}
		}

		units.sort(Comparator.comparingLong(Entry::getStorePrice)
			.thenComparingLong(Entry::getGePrice)
			.reversed());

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
