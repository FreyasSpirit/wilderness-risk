package com.wildernessrisk;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

/** Creates menu clicks for tests, shaped like the ones the client logs in game. */
final class MenuClicks
{
	private static final int NO_ITEM = -1;
	/** World position of the corner of the loaded scene, in both directions. */
	private static final int SCENE_BASE = 2000;

	private MenuClicks()
	{
	}

	/** Returns a click on an option of an inventory item. */
	static MenuOptionClicked inventory(int itemId, int identifier)
	{
		return click(MenuAction.CC_OP, identifier, InterfaceID.Inventory.ITEMS, itemId, null);
	}

	/** Returns a click on an option of a worn item, which has the item on a child widget and not on the click. */
	static MenuOptionClicked worn(int itemId, int identifier)
	{
		final Widget item = mock(Widget.class);
		when(item.getItemId()).thenReturn(itemId);
		final Widget slot = mock(Widget.class);
		when(slot.getChild(1)).thenReturn(item);
		return click(MenuAction.CC_OP, identifier, InterfaceID.Wornitems.SLOT3, NO_ITEM, slot);
	}

	/** Returns a click on an option of an interface component, such as a spell. */
	static MenuOptionClicked component(int componentId, int identifier)
	{
		return click(MenuAction.CC_OP, identifier, componentId, NO_ITEM, null);
	}

	/** Returns a click on a choice in a dialog or menu that the game opened. */
	static MenuOptionClicked choice(int componentId, String text)
	{
		final Widget choice = mock(Widget.class);
		when(choice.getText()).thenReturn(text);
		return click(MenuAction.WIDGET_CONTINUE, 0, componentId, NO_ITEM, choice);
	}

	/** Returns a click on a choice, counted from 1, in a dialog that has a title above its choices. */
	static MenuOptionClicked dialogChoice(String title, int position)
	{
		final Widget titleWidget = mock(Widget.class);
		when(titleWidget.getText()).thenReturn(title);
		final Widget dialog = mock(Widget.class);
		when(dialog.getChild(0)).thenReturn(titleWidget);
		final MenuOptionClicked event = choice(InterfaceID.Chatmenu.OPTIONS, "Choice " + position);
		final Widget choice = event.getWidget();
		when(choice.getParent()).thenReturn(dialog);
		final MenuEntry entry = event.getMenuEntry();
		when(entry.getParam0()).thenReturn(position);
		return event;
	}

	/** Returns a click on a portal nexus that uses its left-click default, which the option names. */
	static MenuOptionClicked nexusDefault(int nexusId, String destination)
	{
		final MenuOptionClicked event = object(nexusId, MenuAction.GAME_OBJECT_FIRST_OPTION);
		final MenuEntry entry = event.getMenuEntry();
		when(entry.getOption()).thenReturn(destination);
		return event;
	}

	/** Returns a click on a row, counted from 0, of the portal nexus's own menu. */
	static MenuOptionClicked nexusRow(int position)
	{
		return row(InterfaceID.TelenexusTeleport.ROWS1, position);
	}

	/** Returns a click on a row, counted from 0, of a menu that keeps the text of its rows in another component. */
	static MenuOptionClicked row(int componentId, int position)
	{
		final MenuOptionClicked event = choice(componentId, "");
		final MenuEntry entry = event.getMenuEntry();
		when(entry.getParam0()).thenReturn(position);
		return event;
	}

	/** Returns a click in the menu that the Nexus Map plugin draws over the portal nexus's own menu. */
	static MenuOptionClicked nexusMap(String option, String target)
	{
		final MenuOptionClicked event = component(InterfaceID.TelenexusTeleport.FRAME, 1);
		final MenuEntry entry = event.getMenuEntry();
		when(entry.getOption()).thenReturn(option);
		when(entry.getTarget()).thenReturn(target);
		return event;
	}

	static MenuOptionClicked object(int objectId, MenuAction action)
	{
		return click(action, objectId, 0, NO_ITEM, null);
	}

	/** Returns a click on the first option of an object at this place, in the scene of {@link #worldView}. */
	static MenuOptionClicked objectAt(int objectId, WorldPoint location)
	{
		final MenuOptionClicked event =
			click(MenuAction.GAME_OBJECT_FIRST_OPTION, objectId, location.getY() - SCENE_BASE, NO_ITEM, null);
		final MenuEntry entry = event.getMenuEntry();
		when(entry.getParam0()).thenReturn(location.getX() - SCENE_BASE);
		return event;
	}

	static WorldView worldView()
	{
		final WorldView worldView = mock(WorldView.class);
		when(worldView.getBaseX()).thenReturn(SCENE_BASE);
		when(worldView.getBaseY()).thenReturn(SCENE_BASE);
		return worldView;
	}

	/** Returns the menu identifier of a submenu choice, counted from 1. */
	static int submenu(int position, int optionIdentifier)
	{
		return position << 16 | optionIdentifier;
	}

	static MenuOptionClicked click(MenuAction action, int identifier, int param1, int itemId, Widget widget)
	{
		final MenuEntry entry = mock(MenuEntry.class);
		when(entry.getType()).thenReturn(action);
		when(entry.getIdentifier()).thenReturn(identifier);
		when(entry.getParam1()).thenReturn(param1);
		when(entry.getItemId()).thenReturn(itemId);
		when(entry.getWidget()).thenReturn(widget);
		when(entry.getOption()).thenReturn("");
		when(entry.getTarget()).thenReturn("");
		return new MenuOptionClicked(entry);
	}
}
