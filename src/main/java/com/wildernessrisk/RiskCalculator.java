package com.wildernessrisk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import lombok.Value;
import lombok.With;

/**
 * Works out what is kept and what is lost on a Wilderness death.
 * <p>
 * The game keeps the items with the highest Grand Exchange value, using the repair cost for
 * items that break and the item's own value for others that have no GE price. It picks one
 * unit at a time, so a stack can contribute at most one unit per kept slot. Everything not
 * kept is counted towards risk using its GE value plus what it costs to repair.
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
		@With
		int quantity;
		/** Value per unit from {@link KeepValues}; ranks items that don't break and have no GE price. */
		long value;
		/** GE value per unit, or 0 if it has none. */
		long gePrice;
		/** Coins to repair one unit if it isn't kept, or 0 if it doesn't break. */
		long repairCost;
		/** Whether the item is gone for good if it isn't kept, instead of breaking. */
		boolean destroyed;

		/** Value per unit that the game ranks items by when choosing which to keep. */
		long getKeepValue()
		{
			if (repairCost > 0)
			{
				// The GE price is that of the ornament kit, if it has one.
				return repairCost + gePrice;
			}
			return gePrice > 0 ? gePrice : value;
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
		/** The part of the risk that is repair costs. */
		long repairCost;
		List<Entry> kept;
		/** Names of the items that would be destroyed. */
		List<String> destroyed;
		/** Whether a death would cost anything. Doesn't depend on prices, so it is right even if they haven't loaded. */
		boolean anythingAtRisk;
	}

	/** Returns how many items are kept on death. High risk worlds keep none, whatever the skull or prayer. */
	static int keptItemCount(boolean skulled, boolean protectItem, boolean highRiskWorld)
	{
		if (highRiskWorld)
		{
			return 0;
		}

		int kept = skulled ? 0 : 3;
		if (protectItem)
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
		long repairCost = 0;
		for (Entry item : alwaysLost)
		{
			total += item.getGePrice() * item.getQuantity();
			repairCost += item.getRepairCost() * item.getQuantity();
		}

		long carriedCount = 0;
		List<String> destroyed = new ArrayList<>();
		List<Entry> units = new ArrayList<>();
		for (Entry item : items)
		{
			if (item.getQuantity() <= 0)
			{
				continue;
			}
			carriedCount += item.getQuantity();
			total += item.getGePrice() * item.getQuantity();
			repairCost += item.getRepairCost() * item.getQuantity();
			if (item.isDestroyed())
			{
				destroyed.add(item.getName());
			}

			int candidates = Math.min(item.getQuantity(), keepCount);
			for (int i = 0; i < candidates; i++)
			{
				units.add(item.withQuantity(1));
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
			repairCost -= e.getRepairCost();
			if (e.isDestroyed())
			{
				// Removes one copy of the name, so a second identical item is still listed.
				destroyed.remove(e.getName());
			}
		}

		final long risk = total - keptValue + repairCost;
		final boolean anythingAtRisk = !alwaysLost.isEmpty() || carriedCount > keepCount;
		return new Result(total, risk, repairCost, Collections.unmodifiableList(kept),
			Collections.unmodifiableList(destroyed), anythingAtRisk);
	}
}
