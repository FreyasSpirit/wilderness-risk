package com.wildernessrisk;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

/** Reads the player's Wilderness level from the text the game shows on screen. */
final class WildernessLevel
{
	/** Used outside the Wilderness, where PvP deaths follow the same rules as low Wilderness levels. */
	static final int NONE = 0;

	// Only the start is matched, because the core Combat Level plugin can append the attack range after it.
	private static final Pattern LEVEL_PATTERN = Pattern.compile("^Level: (\\d+)");

	private WildernessLevel()
	{
	}

	/** Returns the current Wilderness level, or NONE if the player is outside it or the level isn't shown. */
	static int get(Client client)
	{
		if (client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) != 1)
		{
			return NONE;
		}

		final Widget levelWidget = client.getWidget(InterfaceID.PvpIcons.WILDERNESSLEVEL);
		if (levelWidget == null || levelWidget.getText() == null)
		{
			return NONE;
		}

		final Matcher matcher = LEVEL_PATTERN.matcher(levelWidget.getText());
		return matcher.find() ? Integer.parseInt(matcher.group(1)) : NONE;
	}
}
