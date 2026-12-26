package com.wildernessrisk;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntToLongFunction;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.gameval.ItemID;

/**
 * Coins it costs to repair untradeable items after dying to another player.
 * <p>
 * The client has no data for this, so the costs are copied from the OSRS Wiki's "(broken)" page and the
 * item groups from the 17 June 2026 game update, both as of 26 December 2026.
 */
final class RepairCosts
{
	/** The last Wilderness level at which every untradeable item breaks instead of being destroyed or mangled. */
	static final int LAST_BREAKING_LEVEL = 20;
	/** Cost to repair any locked item that was mangled by a death above {@link #LAST_BREAKING_LEVEL}. */
	static final long MANGLED_REPAIR_COST = 500_000;

	private static final int NO_ITEM = -1;
	private static final Map<Integer, Repair> REPAIRS = new HashMap<>();

	private enum Protection
	{
		/** Breaks at any Wilderness level. */
		BREAKS,
		/** Breaks up to {@link #LAST_BREAKING_LEVEL}, destroyed above it. */
		UNLOCKED,
		/** Has a Trouver parchment: breaks up to {@link #LAST_BREAKING_LEVEL}, mangled above it. */
		LOCKED
	}

	/** What happens to one item when its owner dies to another player. */
	@Value
	static class Repair
	{
		long coins;
		Protection protection;
		/** Item whose GE price is added to the repair cost, or NO_ITEM. */
		int surchargeItemId;
		/** Ornament kit that is lost when the item breaks, or NO_ITEM. */
		int ornamentKitId;

		boolean isLocked()
		{
			return protection == Protection.LOCKED;
		}

		/** Returns whether an unprotected death at this Wilderness level destroys the item. */
		boolean isDestroyedAt(int wildernessLevel)
		{
			return protection == Protection.UNLOCKED && wildernessLevel > LAST_BREAKING_LEVEL;
		}

		/**
		 * Returns the repair cost after a death at this Wilderness level. A destroyed item can't be repaired, but its
		 * repair cost is still used as its value because it has no GE price.
		 */
		long getCost(int wildernessLevel, IntToLongFunction gePrices)
		{
			if (isLocked() && wildernessLevel > LAST_BREAKING_LEVEL)
			{
				return MANGLED_REPAIR_COST;
			}
			return coins + priceOf(surchargeItemId, gePrices);
		}

		/** Returns the GE price of the item's ornament kit, or 0 if it has none. */
		long getOrnamentKitPrice(IntToLongFunction gePrices)
		{
			return priceOf(ornamentKitId, gePrices);
		}

		private static long priceOf(int itemId, IntToLongFunction gePrices)
		{
			return itemId == NO_ITEM ? 0 : gePrices.applyAsLong(itemId);
		}
	}

	static
	{
		// Items that break at any level. Their (l) versions predate the June 2026 update, can no longer be made, and
		// behave like the normal item.
		addBreaking(150_000,
			ItemID.TZHAAR_CAPE_FIRE, ItemID.TZHAAR_CAPE_FIRE_TROUVER,
			ItemID.SKILLCAPE_MAX_FIRECAPE, ItemID.SKILLCAPE_MAX_FIRECAPE_TROUVER);
		addBreaking(96_000,
			ItemID.MA2_SARADOMIN_CAPE, ItemID.MA2_SARADOMIN_CAPE_TROUVER,
			ItemID.MA2_GUTHIX_CAPE, ItemID.MA2_GUTHIX_CAPE_TROUVER,
			ItemID.MA2_ZAMORAK_CAPE, ItemID.MA2_ZAMORAK_CAPE_TROUVER,
			ItemID.MA2_ZAROS_CAPE, ItemID.MA2_ZAROS_CAPE_TROUVER, ItemID.MA2_ZAROS_CAPE_DARKER);
		addBreaking(99_000,
			ItemID.SKILLCAPE_MAX_SARADOMIN2, ItemID.SKILLCAPE_MAX_SARADOMIN2_TROUVER,
			ItemID.SKILLCAPE_MAX_GUTHIX2, ItemID.SKILLCAPE_MAX_GUTHIX2_TROUVER,
			ItemID.SKILLCAPE_MAX_ZAMORAK2, ItemID.SKILLCAPE_MAX_ZAMORAK2_TROUVER,
			ItemID.SKILLCAPE_MAX_ZAROS);
		addBreaking(240_000,
			ItemID.AVAS_ASSEMBLER, ItemID.AVAS_ASSEMBLER_TROUVER,
			ItemID.AVAS_ASSEMBLER_MASORI, ItemID.AVAS_ASSEMBLER_MASORI_TROUVER,
			ItemID.SKILLCAPE_MAX_ASSEMBLER, ItemID.SKILLCAPE_MAX_ASSEMBLER_TROUVER,
			ItemID.SKILLCAPE_MAX_ASSEMBLER_MASORI, ItemID.SKILLCAPE_MAX_ASSEMBLER_MASORI_TROUVER);

		addBreaking(1_000, ItemID.BRONZE_PARRYINGDAGGER, ItemID.BRONZE_PARRYINGDAGGER_TROUVER);
		addBreaking(2_000, ItemID.IRON_PARRYINGDAGGER, ItemID.IRON_PARRYINGDAGGER_TROUVER);
		addBreaking(2_500, ItemID.STEEL_PARRYINGDAGGER, ItemID.STEEL_PARRYINGDAGGER_TROUVER);
		addBreaking(5_000, ItemID.BLACK_PARRYINGDAGGER, ItemID.BLACK_PARRYINGDAGGER_TROUVER);
		addBreaking(15_000, ItemID.MITHRIL_PARRYINGDAGGER, ItemID.MITHRIL_PARRYINGDAGGER_TROUVER);
		addBreaking(25_000, ItemID.ADAMANT_PARRYINGDAGGER, ItemID.ADAMANT_PARRYINGDAGGER_TROUVER);
		addBreaking(35_000, ItemID.RUNE_PARRYINGDAGGER, ItemID.RUNE_PARRYINGDAGGER_TROUVER);
		addBreakingWithKit(35_000, ItemID.RD_ORNAMENT_KIT,
			ItemID.RUNE_PARRYINGDAGGER_T, ItemID.RUNE_PARRYINGDAGGER_T_TROUVER);
		addBreaking(240_000, ItemID.DRAGON_PARRYINGDAGGER, ItemID.DRAGON_PARRYINGDAGGER_TROUVER);
		addBreakingWithKit(240_000, ItemID.DD_ORNAMENT_KIT,
			ItemID.DRAGON_PARRYINGDAGGER_T, ItemID.DRAGON_PARRYINGDAGGER_T_TROUVER);
		addBreaking(600_000,
			ItemID.INFERNAL_DEFENDER, ItemID.INFERNAL_DEFENDER_TROUVER,
			ItemID.INFERNAL_DEFENDER_GHOMMAL_5, ItemID.INFERNAL_DEFENDER_GHOMMAL_5_TROUVER,
			ItemID.INFERNAL_DEFENDER_GHOMMAL_6, ItemID.INFERNAL_DEFENDER_GHOMMAL_6_TROUVER);

		addBreaking(10_500, ItemID.BARRONITE_MACE, ItemID.BARRONITE_MACE_TROUVER);
		addBreaking(20_000,
			ItemID.PEST_VOID_KNIGHT_MACE, ItemID.PEST_VOID_KNIGHT_MACE_TROUVER,
			ItemID.BARBASSAULT_PENANCE_RANGER_LEGS, ItemID.BARBASSAULT_PENANCE_RANGER_LEGS_TROUVER);
		addBreaking(45_000,
			ItemID.BARBASSAULT_PENANCE_FIGHTER_HAT, ItemID.BARBASSAULT_PENANCE_FIGHTER_HAT_TROUVER,
			ItemID.BARBASSAULT_PENANCE_RANGER_HAT, ItemID.BARBASSAULT_PENANCE_RANGER_HAT_TROUVER,
			ItemID.BARBASSAULT_PENANCE_HEALER_HAT, ItemID.BARBASSAULT_PENANCE_HEALER_HAT_TROUVER);
		addBreaking(40_005,
			ItemID.BARBASSAULT_PENANCE_RUNNER_HAT, ItemID.BARBASSAULT_PENANCE_RUNNER_HAT_TROUVER);
		addBreaking(25_000,
			ItemID.CASTLEWARS_SARADOMIN_HALO, ItemID.CASTLEWARS_SARADOMIN_HALO_TROUVER,
			ItemID.CASTLEWARS_ZAMORAK_HALO, ItemID.CASTLEWARS_ZAMORAK_HALO_TROUVER,
			ItemID.CASTLEWARS_GUTHIX_HALO, ItemID.CASTLEWARS_GUTHIX_HALO_TROUVER,
			ItemID.ARMADYL_HALO, ItemID.ARMADYL_HALO_TROUVER,
			ItemID.BANDOS_HALO, ItemID.BANDOS_HALO_TROUVER,
			ItemID.SEREN_HALO, ItemID.SEREN_HALO_TROUVER,
			ItemID.ZAROS_HALO, ItemID.ZAROS_HALO_TROUVER,
			ItemID.BRASSICA_HALO, ItemID.BRASSICA_HALO_TROUVER);
		// Gold, magic and ranged decorative armour. The cheaper red and white tiers don't break.
		addBreaking(5_000,
			ItemID.CASTLEWARS_SWORD_3, ItemID.CASTLEWARS_SWORD_3_TROUVER,
			ItemID.CASTLEWARS_ARMOUR_BODY_3, ItemID.CASTLEWARS_ARMOUR_BODY_3_TROUVER,
			ItemID.CASTLEWARS_ARMOUR_LEGS_3, ItemID.CASTLEWARS_ARMOUR_LEGS_3_TROUVER,
			ItemID.CASTLEWARS_ARMOUR_SKIRT_3, ItemID.CASTLEWARS_ARMOUR_SKIRT_3_TROUVER,
			ItemID.CASTLEWARS_MED_HELM_3, ItemID.CASTLEWARS_MED_HELM_3_TROUVER,
			ItemID.CASTLEWARS_FULL_HELM_3, ItemID.CASTLEWARS_FULL_HELM_3_TROUVER,
			ItemID.CASTLEWARS_SHIELD_3, ItemID.CASTLEWARS_SHIELD_3_TROUVER,
			ItemID.CASTLEWARS_BOOTS_3, ItemID.CASTLEWARS_BOOTS_3_TROUVER,
			ItemID.CASTLEWARS_MAGE_TOP, ItemID.CASTLEWARS_MAGE_TOP_TROUVER,
			ItemID.CASTLEWARS_MAGE_LEGS, ItemID.CASTLEWARS_MAGE_LEGS_TROUVER,
			ItemID.CASTLEWARS_MAGE_HAT, ItemID.CASTLEWARS_MAGE_HAT_TROUVER,
			ItemID.CASTLEWARS_RANGE_TOP, ItemID.CASTLEWARS_RANGE_TOP_TROUVER,
			ItemID.CASTLEWARS_RANGE_LEGS, ItemID.CASTLEWARS_RANGE_LEGS_TROUVER,
			ItemID.CASTLEWARS_RANGE_QUIVER, ItemID.CASTLEWARS_RANGE_QUIVER_TROUVER);

		// Items that are destroyed above level 20 unless they are locked.
		addLockable(225_000, ItemID.INFERNAL_CAPE, ItemID.INFERNAL_CAPE_TROUVER);
		addLockable(225_000, ItemID.SKILLCAPE_MAX_INFERNALCAPE, ItemID.SKILLCAPE_MAX_INFERNALCAPE_TROUVER);
		addLockable(270_000, ItemID.DIZANAS_QUIVER_UNCHARGED, ItemID.DIZANAS_QUIVER_UNCHARGED_TROUVER);
		addLockable(270_000, ItemID.DIZANAS_QUIVER_CHARGED, ItemID.DIZANAS_QUIVER_CHARGED_TROUVER);
		addLockable(400_000, ItemID.DIZANAS_QUIVER_INFINITE, ItemID.DIZANAS_QUIVER_INFINITE_TROUVER);
		addLockable(400_000, ItemID.SKILLCAPE_MAX_DIZANAS, ItemID.SKILLCAPE_MAX_DIZANAS_TROUVER);
		addLockable(150_000,
			ItemID.BARBASSAULT_PENANCE_FIGHTER_TORSO, ItemID.BARBASSAULT_PENANCE_FIGHTER_TORSO_TROUVER);
		addLockable(150_000,
			ItemID.BH_BARBASSAULT_PENANCE_FIGHTER_TORSO_CORRUPTED,
			ItemID.BH_BARBASSAULT_PENANCE_FIGHTER_TORSO_CORRUPTED_TROUVER);

		addVoid(160_000, ItemID.GAME_PEST_MELEE_HELM, ItemID.GAME_PEST_MELEE_HELM_TROUVER,
			ItemID.LEAGUE_3_VOID_MELEE_HELM, ItemID.LEAGUE_3_VOID_MELEE_HELM_TROUVER);
		addVoid(160_000, ItemID.GAME_PEST_MAGE_HELM, ItemID.GAME_PEST_MAGE_HELM_TROUVER,
			ItemID.LEAGUE_3_VOID_MAGE_HELM, ItemID.LEAGUE_3_VOID_MAGE_HELM_TROUVER);
		addVoid(160_000, ItemID.GAME_PEST_ARCHER_HELM, ItemID.GAME_PEST_ARCHER_HELM_TROUVER,
			ItemID.LEAGUE_3_VOID_RANGE_HELM, ItemID.LEAGUE_3_VOID_RANGE_HELM_TROUVER);
		addVoid(180_000, ItemID.PEST_VOID_KNIGHT_TOP, ItemID.PEST_VOID_KNIGHT_TOP_TROUVER,
			ItemID.LEAGUE_3_VOID_KNIGHT_TOP, ItemID.LEAGUE_3_VOID_KNIGHT_TOP_TROUVER);
		addVoid(180_000, ItemID.PEST_VOID_KNIGHT_ROBES, ItemID.PEST_VOID_KNIGHT_ROBES_TROUVER,
			ItemID.LEAGUE_3_VOID_KNIGHT_ROBES, ItemID.LEAGUE_3_VOID_KNIGHT_ROBES_TROUVER);
		addVoid(250_000, ItemID.ELITE_VOID_KNIGHT_TOP, ItemID.ELITE_VOID_KNIGHT_TOP_TROUVER,
			ItemID.LEAGUE_3_VOID_KNIGHT_TOP_ELITE, ItemID.LEAGUE_3_VOID_KNIGHT_TOP_ELITE_TROUVER);
		addVoid(250_000, ItemID.ELITE_VOID_KNIGHT_ROBES, ItemID.ELITE_VOID_KNIGHT_ROBES_TROUVER,
			ItemID.LEAGUE_3_VOID_KNIGHT_ROBES_ELITE, ItemID.LEAGUE_3_VOID_KNIGHT_ROBES_ELITE_TROUVER);
		addVoid(120_000, ItemID.PEST_VOID_KNIGHT_GLOVES, ItemID.PEST_VOID_KNIGHT_GLOVES_TROUVER,
			ItemID.LEAGUE_3_VOID_KNIGHT_GLOVES, ItemID.LEAGUE_3_VOID_KNIGHT_GLOVES_TROUVER);

		addSceptre(ItemID.ANCIENT_SCEPTRE, ItemID.ANCIENT_SCEPTRE_TROUVER);
		addSceptre(ItemID.ANCIENT_SCEPTRE_BLOOD, ItemID.ANCIENT_SCEPTRE_BLOOD_TROUVER);
		addSceptre(ItemID.ANCIENT_SCEPTRE_ICE, ItemID.ANCIENT_SCEPTRE_ICE_TROUVER);
		addSceptre(ItemID.ANCIENT_SCEPTRE_SMOKE, ItemID.ANCIENT_SCEPTRE_SMOKE_TROUVER);
		addSceptre(ItemID.ANCIENT_SCEPTRE_SHADOW, ItemID.ANCIENT_SCEPTRE_SHADOW_TROUVER);
	}

	private RepairCosts()
	{
	}

	/** Returns the repair details for an item, or null if it doesn't need repairing after a death. */
	@Nullable
	static Repair forItem(int itemId)
	{
		return REPAIRS.get(itemId);
	}

	private static void addBreaking(long coins, int... itemIds)
	{
		addBreakingWithKit(coins, NO_ITEM, itemIds);
	}

	private static void addBreakingWithKit(long coins, int ornamentKitId, int... itemIds)
	{
		for (int itemId : itemIds)
		{
			add(itemId, new Repair(coins, Protection.BREAKS, NO_ITEM, ornamentKitId));
		}
	}

	private static void addLockable(long coins, int unlockedId, int lockedId)
	{
		addLockable(coins, NO_ITEM, NO_ITEM, unlockedId, lockedId);
	}

	private static void addVoid(long coins, int unlockedId, int lockedId, int ornamentedId, int lockedOrnamentedId)
	{
		addLockable(coins, unlockedId, lockedId);
		addLockable(coins, NO_ITEM, ItemID.LEAGUE_3_VOID_KIT, ornamentedId, lockedOrnamentedId);
	}

	/** Sceptres cost a fixed amount plus the current price of the ancient staff they are made from. */
	private static void addSceptre(int unlockedId, int lockedId)
	{
		addLockable(200_000, ItemID.STAFF_OF_ZAROS, NO_ITEM, unlockedId, lockedId);
	}

	private static void addLockable(long coins, int surchargeItemId, int ornamentKitId, int unlockedId, int lockedId)
	{
		add(unlockedId, new Repair(coins, Protection.UNLOCKED, surchargeItemId, ornamentKitId));
		add(lockedId, new Repair(coins, Protection.LOCKED, surchargeItemId, ornamentKitId));
	}

	private static void add(int itemId, Repair repair)
	{
		if (REPAIRS.put(itemId, repair) != null)
		{
			throw new IllegalStateException("Item " + itemId + " has more than one repair cost");
		}
	}
}
