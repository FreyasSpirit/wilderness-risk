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
		description = "GP risk at which each coloured Deadman skull is shown. Below the grey threshold the brown skull is shown.",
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
		description = "Show which items you would keep on death in the tooltip shown when hovering the skull",
		position = 4
	)
	default boolean showKeptItems()
	{
		return true;
	}

	@ConfigItem(
		keyName = "tier2Threshold",
		name = "Grey skull",
		description = "Risk at which the grey (tier 2) Deadman skull is shown",
		section = thresholdSection,
		position = 11
	)
	default int tier2Threshold()
	{
		return 100_000;
	}

	@ConfigItem(
		keyName = "tier3Threshold",
		name = "Green skull",
		description = "Risk at which the green (tier 3) Deadman skull is shown",
		section = thresholdSection,
		position = 12
	)
	default int tier3Threshold()
	{
		return 500_000;
	}

	@ConfigItem(
		keyName = "tier4Threshold",
		name = "Blue skull",
		description = "Risk at which the blue (tier 4) Deadman skull is shown",
		section = thresholdSection,
		position = 13
	)
	default int tier4Threshold()
	{
		return 1_000_000;
	}

	@ConfigItem(
		keyName = "tier5Threshold",
		name = "Red skull",
		description = "Risk at which the red (tier 5) Deadman skull is shown",
		section = thresholdSection,
		position = 14
	)
	default int tier5Threshold()
	{
		return 10_000_000;
	}
}
