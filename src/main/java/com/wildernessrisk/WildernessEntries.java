package com.wildernessrisk;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.util.Text;

/**
 * Recognises clicks that take the player into the Wilderness.
 * <p>
 * Clicks are matched by ID where there is one, because plugins can change the text and reorder the menu.
 */
final class WildernessEntries
{
	// Menu identifiers of an inventory item's options. They skip 5, so they can't be worked out from the option number.
	private static final int INVENTORY_OPTION_1 = 2;
	private static final int INVENTORY_OPTION_2 = 3;
	private static final int INVENTORY_OPTION_3 = 4;
	private static final int INVENTORY_OPTION_4 = 6;

	// Menu identifiers of a worn item's options. 1 is Remove.
	private static final int WORN_OPTION_1 = 2;
	private static final int WORN_OPTION_2 = 3;
	private static final int WORN_OPTION_3 = 4;
	private static final int WORN_OPTION_4 = 5;

	/** Choosing from a submenu puts the choice's position, counted from 1, above the identifier of the option. */
	private static final int SUBMENU_SHIFT = 16;
	private static final int OPTION_MASK = 0xFFFF;

	// Positions of "Black chinchompas" in the submenus of the capes. Their other destinations are safe.
	private static final int HUNTER_CAPE_BLACK_CHINCHOMPAS = 3;
	private static final int MAX_CAPE_BLACK_CHINCHOMPAS = 7;
	private static final int WORN_MAX_CAPE_BLACK_CHINCHOMPAS = 3;

	/**
	 * The Wilderness choice in the menus that the capes open when no submenu entry is picked, such as
	 * "7: Black chinchompas (Wilderness)". It has to come first, so that dialogs that only mention them don't match.
	 */
	private static final Pattern BLACK_CHINCHOMPAS = Pattern.compile("(\\w ?: *)?black chinchompas.*");
	/** Title of the dialog that some teleports open first, such as "Teleport to level 32 Wilderness?". */
	private static final Pattern CONFIRMATION_TITLE = Pattern.compile("Teleport to (deep|level \\d+) Wilderness\\?");
	// Positions in a dialog with choices.
	private static final int DIALOG_TITLE = 0;
	private static final int DIALOG_YES = 1;

	/** The answer that confirms a canoe trip to the Wilderness, or leaving the Chaos Altar for it. */
	private static final String BRAVE_ANSWER = "yes, i'm brave.";

	/** Value of the low bits of the master scroll book's default teleport when it is the revenant scroll. */
	private static final int REVENANT_DEFAULT_LOW_BITS = 14;

	private static final String ICE_PLATEAU = "ice plateau";
	/** The portal nexus's Wilderness destinations, by the names in its menu and its left-click option. */
	private static final Set<String> NEXUS_DESTINATION_NAMES = ImmutableSet.of(
		"annakarl", "ghorrock", "carrallanger", "cemetery", "dareeyak", ICE_PLATEAU);
	/** Option that the Nexus Map plugin gives to the destinations on its map. */
	private static final String NEXUS_MAP_TELEPORT = "Teleport";

	/** Menu identifier of the only option that matters on a spell or button. */
	private static final int FIRST_OPTION = 1;
	/** Index of the child widget that holds the item in a worn equipment slot. */
	private static final int WORN_SLOT_ITEM_CHILD = 1;

	private static final Set<Integer> SPELLS = ImmutableSet.of(
		InterfaceID.MagicSpellbook.TELEPORT_CEMETERY,
		// Ice Plateau Teleport and Tele Group Ice Plateau.
		InterfaceID.MagicSpellbook.TELE_GHORROCK,
		InterfaceID.MagicSpellbook.TELE_GROUP_GHORROCK,
		// Dareeyak, Carrallanger, Annakarl and Ghorrock. The first four Ancient teleports are safe.
		InterfaceID.MagicSpellbook.ZAROSTELEPORT5,
		InterfaceID.MagicSpellbook.ZAROSTELEPORT6,
		InterfaceID.MagicSpellbook.ZAROSTELEPORT7,
		InterfaceID.MagicSpellbook.ZAROSTELEPORT8);

	/** Buttons that say yes to a warning about entering the Wilderness. */
	private static final Set<Integer> WARNING_YES_BUTTONS = ImmutableSet.of(
		InterfaceID.WildernessWarningscreen.YES,
		// The one-way climbs from Trollheim and the God Wars Dungeon entrance.
		InterfaceID.CwsWarning8.WARN1,
		InterfaceID.CwsWarning25.WARN1);

	private static final Set<Integer> NEXUS_PORTALS = ImmutableSet.of(
		ObjectID.POH_NEXUS_PORTAL_1,
		ObjectID.POH_NEXUS_PORTAL_2,
		ObjectID.POH_NEXUS_PORTAL_3,
		ObjectID.POH_NEXUS_PORTAL_LEAGUE_5);

	private static final Set<Integer> HOUSE_PORTALS = ImmutableSet.of(
		ObjectID.POH_PORTAL_TEAK_ANNAKARL,
		ObjectID.POH_PORTAL_TEAK_CARRALLANGAR,
		ObjectID.POH_PORTAL_TEAK_CEMETERY,
		ObjectID.POH_PORTAL_TEAK_DAREEYAK,
		ObjectID.POH_PORTAL_TEAK_GHORROCK,
		ObjectID.POH_PORTAL_TEAK_ICEPLATEAU,
		ObjectID.POH_PORTAL_MAG_ANNAKARL,
		ObjectID.POH_PORTAL_MAG_CARRALLANGAR,
		ObjectID.POH_PORTAL_MAG_CEMETERY,
		ObjectID.POH_PORTAL_MAG_DAREEYAK,
		ObjectID.POH_PORTAL_MAG_GHORROCK,
		ObjectID.POH_PORTAL_MAG_ICEPLATEAU,
		ObjectID.POH_PORTAL_MARBLE_ANNAKARL,
		ObjectID.POH_PORTAL_MARBLE_CARRALLANGAR,
		ObjectID.POH_PORTAL_MARBLE_CEMETERY,
		ObjectID.POH_PORTAL_MARBLE_DAREEYAK,
		ObjectID.POH_PORTAL_MARBLE_GHORROCK,
		ObjectID.POH_PORTAL_MARBLE_ICEPLATEAU,
		ObjectID.POH_PORTAL_LEAGUE_5_ANNAKARL,
		ObjectID.POH_PORTAL_LEAGUE_5_CARRALLANGAR,
		ObjectID.POH_PORTAL_LEAGUE_5_CEMETERY,
		ObjectID.POH_PORTAL_LEAGUE_5_DAREEYAK,
		ObjectID.POH_PORTAL_LEAGUE_5_GHORROCK,
		ObjectID.POH_PORTAL_LEAGUE_5_ICEPLATEAU);

	private WildernessEntries()
	{
	}

	/** Returns whether the click takes a player who is outside the Wilderness into it. */
	static boolean isEntry(Client client, MenuOptionClicked event)
	{
		final MenuAction action = event.getMenuAction();
		switch (action)
		{
			case CC_OP:
			case CC_OP_LOW_PRIORITY:
				return isInterfaceEntry(client, event);
			case WIDGET_CONTINUE:
				return isCapeMenuEntry(client, event)
					|| isConfirmation(event)
					|| isBraveAnswer(event)
					|| isNexusRowEntry(client, event)
					|| isGroupTeleportEntry(client, event);
			case GAME_OBJECT_FIRST_OPTION:
				return HOUSE_PORTALS.contains(event.getId())
					|| event.getId() == ObjectID.POH_WILDERNESS_OBELISK
					|| isNexusDefaultEntry(event)
					|| WildernessPassages.isEntry(client, event);
			case GAME_OBJECT_SECOND_OPTION:
				// The first two options teleport. The third only sets the destination, so it is safe.
				return event.getId() == ObjectID.POH_WILDERNESS_OBELISK;
			default:
				return false;
		}
	}

	private static boolean isInterfaceEntry(Client client, MenuOptionClicked event)
	{
		final int componentId = event.getParam1();
		final int option = event.getId() & OPTION_MASK;
		final int submenuPosition = event.getId() >>> SUBMENU_SHIFT;

		if (componentId == InterfaceID.Inventory.ITEMS)
		{
			if (event.getItemId() == ItemID.BOOKOFSCROLLS_CHARGED)
			{
				return option == INVENTORY_OPTION_1 && isRevenantScrollDefault(client);
			}
			return isInventoryEntry(event.getItemId(), option, submenuPosition);
		}
		if (WidgetUtil.componentToInterface(componentId) == InterfaceID.WORNITEMS)
		{
			return isWornEntry(wornItemId(event.getWidget()), option, submenuPosition);
		}
		if (componentId == InterfaceID.TelenexusTeleport.FRAME)
		{
			return isNexusMapEntry(event);
		}
		// The warning is the only way to catch a teleport picked in the portal nexus with a hotkey, because the key press
		// isn't a menu click.
		return option == FIRST_OPTION
			&& (WARNING_YES_BUTTONS.contains(componentId)
				|| componentId == InterfaceID.CanoeMapLum.DESTINATION_6 // Wilderness Pond
				|| componentId == InterfaceID.Bookofscrolls.TELEPORTSCROLL_REVENANTS
				|| SPELLS.contains(componentId));
	}

	private static boolean isInventoryEntry(int itemId, int option, int submenuPosition)
	{
		switch (itemId)
		{
			case ItemID.TABLET_ANNAKARL:
			case ItemID.TABLET_CARRALLANGAR:
			case ItemID.TABLET_DAREEYAK:
			case ItemID.TABLET_GHORROCK:
			case ItemID.TELETAB_CEMETERY:
			case ItemID.TABLET_WILDYCRABS:
			case ItemID.LUNAR_TABLET_ICE_PLATEAU_TELEPORT:
				return option == INVENTORY_OPTION_1;
			case ItemID.TELEPORTSCROLL_REVENANTS:
			case ItemID.WILDERNESS_SWORD_HARD:
			case ItemID.WILDERNESS_SWORD_ELITE:
				return option == INVENTORY_OPTION_3;
			case ItemID.BURNING_AMULET_1:
			case ItemID.BURNING_AMULET_2:
			case ItemID.BURNING_AMULET_3:
			case ItemID.BURNING_AMULET_4:
			case ItemID.BURNING_AMULET_5:
				return option == INVENTORY_OPTION_4;
			case ItemID.SKILLCAPE_HUNTING:
			case ItemID.SKILLCAPE_HUNTING_TRIMMED:
				return option == INVENTORY_OPTION_3 && submenuPosition == HUNTER_CAPE_BLACK_CHINCHOMPAS;
			case ItemID.SKILLCAPE_MAX:
				return option == INVENTORY_OPTION_2 && submenuPosition == MAX_CAPE_BLACK_CHINCHOMPAS;
			default:
				return false;
		}
	}

	private static boolean isWornEntry(int itemId, int option, int submenuPosition)
	{
		switch (itemId)
		{
			case ItemID.WILDERNESS_SWORD_HARD:
			case ItemID.WILDERNESS_SWORD_ELITE:
				return option == WORN_OPTION_1;
			case ItemID.BURNING_AMULET_1:
			case ItemID.BURNING_AMULET_2:
			case ItemID.BURNING_AMULET_3:
			case ItemID.BURNING_AMULET_4:
			case ItemID.BURNING_AMULET_5:
				return option == WORN_OPTION_1 || option == WORN_OPTION_2 || option == WORN_OPTION_3;
			case ItemID.SKILLCAPE_HUNTING:
			case ItemID.SKILLCAPE_HUNTING_TRIMMED:
				return option == WORN_OPTION_4;
			case ItemID.SKILLCAPE_MAX_WORN:
				return option == WORN_OPTION_4 && submenuPosition == WORN_MAX_CAPE_BLACK_CHINCHOMPAS;
			default:
				return false;
		}
	}

	/**
	 * Returns whether the click picks black chinchompas in the menu of a Hunter or max cape. This has to go by the text,
	 * because these menus are shared with other items and a choice's position depends on which item opened them.
	 */
	private static boolean isCapeMenuEntry(Client client, MenuOptionClicked event)
	{
		final String choice = capeMenuChoice(client, event);
		return choice != null && BLACK_CHINCHOMPAS.matcher(Text.standardize(choice)).matches();
	}

	/** Returns the text of the clicked choice, or null if the click isn't in a kind of menu that the capes can open. */
	@Nullable
	private static String capeMenuChoice(Client client, MenuOptionClicked event)
	{
		final int componentId = event.getParam1();
		if (componentId == InterfaceID.Menu.LJ_LAYER1 || componentId == InterfaceID.Chatmenu.OPTIONS)
		{
			final Widget choice = event.getWidget();
			return choice == null ? null : choice.getText();
		}
		if (WidgetUtil.componentToInterface(componentId) == InterfaceID.MENU_NEW)
		{
			return rowText(client, InterfaceID.MenuNew.TEXT, event.getParam0());
		}
		return null;
	}

	/**
	 * Returns the text of a menu row, or null if there is none. Some menus need this because the clicked row has no
	 * text: it is at the same position in another component.
	 */
	@Nullable
	private static String rowText(Client client, int textComponentId, int position)
	{
		final Widget rows = client.getWidget(textComponentId);
		// A click on the component itself, and not on a row, has position -1.
		final Widget row = rows == null || position < 0 ? null : rows.getChild(position);
		return row == null ? null : row.getText();
	}

	/**
	 * Returns whether the click uses the left-click default of a portal nexus, and that is in the Wilderness. This goes
	 * by the option, which names the destination. The varbit for the default could be the player's own in another
	 * player's house.
	 */
	private static boolean isNexusDefaultEntry(MenuOptionClicked event)
	{
		return NEXUS_PORTALS.contains(event.getId()) && isNexusDestination(event.getMenuOption());
	}

	/**
	 * Returns whether the click picks a Wilderness destination in the portal nexus's own menu. This has to go by the
	 * name, because players can reorder the rows. Scrying a Wilderness destination counts too, although it is safe.
	 */
	private static boolean isNexusRowEntry(Client client, MenuOptionClicked event)
	{
		return event.getParam1() == InterfaceID.TelenexusTeleport.ROWS1
			&& isNexusDestination(rowText(client, InterfaceID.TelenexusTeleport.TEXT1, event.getParam0()));
	}

	/** Returns whether the click picks a Wilderness destination in the menu that the Nexus Map plugin draws. */
	private static boolean isNexusMapEntry(MenuOptionClicked event)
	{
		return NEXUS_MAP_TELEPORT.equals(event.getMenuOption()) && isNexusDestination(event.getMenuTarget());
	}

	/** Returns whether the text has a Wilderness destination in it, such as "K : Demonic Ruins (Annakarl)". */
	private static boolean isNexusDestination(@Nullable String text)
	{
		if (text == null)
		{
			return false;
		}
		// Removes colours, and the non-breaking spaces that Nexus Map uses.
		final String plainText = Text.standardize(text);
		return NEXUS_DESTINATION_NAMES.stream().anyMatch(plainText::contains);
	}

	/** Returns whether the click accepts another player's Tele Group Ice Plateau. Other group teleports are safe. */
	private static boolean isGroupTeleportEntry(Client client, MenuOptionClicked event)
	{
		if (event.getParam1() != InterfaceID.TeleportOther.TELEPORT_ACCEPT)
		{
			return false;
		}
		final Widget destination = client.getWidget(InterfaceID.TeleportOther.TELEPORT_LOCATION);
		return destination != null
			&& destination.getText() != null
			&& Text.standardize(destination.getText()).contains(ICE_PLATEAU);
	}

	/** Returns whether the master scroll book's first option uses a revenant scroll. */
	private static boolean isRevenantScrollDefault(Client client)
	{
		return client.getVarbitValue(VarbitID.BOOKOFSCROLLS_SELECTED_TELEPORT_LOWBITS) == REVENANT_DEFAULT_LOW_BITS
			&& client.getVarbitValue(VarbitID.BOOKOFSCROLLS_SELECTED_TELEPORT_HIGHBITS) == 0;
	}

	/**
	 * Returns whether the click says yes to teleporting to the Wilderness. This catches a teleport that was
	 * picked with a number key in the menu before it, because the key press isn't a menu click.
	 */
	private static boolean isConfirmation(MenuOptionClicked event)
	{
		if (event.getParam1() != InterfaceID.Chatmenu.OPTIONS || event.getParam0() != DIALOG_YES)
		{
			return false;
		}
		final Widget choice = event.getWidget();
		final Widget dialog = choice == null ? null : choice.getParent();
		final Widget title = dialog == null ? null : dialog.getChild(DIALOG_TITLE);
		return title != null
			&& title.getText() != null
			&& CONFIRMATION_TITLE.matcher(Text.removeTags(title.getText())).matches();
	}

	/**
	 * Returns whether the click confirms a canoe trip to the Wilderness or leaving the Chaos Altar for it. This is the
	 * only way to catch a canoe trip picked with a hotkey. For the altar, the click on its portal isn't blocked, because
	 * players of Guardians of the Rift use the altar too, and they aren't asked this.
	 */
	private static boolean isBraveAnswer(MenuOptionClicked event)
	{
		final Widget choice = event.getWidget();
		return event.getParam1() == InterfaceID.Chatmenu.OPTIONS
			&& choice != null
			&& choice.getText() != null
			&& Text.standardize(choice.getText()).equals(BRAVE_ANSWER);
	}

	/**
	 * Returns the item in the clicked equipment slot, or -1 if there is none. The click itself has no item ID, because
	 * the clicked widget is the slot and the item is on one of its children.
	 */
	private static int wornItemId(Widget slot)
	{
		final Widget item = slot == null ? null : slot.getChild(WORN_SLOT_ITEM_CHILD);
		return item == null ? -1 : item.getItemId();
	}
}
