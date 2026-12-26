package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import org.junit.Test;

public class WildernessLevelTest
{
	private final Client client = mock(Client.class);

	private void showLevel(int insideWilderness, String text)
	{
		Widget widget = mock(Widget.class);
		when(widget.getText()).thenReturn(text);
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(insideWilderness);
		when(client.getWidget(InterfaceID.PvpIcons.WILDERNESSLEVEL)).thenReturn(widget);
	}

	@Test
	public void readsLevel()
	{
		showLevel(1, "Level: 21");
		assertEquals(21, WildernessLevel.get(client));
	}

	@Test
	public void ignoresAttackRangeAddedByCombatLevelPlugin()
	{
		showLevel(1, "Level: 7<br>119 - 126");
		assertEquals(7, WildernessLevel.get(client));
	}

	@Test
	public void ignoresStaleTextOutsideWilderness()
	{
		showLevel(0, "Level: 30");
		assertEquals(WildernessLevel.NONE, WildernessLevel.get(client));
	}

	@Test
	public void unreadableTextIsNone()
	{
		showLevel(1, "");
		assertEquals(WildernessLevel.NONE, WildernessLevel.get(client));
		showLevel(1, null);
		assertEquals(WildernessLevel.NONE, WildernessLevel.get(client));
	}

	@Test
	public void missingWidgetIsNone()
	{
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(1);
		assertEquals(WildernessLevel.NONE, WildernessLevel.get(client));
	}
}
