package com.wildernessrisk;

import static com.wildernessrisk.MenuClicks.choice;
import static com.wildernessrisk.MenuClicks.click;
import static com.wildernessrisk.MenuClicks.component;
import static com.wildernessrisk.MenuClicks.dialogChoice;
import static com.wildernessrisk.MenuClicks.inventory;
import static com.wildernessrisk.MenuClicks.nexusDefault;
import static com.wildernessrisk.MenuClicks.nexusMap;
import static com.wildernessrisk.MenuClicks.nexusRow;
import static com.wildernessrisk.MenuClicks.object;
import static com.wildernessrisk.MenuClicks.row;
import static com.wildernessrisk.MenuClicks.submenu;
import static com.wildernessrisk.MenuClicks.worn;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import org.junit.Test;

public class WildernessEntriesTest
{
	// Menu identifiers as logged in game. The inventory skips 5.
	private static final int[] INVENTORY_OPTIONS = {2, 3, 4, 6, 7};
	private static final int DROP = 7;
	private static final int EXAMINE = 10;
	private static final int WORN_REMOVE = 1;

	private static final int[] BURNING_AMULETS = {
		ItemID.BURNING_AMULET_1, ItemID.BURNING_AMULET_2, ItemID.BURNING_AMULET_3, ItemID.BURNING_AMULET_4,
		ItemID.BURNING_AMULET_5};

	private final Client client = mock(Client.class);

	private void assertEntry(boolean expected, String description, MenuOptionClicked event)
	{
		assertEquals(description, expected, WildernessEntries.isEntry(client, event));
	}

	/** Checks every inventory option of the item, of which only the given one enters the Wilderness. */
	private void assertOnlyInventoryEntry(int itemId, int entryOption)
	{
		for (int option : INVENTORY_OPTIONS)
		{
			assertEntry(option == entryOption, "Item " + itemId + " option " + option, inventory(itemId, option));
		}
		assertEntry(false, "Examine item " + itemId, inventory(itemId, EXAMINE));
		assertEntry(false, "Use item " + itemId,
			click(MenuAction.WIDGET_TARGET, 0, InterfaceID.Inventory.ITEMS, itemId, null));
	}

	@Test
	public void tabletsEnterOnlyWhenBroken()
	{
		for (int itemId : new int[]{
			ItemID.TABLET_ANNAKARL, ItemID.TABLET_CARRALLANGAR, ItemID.TABLET_DAREEYAK, ItemID.TABLET_GHORROCK,
			ItemID.TELETAB_CEMETERY, ItemID.TABLET_WILDYCRABS, ItemID.LUNAR_TABLET_ICE_PLATEAU_TELEPORT})
		{
			assertOnlyInventoryEntry(itemId, 2);
		}
	}

	@Test
	public void swordsEnterOnlyWithTeleport()
	{
		for (int itemId : new int[]{ItemID.WILDERNESS_SWORD_HARD, ItemID.WILDERNESS_SWORD_ELITE})
		{
			assertOnlyInventoryEntry(itemId, 4);
			assertEntry(true, "Worn teleport", worn(itemId, 2));
			assertEntry(false, "Worn remove", worn(itemId, WORN_REMOVE));
			assertEntry(false, "Worn examine", worn(itemId, EXAMINE));
		}
	}

	@Test
	public void everyRevenantScrollEntranceEnters()
	{
		assertOnlyInventoryEntry(ItemID.TELEPORTSCROLL_REVENANTS, 4);
		for (int position = 1; position <= 3; position++)
		{
			assertEntry(true, "Entrance " + position,
				inventory(ItemID.TELEPORTSCROLL_REVENANTS, submenu(position, 4)));
		}
	}

	@Test
	public void everyBurningAmuletDestinationEnters()
	{
		for (int itemId : BURNING_AMULETS)
		{
			assertOnlyInventoryEntry(itemId, 6);
			for (int position = 1; position <= 3; position++)
			{
				assertEntry(true, "Rub submenu " + position, inventory(itemId, submenu(position, 6)));
				assertEntry(true, "Worn destination " + position, worn(itemId, position + 1));
			}
			assertEntry(false, "Worn remove", worn(itemId, WORN_REMOVE));
			assertEntry(false, "Worn examine", worn(itemId, EXAMINE));
		}
	}

	@Test
	public void lowPriorityOptionsAreRecognised()
	{
		// The fourth option is below the "Use" option in the menu, so the game sends it with this action.
		assertEntry(true, "Rub", click(MenuAction.CC_OP_LOW_PRIORITY, 6, InterfaceID.Inventory.ITEMS,
			ItemID.BURNING_AMULET_5, null));
	}

	@Test
	public void hunterCapeEntersOnlyWithBlackChinchompas()
	{
		for (int itemId : new int[]{ItemID.SKILLCAPE_HUNTING, ItemID.SKILLCAPE_HUNTING_TRIMMED})
		{
			assertEntry(false, "Hunter Guild", inventory(itemId, submenu(1, 4)));
			assertEntry(false, "Carnivorous chinchompas", inventory(itemId, submenu(2, 4)));
			assertEntry(true, "Black chinchompas", inventory(itemId, submenu(3, 4)));
			for (int option = 1; option <= 4; option++)
			{
				assertEntry(false, "Worn option " + option, worn(itemId, option));
			}
			assertEntry(true, "Worn black chinchompas", worn(itemId, 5));
		}
	}

	@Test
	public void maxCapeEntersOnlyWithBlackChinchompas()
	{
		for (int position = 1; position <= 20; position++)
		{
			assertEntry(position == 7, "Teleports submenu " + position,
				inventory(ItemID.SKILLCAPE_MAX, submenu(position, 3)));
			assertEntry(position == 3, "Worn skilling areas submenu " + position,
				worn(ItemID.SKILLCAPE_MAX_WORN, submenu(position, 5)));
			assertEntry(false, "Worn guild teleports submenu " + position,
				worn(ItemID.SKILLCAPE_MAX_WORN, submenu(position, 4)));
			assertEntry(false, "Features submenu " + position,
				inventory(ItemID.SKILLCAPE_MAX, submenu(position, 6)));
		}
	}

	@Test
	public void capeMenusEnterOnlyWithBlackChinchompas()
	{
		for (int menu : new int[]{InterfaceID.Menu.LJ_LAYER1, InterfaceID.Chatmenu.OPTIONS})
		{
			assertEntry(true, "Max cape text", choice(menu, "<col=735a28>7</col>: Black Chinchompas (Wilderness)"));
			assertEntry(true, "Hunter cape text", choice(menu, "Black Chinchompas"));
			assertEntry(false, "Other chinchompas", choice(menu, "Carnivorous chinchompas"));
			assertEntry(false, "Only a mention", choice(menu, "Tell me about black chinchompas."));
			assertEntry(false, "No text", choice(menu, null));
			assertEntry(false, "No widget", click(MenuAction.WIDGET_CONTINUE, 0, menu, -1, null));
		}
		assertEntry(false, "Another interface", choice(InterfaceID.Chatbox.MES_TEXT, "Black chinchompas"));
	}

	@Test
	public void newerCapeMenuEntersOnlyWithBlackChinchompas()
	{
		// Not logged in game: from the game's own script for this kind of menu.
		setRows(InterfaceID.MenuNew.TEXT, "<col=ffffff>1</col>: Carnivorous chinchompas",
			"<col=ffffff>2</col>: Black chinchompas");
		for (int component : new int[]{InterfaceID.MenuNew.KEYLISTENERS, InterfaceID.MenuNew.GRAPHICS})
		{
			assertEntry(false, "Carnivorous chinchompas", row(component, 0));
			assertEntry(true, "Black chinchompas", row(component, 1));
			assertEntry(false, "No such row", row(component, 2));
			assertEntry(false, "Not on a row", row(component, -1));
		}
	}

	@Test
	public void confirmingAWildernessTeleportEnters()
	{
		final String capeTitle = "Teleport to <col=800000>level 32 Wilderness<col=000000>?";
		assertEntry(true, "Cape yes", dialogChoice(capeTitle, 1));
		assertEntry(false, "Cape no", dialogChoice(capeTitle, 2));
		assertEntry(true, "Yes", dialogChoice("Teleport to deep Wilderness?", 1));
		assertEntry(false, "No", dialogChoice("Teleport to deep Wilderness?", 2));
		assertEntry(false, "Another dialog", dialogChoice("Set Revenant cave teleport as your default teleport?", 1));
		assertEntry(false, "No title", dialogChoice(null, 1));
	}

	@Test
	public void scrollBookEntersOnlyByActivatingTheRevenantScroll()
	{
		assertEntry(true, "Activate revenant scroll",
			component(InterfaceID.Bookofscrolls.TELEPORTSCROLL_REVENANTS, 1));
		assertEntry(false, "Other option of the revenant scroll",
			component(InterfaceID.Bookofscrolls.TELEPORTSCROLL_REVENANTS, 2));
		assertEntry(false, "Activate Nardah scroll",
			component(InterfaceID.Bookofscrolls.TELEPORTSCROLL_NARDAH, 1));
	}

	private void setScrollBookDefault(int lowBits, int highBits)
	{
		when(client.getVarbitValue(VarbitID.BOOKOFSCROLLS_SELECTED_TELEPORT_LOWBITS)).thenReturn(lowBits);
		when(client.getVarbitValue(VarbitID.BOOKOFSCROLLS_SELECTED_TELEPORT_HIGHBITS)).thenReturn(highBits);
	}

	@Test
	public void scrollBookDefaultEntersOnlyWhenItIsRevenants()
	{
		final MenuOptionClicked useDefault = inventory(ItemID.BOOKOFSCROLLS_CHARGED, 2);
		assertEntry(false, "No default", useDefault);
		setScrollBookDefault(11, 0);
		assertEntry(false, "Lumberyard default", useDefault);
		setScrollBookDefault(14, 1);
		assertEntry(false, "Another default with the same low bits", useDefault);
		setScrollBookDefault(14, 0);
		assertEntry(true, "Revenant default", useDefault);
		assertEntry(false, "Open", inventory(ItemID.BOOKOFSCROLLS_CHARGED, 4));
	}

	@Test
	public void wildernessSpellsEnterOnlyWhenCast()
	{
		for (int spell : new int[]{
			InterfaceID.MagicSpellbook.TELEPORT_CEMETERY, InterfaceID.MagicSpellbook.TELE_GHORROCK,
			InterfaceID.MagicSpellbook.TELE_GROUP_GHORROCK, InterfaceID.MagicSpellbook.ZAROSTELEPORT5,
			InterfaceID.MagicSpellbook.ZAROSTELEPORT6, InterfaceID.MagicSpellbook.ZAROSTELEPORT7,
			InterfaceID.MagicSpellbook.ZAROSTELEPORT8})
		{
			assertEntry(true, "Cast " + spell, component(spell, 1));
			assertEntry(false, "Other option " + spell, component(spell, 2));
		}
		assertEntry(false, "Paddewwa", component(InterfaceID.MagicSpellbook.ZAROSTELEPORT1, 1));
	}

	@Test
	public void wildernessWarningEntersOnlyWhenAccepted()
	{
		assertEntry(true, "Enter Wilderness", component(InterfaceID.WildernessWarningscreen.YES, 1));
		assertEntry(false, "Cancel", component(InterfaceID.WildernessWarningscreen.NO, 1));
		assertEntry(false, "Toggle warning", component(InterfaceID.WildernessWarningscreen.TOGGLE, 1));
	}

	@Test
	public void oneWayWarningsEnterOnlyWhenAccepted()
	{
		assertEntry(true, "Trollheim yes", component(InterfaceID.CwsWarning8.WARN1, 1));
		assertEntry(false, "Trollheim no", component(InterfaceID.CwsWarning8.WARN2, 1));
		assertEntry(false, "Trollheim toggle", component(InterfaceID.CwsWarning8.CWS_TOGGLE_BUTTON, 1));
		assertEntry(true, "God Wars yes", component(InterfaceID.CwsWarning25.WARN1, 1));
		assertEntry(false, "God Wars no", component(InterfaceID.CwsWarning25.WARN2, 1));
		assertEntry(false, "God Wars toggle", component(InterfaceID.CwsWarning25.CWS_TOGGLE_BUTTON, 1));
	}

	@Test
	public void canoeEntersOnlyWhenTravellingToTheWildernessPond()
	{
		assertEntry(true, "Wilderness Pond", component(InterfaceID.CanoeMapLum.DESTINATION_6, 1));
		for (int safeDestination : new int[]{
			InterfaceID.CanoeMapLum.DESTINATION_1, InterfaceID.CanoeMapLum.DESTINATION_2,
			InterfaceID.CanoeMapLum.DESTINATION_3, InterfaceID.CanoeMapLum.DESTINATION_4,
			InterfaceID.CanoeMapLum.DESTINATION_5})
		{
			assertEntry(false, "Safe destination " + safeDestination, component(safeDestination, 1));
		}
	}

	@Test
	public void braveAnswerEnters()
	{
		assertEntry(true, "Yes", choice(InterfaceID.Chatmenu.OPTIONS, "Yes, I'm brave."));
		assertEntry(false, "Another answer", choice(InterfaceID.Chatmenu.OPTIONS, "Yes."));
		assertEntry(false, "Another interface", choice(InterfaceID.Chatbox.MES_TEXT, "Yes, I'm brave."));
	}

	@Test
	public void wildernessPortalsEnterOnlyWithEnter()
	{
		for (int portal : new int[]{
			ObjectID.POH_PORTAL_TEAK_ANNAKARL, ObjectID.POH_PORTAL_MAG_CARRALLANGAR,
			ObjectID.POH_PORTAL_MARBLE_GHORROCK, ObjectID.POH_PORTAL_TEAK_DAREEYAK,
			ObjectID.POH_PORTAL_MAG_CEMETERY, ObjectID.POH_PORTAL_MARBLE_ICEPLATEAU})
		{
			assertEntry(true, "Enter", object(portal, MenuAction.GAME_OBJECT_FIRST_OPTION));
			assertEntry(false, "Remove", object(portal, MenuAction.GAME_OBJECT_FIFTH_OPTION));
			assertEntry(false, "Examine", object(portal, MenuAction.EXAMINE_OBJECT));
		}
		assertEntry(false, "Varrock portal",
			object(ObjectID.POH_PORTAL_TEAK_VARROCK, MenuAction.GAME_OBJECT_FIRST_OPTION));
	}

	@Test
	public void nexusDefaultEntersOnlyWhenItIsInTheWilderness()
	{
		for (int portal : new int[]{
			ObjectID.POH_NEXUS_PORTAL_1, ObjectID.POH_NEXUS_PORTAL_2, ObjectID.POH_NEXUS_PORTAL_3,
			ObjectID.POH_NEXUS_PORTAL_LEAGUE_5})
		{
			for (String destination : new String[]{
				"Annakarl", "Ghorrock", "Carrallanger", "Cemetery", "Dareeyak", "Ice Plateau"})
			{
				assertEntry(true, destination, nexusDefault(portal, destination));
			}
			for (String option : new String[]{"Weiss", "Varrock", "Respawn", "Teleport", ""})
			{
				assertEntry(false, "Safe default " + option, nexusDefault(portal, option));
			}
			assertEntry(false, "Teleport Menu", object(portal, MenuAction.GAME_OBJECT_SECOND_OPTION));
			assertEntry(false, "Configuration", object(portal, MenuAction.GAME_OBJECT_THIRD_OPTION));
		}
		assertEntry(false, "Another object", nexusDefault(ObjectID.POH_PORTAL_TEAK_VARROCK, "Ghorrock"));
	}

	@Test
	public void nexusDefaultIgnoresThePlayersOwnSetting()
	{
		// In another player's house, the varbit could still be the player's own default.
		when(client.getVarbitValue(VarbitID.POH_NEXUS_LEFT_CLICK)).thenReturn(17);
		assertEntry(false, "Host's safe default", nexusDefault(ObjectID.POH_NEXUS_PORTAL_3, "Varrock"));
	}

	/** Fills the portal nexus's menu with rows of these names, in this order. */
	private void setNexusRows(String... names)
	{
		setRows(InterfaceID.TelenexusTeleport.TEXT1, names);
	}

	private void setRows(int textComponentId, String... names)
	{
		final Widget rows = mock(Widget.class);
		for (int i = 0; i < names.length; i++)
		{
			final Widget row = mock(Widget.class);
			when(row.getText()).thenReturn(names[i]);
			when(rows.getChild(i)).thenReturn(row);
		}
		when(client.getWidget(textComponentId)).thenReturn(rows);
	}

	@Test
	public void nexusRowsEnterOnlyWithWildernessNames()
	{
		// The first two are as logged in game. The last has no hotkey, as on mobile and after the first 35 rows.
		final String[] wildernessRows = {
			"<col=ffffff>P</col> :  Graveyard of Shadows (Carrallanger)",
			"<col=ffffff>K</col> :  Demonic Ruins (Annakarl)",
			"<col=ffffff>1</col> :  Ghorrock", "<col=ffffff>2</col> :  Dareeyak", "<col=ffffff>3</col> :  Cemetery",
			"Ice Plateau"};
		setNexusRows(wildernessRows);
		for (int i = 0; i < wildernessRows.length; i++)
		{
			assertEntry(true, wildernessRows[i], nexusRow(i));
		}

		final String[] safeRows = {
			"<col=ffffff>3</col> :  Exam Centre (Senntisten)", "Salve Graveyard", "Trollheim", "Weiss", "Respawn", "Boat",
			null};
		setNexusRows(safeRows);
		for (int i = 0; i < safeRows.length; i++)
		{
			assertEntry(false, "Safe row " + safeRows[i], nexusRow(i));
		}
	}

	@Test
	public void nexusRowsAreMatchedByNameAndNotPosition()
	{
		setNexusRows("Varrock", "Annakarl");
		assertEntry(false, "Varrock first", nexusRow(0));
		assertEntry(true, "Annakarl second", nexusRow(1));
		setNexusRows("Annakarl", "Varrock");
		assertEntry(true, "Annakarl first", nexusRow(0));
		assertEntry(false, "Varrock second", nexusRow(1));
	}

	@Test
	public void unknownNexusRowIsNotAnEntry()
	{
		assertEntry(false, "No menu", nexusRow(0));
		setNexusRows("Annakarl");
		assertEntry(false, "No such row", nexusRow(1));
	}

	@Test
	public void nexusMapEntersOnlyByTeleportingToTheWilderness()
	{
		// As logged in game, with non-breaking spaces.
		assertEntry(true, "Carrallanger", nexusMap("Teleport",
			"<col=ff9040>[P]\u00A0Carrallanger\u00A0(Graveyard\u00A0of\u00A0Shadows)</col>"));
		assertEntry(true, "Ice Plateau", nexusMap("Teleport", "<col=ff9040>[Q]\u00A0Ice\u00A0Plateau</col>"));
		assertEntry(false, "Senntisten", nexusMap("Teleport", "<col=ff9040>[3]\u00A0Senntisten\u00A0(Digsite)</col>"));
		assertEntry(false, "Open the Wilderness map", nexusMap("Select", "<col=ff9040>Wilderness</col>"));
		assertEntry(false, "Another option", nexusMap("Select", "<col=ff9040>Annakarl</col>"));
		assertEntry(false, "Close", nexusMap("Close", ""));
	}

	private void setGroupTeleportDestination(String text)
	{
		final Widget destination = mock(Widget.class);
		when(destination.getText()).thenReturn(text);
		when(client.getWidget(InterfaceID.TeleportOther.TELEPORT_LOCATION)).thenReturn(destination);
	}

	@Test
	public void groupTeleportEntersOnlyByAcceptingIcePlateau()
	{
		final MenuOptionClicked accept = choice(InterfaceID.TeleportOther.TELEPORT_ACCEPT, "");
		final MenuOptionClicked decline = choice(InterfaceID.TeleportOther.TELEPORT_DECLINE, "");
		assertEntry(false, "No destination", accept);
		setGroupTeleportDestination(null);
		assertEntry(false, "No destination text", accept);
		setGroupTeleportDestination("Moonclan Island");
		assertEntry(false, "Accept Moonclan", accept);
		setGroupTeleportDestination("Ice Plateau");
		assertEntry(true, "Accept Ice Plateau", accept);
		assertEntry(false, "Decline Ice Plateau", decline);
	}

	@Test
	public void houseObeliskEntersExceptWhenSettingTheDestination()
	{
		final int obelisk = ObjectID.POH_WILDERNESS_OBELISK;
		assertEntry(true, "Activate", object(obelisk, MenuAction.GAME_OBJECT_FIRST_OPTION));
		assertEntry(true, "Teleport to destination", object(obelisk, MenuAction.GAME_OBJECT_SECOND_OPTION));
		assertEntry(false, "Set destination", object(obelisk, MenuAction.GAME_OBJECT_THIRD_OPTION));
		assertEntry(false, "Remove", object(obelisk, MenuAction.GAME_OBJECT_FIFTH_OPTION));
		assertEntry(false, "Examine", object(obelisk, MenuAction.EXAMINE_OBJECT));
	}

	@Test
	public void safeTeleportsAreNotEntries()
	{
		for (int itemId : new int[]{
			ItemID.POH_TABLET_VARROCKTELEPORT, ItemID.TABLET_PADDEWA, ItemID.RING_OF_DUELING_8,
			ItemID.AMULET_OF_GLORY_6})
		{
			for (int option : INVENTORY_OPTIONS)
			{
				assertEntry(false, "Item " + itemId + " option " + option, inventory(itemId, option));
				assertEntry(false, "Worn item " + itemId + " option " + option, worn(itemId, option));
			}
		}
	}

	@Test
	public void itemsInOtherInterfacesAreNotEntries()
	{
		assertEntry(false, "Withdraw from bank",
			click(MenuAction.CC_OP, 2, InterfaceID.Bankmain.ITEMS, ItemID.TABLET_ANNAKARL, null));
		assertEntry(false, "Deposit",
			click(MenuAction.CC_OP, 2, InterfaceID.Bankside.ITEMS, ItemID.TABLET_ANNAKARL, null));
	}

	@Test
	public void emptyWornSlotIsNotAnEntry()
	{
		assertEntry(false, "No widget", component(InterfaceID.Wornitems.SLOT3, 2));
	}

	@Test
	public void otherClicksWithAMatchingIdAreNotEntries()
	{
		assertEntry(false, "NPC", object(ObjectID.POH_WILDERNESS_OBELISK, MenuAction.NPC_FIRST_OPTION));
		assertEntry(false, "Drop", inventory(ItemID.TABLET_ANNAKARL, DROP));
		assertEntry(false, "Take",
			click(MenuAction.GROUND_ITEM_THIRD_OPTION, ItemID.TABLET_ANNAKARL, 0, -1, null));
	}
}
