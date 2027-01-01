package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

/** The kept items in these tests match the game's Items Kept on Death window on 1 January 2027. */
public class KeepValuesTest
{
	private static final RiskCalculator.Entry RING = tradeable("Berserker ring (i)", 3_317_604);
	private static final RiskCalculator.Entry TOME = tradeable("Tome of Fire (empty)", 1_166_493);
	private static final RiskCalculator.Entry BATTLEAXE = tradeable("Dragon battleaxe", 120_825);
	private static final RiskCalculator.Entry AXE = tradeable("Dragon axe", 71_377);
	private static final RiskCalculator.Entry SCIMITAR = tradeable("Dragon scimitar", 59_900);
	private static final RiskCalculator.Entry DRAGON_DEFENDER =
		breakable("Dragon defender", ItemID.DRAGON_PARRYINGDAGGER, 68_007);
	private static final RiskCalculator.Entry RUNE_DEFENDER =
		breakable("Rune defender", ItemID.RUNE_PARRYINGDAGGER, 65_004);
	private static final RiskCalculator.Entry TORSO =
		breakable("Fighter torso", ItemID.BARBASSAULT_PENANCE_FIGHTER_TORSO, 65_006);
	private static final RiskCalculator.Entry GLOVES =
		untradeable("Barrows gloves", ItemID.HUNDRED_GAUNTLETS_LEVEL_10, 100_000);
	private static final RiskCalculator.Entry CAPE = untradeable("Firemaking cape", ItemID.SKILLCAPE_FIREMAKING, 99_000);
	private static final RiskCalculator.Entry STAFF = untradeable("Iban's staff (u)", ItemID.IBANSTAFF_UPGRADED, 85_000);
	private static final RiskCalculator.Entry GRACEFUL_LEGS = untradeable("Graceful legs", ItemID.GRACEFUL_LEGS, 60);
	private static final RiskCalculator.Entry GRACEFUL_HOOD = untradeable("Graceful hood", ItemID.GRACEFUL_HOOD, 35);

	private static RiskCalculator.Entry tradeable(String name, long gePrice)
	{
		return new RiskCalculator.Entry(name, 1, 1, gePrice, 0, false);
	}

	private static RiskCalculator.Entry untradeable(String name, int itemId, long value)
	{
		return new RiskCalculator.Entry(name, 1, KeepValues.withoutGePrice(itemId, value), 0, 0, false);
	}

	private static RiskCalculator.Entry breakable(String name, int itemId, long value)
	{
		return new RiskCalculator.Entry(name, 1, KeepValues.withoutGePrice(itemId, value), 0,
			RepairCosts.forItem(itemId).getCost(1, id -> 0), false);
	}

	private static List<String> kept(int keepCount, RiskCalculator.Entry... items)
	{
		return RiskCalculator.calculate(Arrays.asList(items), Collections.emptyList(), keepCount).getKept().stream()
			.map(RiskCalculator.Entry::getName)
			.collect(Collectors.toList());
	}

	@Test
	public void dragonDefenderIsKeptOverScimitarAndGloves()
	{
		assertEquals(Arrays.asList("Berserker ring (i)", "Dragon defender", "Barrows gloves"),
			kept(3, SCIMITAR, DRAGON_DEFENDER, GLOVES, RING));
		assertEquals(Arrays.asList("Berserker ring (i)", "Dragon defender", "Barrows gloves", "Dragon scimitar"),
			kept(4, SCIMITAR, DRAGON_DEFENDER, GLOVES, RING));
	}

	@Test
	public void dragonDefenderRanksBetweenSeedAndCrystalBow()
	{
		assertEquals(Arrays.asList("Berserker ring (i)", "Tome of Fire (empty)", "Dragon defender"),
			kept(3, tradeable("Dragonfruit tree seed", 151_240), DRAGON_DEFENDER, TOME, RING));
		assertEquals(Arrays.asList("Berserker ring (i)", "Tome of Fire (empty)", "Crystal bow"),
			kept(3, RING, TOME, DRAGON_DEFENDER, tradeable("Crystal bow", 334_784)));
	}

	@Test
	public void runeDefenderRanksBelowItsValue()
	{
		assertEquals(Arrays.asList("Fighter torso", "Firemaking cape", "Pink snelm"),
			kept(3, TORSO, RUNE_DEFENDER, CAPE, tradeable("Pink snelm", 60_790)));
	}

	@Test
	public void fighterTorsoIsKeptOverDragonBattleaxe()
	{
		// The order comes from the game's list, which puts the most valuable item first.
		assertEquals(Arrays.asList("Fighter torso", "Dragon battleaxe"),
			kept(2, BATTLEAXE, AXE, TORSO, RUNE_DEFENDER));
	}

	@Test
	public void untradeablesAreKeptOverDragonAxe()
	{
		assertEquals(Arrays.asList("Firemaking cape", "Iban's staff (u)", "Barrows gloves"),
			kept(3, GLOVES, STAFF, AXE, CAPE));
	}

	@Test
	public void barrowsGlovesRankBelowIbansStaff()
	{
		assertEquals(Arrays.asList("Dragon battleaxe", "Firemaking cape", "Iban's staff (u)"),
			kept(3, GLOVES, STAFF, CAPE, BATTLEAXE));
		assertEquals(Arrays.asList("Berserker ring (i)", "Tome of Fire (empty)", "Dragon battleaxe"),
			kept(3, RING, TOME, BATTLEAXE, CAPE, STAFF, GLOVES));
	}

	@Test
	public void gracefulRanksBetweenRuneLongswordAndDragonAxe()
	{
		assertEquals(Arrays.asList("Berserker ring (i)", "Tome of Fire (empty)", "Dragon axe"),
			kept(3, GRACEFUL_LEGS, GRACEFUL_HOOD, AXE, RING, TOME));
		assertEquals(Arrays.asList("Berserker ring (i)", "Tome of Fire (empty)", "Graceful legs"),
			kept(3, GRACEFUL_LEGS, GRACEFUL_HOOD, tradeable("Rune longsword", 18_452), RING, TOME));
	}

	@Test
	public void gracefulHasNoGePriceInAnyColour()
	{
		assertFalse(KeepValues.hasGePrice(ItemID.GRACEFUL_LEGS));
		assertFalse(KeepValues.hasGePrice(ItemID.GRACEFUL_LEGS_WORN));
		assertFalse(KeepValues.hasGePrice(ItemID.ZEAH_GRACEFUL_HOOD_ARCEUUS));
		assertFalse(KeepValues.hasGePrice(ItemID.ZEAH_GRACEFUL_BOOTS_KOUREND_WORN));
		assertFalse(KeepValues.hasGePrice(ItemID.GRACEFUL_CAPE_SKILLCAPECOLOUR));
	}

	@Test
	public void itemsThatDropSomethingTradeableHaveAGePrice()
	{
		// The ornament kit on trailblazer graceful is dropped to the killer.
		assertTrue(KeepValues.hasGePrice(ItemID.GRACEFUL_HOOD_TRAILBLAZER));
		assertTrue(KeepValues.hasGePrice(ItemID.NZONE_BERZERKER_RING));
		assertTrue(KeepValues.hasGePrice(ItemID.DRAGON_AXE));
	}
}
