package com.wildernessrisk;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(WildernessRiskConfig.GROUP)
public interface WildernessRiskConfig extends Config
{
	String GROUP = "wildernessrisk";

	@ConfigSection(
		name = "Skull thresholds",
		description = "GP risk at which each Deadman skull is shown. Below the tier 2 threshold the tier 1 skull is shown.",
		position = 10
	)
	String thresholdSection = "thresholds";

	@ConfigItem(
		keyName = "showOnPvpWorlds",
		name = "Show on PvP worlds",
		description = "Also show your risk anywhere on PvP worlds, not just in the Wilderness",
		position = 1
	)
	default boolean showOnPvpWorlds()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showWithClue",
		name = "Always show with a clue",
		description = "Show your risk anywhere, even outside the Wilderness, while a clue scroll is in your inventory",
		position = 2
	)
	default boolean showWithClue()
	{
		return false;
	}

	@ConfigItem(
		keyName = "assumeSkulled",
		name = "Always assume skulled",
		description = "Calculate risk as if you were skulled (no items kept, except with Protect Item)",
		position = 3
	)
	default boolean assumeSkulled()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showKeptItems",
		name = "List kept items in tooltip",
		description = "Show which items you would keep on death in the infobox tooltip",
		position = 4
	)
	default boolean showKeptItems()
	{
		return true;
	}

	@ConfigItem(
		keyName = "tier2Threshold",
		name = "Tier 2 skull",
		description = "Risk at which the 2-key Deadman skull is shown",
		section = thresholdSection,
		position = 11
	)
	default int tier2Threshold()
	{
		return 100_000;
	}

	@ConfigItem(
		keyName = "tier3Threshold",
		name = "Tier 3 skull",
		description = "Risk at which the 3-key Deadman skull is shown",
		section = thresholdSection,
		position = 12
	)
	default int tier3Threshold()
	{
		return 1_000_000;
	}

	@ConfigItem(
		keyName = "tier4Threshold",
		name = "Tier 4 skull",
		description = "Risk at which the 4-key Deadman skull is shown",
		section = thresholdSection,
		position = 13
	)
	default int tier4Threshold()
	{
		return 10_000_000;
	}

	@ConfigItem(
		keyName = "tier5Threshold",
		name = "Tier 5 skull",
		description = "Risk at which the 5-key Deadman skull is shown",
		section = thresholdSection,
		position = 14
	)
	default int tier5Threshold()
	{
		return 50_000_000;
	}
}
