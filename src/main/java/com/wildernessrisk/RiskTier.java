package com.wildernessrisk;

import java.awt.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.runelite.api.gameval.SpriteID;

/**
 * Risk tiers, each shown with one of the Deadman Mode "bank key" skulls.
 * The skull grows more elaborate as the tier goes up.
 */
@Getter
@AllArgsConstructor
enum RiskTier
{
	TIER_1(SpriteID.HeadiconsPkInterface.DEADMAN_BANK_KEYS_1, new Color(0xC8C8C8)),
	TIER_2(SpriteID.HeadiconsPkInterface.DEADMAN_BANK_KEYS_2, new Color(0x4CD137)),
	TIER_3(SpriteID.HeadiconsPkInterface.DEADMAN_BANK_KEYS_3, new Color(0xFFD32A)),
	TIER_4(SpriteID.HeadiconsPkInterface.DEADMAN_BANK_KEYS_4, new Color(0xFF9F1A)),
	TIER_5(SpriteID.HeadiconsPkInterface.DEADMAN_BANK_KEYS_5, new Color(0xFF3838));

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
