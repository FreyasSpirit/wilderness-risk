package com.wildernessrisk;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Risk tiers, each shown with one of the coloured Deadman Mode wealth skulls.
 * <p>
 * The sprite IDs have no names in {@code net.runelite.api.gameval.SpriteID}, so they are
 * listed here directly. Each skull has a coin stack beside it that grows with the tier:
 * brown (6316), grey (6333), green (6334), blue (6335), red (6336). Checked against the
 * game cache; note the gameval DEADMAN_BANK_KEYS_N names are in reverse order, so don't
 * switch back to those without checking.
 */
@Getter
@AllArgsConstructor
enum RiskTier
{
	TIER_1(6316, new Color(0xB07A5A)), // brown
	TIER_2(6333, new Color(0xC8C8C8)), // grey
	TIER_3(6334, new Color(0x4CD137)), // green
	TIER_4(6335, new Color(0x4A90E2)), // blue
	TIER_5(6336, new Color(0xFF3838)); // red

	private final int spriteId;
	private final Color color;

	static RiskTier forRisk(long risk, WildernessRiskConfig config)
	{
		if (risk >= config.tier5Threshold())
		{
			return TIER_5;
		}
		if (risk >= config.tier4Threshold())
		{
			return TIER_4;
		}
		if (risk >= config.tier3Threshold())
		{
			return TIER_3;
		}
		if (risk >= config.tier2Threshold())
		{
			return TIER_2;
		}
		return TIER_1;
	}
}
