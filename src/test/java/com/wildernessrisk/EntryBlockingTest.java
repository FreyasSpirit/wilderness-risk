package com.wildernessrisk;

import static com.wildernessrisk.ItemContainers.containerOf;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.google.inject.Guice;
import java.util.EnumSet;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.SkullIcon;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

/** Tests that the plugin blocks clicks that enter the Wilderness, and leaves all others alone. */
public class EntryBlockingTest
{
	private static final int LIMIT = 1_000_000;
	/** An ordinary tradeable item, whose price the tests set. */
	private static final int VALUABLE = ItemID.ABYSSAL_WHIP;

	private final Client client = mock(Client.class);
	private final Player player = mock(Player.class);
	private final ItemManager itemManager = mock(ItemManager.class);
	private final ChatMessageManager chatMessageManager = mock(ChatMessageManager.class);
	private final WildernessRiskConfig config = mock(WildernessRiskConfig.class);
	private final WildernessRiskPlugin plugin = new WildernessRiskPlugin();

	@Before
	public void setUp()
	{
		Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(ItemManager.class).toInstance(itemManager);
			binder.bind(ChatMessageManager.class).toInstance(chatMessageManager);
			binder.bind(WildernessRiskConfig.class).toInstance(config);
			binder.bind(SpriteManager.class).toInstance(mock(SpriteManager.class));
			binder.bind(OverlayManager.class).toInstance(mock(OverlayManager.class));
			binder.bind(RiskOverlay.class).toInstance(mock(RiskOverlay.class));
		}).injectMembers(plugin);

		when(config.blockEntry()).thenReturn(true);
		when(config.blockThreshold()).thenReturn(LIMIT);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(player.getSkullIcon()).thenReturn(SkullIcon.NONE);
		final ItemComposition composition = mock(ItemComposition.class);
		when(composition.getMembersName()).thenReturn("Item");
		when(itemManager.getItemComposition(anyInt())).thenReturn(composition);
		when(itemManager.getItemPrice(ItemID.NATURERUNE)).thenReturn(100L);
	}

	/** Makes the player carry a stack that isn't kept, so that it risks exactly this much. */
	private void riskSkulled(int risk)
	{
		when(player.getSkullIcon()).thenReturn(SkullIcon.SKULL);
		when(itemManager.getItemPrice(VALUABLE)).thenReturn((long) risk);
		carry(new Item(VALUABLE, 1));
	}

	private void carry(Item... items)
	{
		// Created first, because Mockito can't create a mock inside the arguments of another one's setup.
		final ItemContainer inventory = containerOf(items);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
	}

	private static MenuOptionClicked breakTablet()
	{
		return MenuClicks.inventory(ItemID.TABLET_ANNAKARL, 2);
	}

	/** Sends the click to the plugin and returns whether it was consumed. */
	private boolean isBlocked(MenuOptionClicked event)
	{
		plugin.onMenuOptionClicked(event);
		return event.isConsumed();
	}

	private String sentMessage()
	{
		final ArgumentCaptor<QueuedMessage> message = ArgumentCaptor.forClass(QueuedMessage.class);
		verify(chatMessageManager).queue(message.capture());
		assertEquals(ChatMessageType.CONSOLE, message.getValue().getType());
		return message.getValue().getRuneLiteFormattedMessage();
	}

	@Test
	public void blocksEveryKindOfRouteOverTheLimit()
	{
		riskSkulled(LIMIT + 1);
		assertTrue(isBlocked(breakTablet()));
		assertTrue(isBlocked(MenuClicks.worn(ItemID.WILDERNESS_SWORD_ELITE, 2)));
		assertTrue(isBlocked(MenuClicks.component(InterfaceID.MagicSpellbook.TELEPORT_CEMETERY, 1)));
		assertTrue(isBlocked(MenuClicks.component(InterfaceID.WildernessWarningscreen.YES, 1)));
		assertTrue(isBlocked(
			MenuClicks.object(ObjectID.POH_PORTAL_TEAK_ANNAKARL, MenuAction.GAME_OBJECT_FIRST_OPTION)));
		assertTrue(isBlocked(MenuClicks.nexusMap("Teleport", "Annakarl")));
	}

	@Test
	public void everyPassageFollowsTheLimitAndTheWilderness()
	{
		final WorldView worldView = MenuClicks.worldView();
		when(client.getWorldView(anyInt())).thenReturn(worldView);
		assertPassageBlocked(ObjectID.DITCH_WILDERNESS_COVER, 3087, 3521, 3087, 3520);
		assertPassageBlocked(ObjectID.WILDINLEVER, 2561, 3311, 2562, 3311);
		assertPassageBlocked(ObjectID.EDGEVILLE_WILDY_LEVER, 3090, 3475, 3090, 3475);
		assertPassageBlocked(ObjectID.MAGEARENA_LEVER_FROM_CELLAR, 2539, 4712, 2539, 4712);
		assertPassageBlocked(ObjectID.CORP_CAVE_EXIT, 2963, 4254, 2966, 4252);
		assertPassageBlocked(ObjectID.WILDY_HUB_ENTRY_BARRIER, 3123, 3629, 3123, 3629);
		assertPassageBlocked(ObjectID.TROLLHEIM_WILDY_CLIMB_ROCKS, 2916, 3672, 2915, 3672);
		assertPassageBlocked(ObjectID.GODWARS_CLIMBING_ROCKS_PLAIN_DOWN, 2943, 3768, 2942, 3768);
		assertPassageBlocked(ObjectID.ZANARISMAGICDOOR, 2874, 9750, 2873, 9750);
		assertPassageBlocked(ObjectID.MEMBERGATEL, 3131, 9917, 3131, 9917);
	}

	/** Checks that going through is blocked over the limit, but not at the limit or inside the Wilderness. */
	private void assertPassageBlocked(int objectId, int objectX, int objectY, int playerX, int playerY)
	{
		final String description = "Object " + objectId;
		final WorldPoint object = new WorldPoint(objectX, objectY, 0);
		when(player.getWorldLocation()).thenReturn(new WorldPoint(playerX, playerY, 0));
		riskSkulled(LIMIT);
		assertFalse(description, isBlocked(MenuClicks.objectAt(objectId, object)));
		riskSkulled(LIMIT + 1);
		assertTrue(description, isBlocked(MenuClicks.objectAt(objectId, object)));
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(1);
		assertFalse(description, isBlocked(MenuClicks.objectAt(objectId, object)));
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(0);
	}

	@Test
	public void nexusDefaultFollowsTheLimitAndTheWilderness()
	{
		riskSkulled(LIMIT);
		assertFalse(isBlocked(useNexusDefault()));
		riskSkulled(LIMIT + 1);
		assertTrue(isBlocked(useNexusDefault()));
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(1);
		assertFalse(isBlocked(useNexusDefault()));
	}

	private static MenuOptionClicked useNexusDefault()
	{
		return MenuClicks.nexusDefault(ObjectID.POH_NEXUS_PORTAL_3, "Ghorrock");
	}

	@Test
	public void saysWhyInChat()
	{
		riskSkulled(3_200_000);
		assertTrue(isBlocked(breakTablet()));
		assertEquals("Wilderness Risk: entry blocked. Risking 3.2M, limit is 1M.", sentMessage());
	}

	@Test
	public void allowsRiskAtTheLimitWithoutAMessage()
	{
		riskSkulled(LIMIT);
		assertFalse(isBlocked(breakTablet()));
		verify(chatMessageManager, never()).queue(any());
	}

	@Test
	public void doesNothingWhenTurnedOff()
	{
		riskSkulled(LIMIT + 1);
		when(config.blockEntry()).thenReturn(false);
		assertFalse(isBlocked(breakTablet()));
	}

	@Test
	public void neverBlocksInsideTheWilderness()
	{
		riskSkulled(LIMIT + 1);
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(1);
		assertFalse(isBlocked(breakTablet()));
		assertFalse(isBlocked(MenuClicks.worn(ItemID.WILDERNESS_SWORD_ELITE, 2)));
		assertFalse(isBlocked(MenuClicks.component(InterfaceID.MagicSpellbook.TELEPORT_CEMETERY, 1)));
	}

	@Test
	public void allowsSafeClicksOverTheLimit()
	{
		riskSkulled(LIMIT + 1);
		assertFalse(isBlocked(MenuClicks.inventory(ItemID.POH_TABLET_VARROCKTELEPORT, 2)));
		assertFalse(isBlocked(MenuClicks.inventory(ItemID.TABLET_ANNAKARL, 7)));
	}

	@Test
	public void keptItemsAreNotRisked()
	{
		riskSkulled(LIMIT + 1);
		when(player.getSkullIcon()).thenReturn(SkullIcon.NONE);
		assertFalse(isBlocked(breakTablet()));

		when(config.assumeSkulled()).thenReturn(true);
		assertTrue(isBlocked(breakTablet()));
	}

	@Test
	public void protectItemKeepsOneItem()
	{
		riskSkulled(LIMIT + 1);
		when(client.getVarbitValue(VarbitID.PRAYER_PROTECTITEM)).thenReturn(1);
		assertFalse(isBlocked(breakTablet()));
	}

	@Test
	public void highRiskWorldKeepsNothing()
	{
		riskSkulled(LIMIT + 1);
		when(player.getSkullIcon()).thenReturn(SkullIcon.NONE);
		when(client.getVarbitValue(VarbitID.PRAYER_PROTECTITEM)).thenReturn(1);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.HIGH_RISK));
		assertTrue(isBlocked(breakTablet()));
	}

	@Test
	public void lockedItemCountsItsRepairCostAboveLevel20()
	{
		// 225K up to level 20 and 500K above it, so only the higher cost is over the limit.
		when(config.blockThreshold()).thenReturn(499_999);
		carry(new Item(ItemID.INFERNAL_CAPE_TROUVER, 1));
		assertTrue(isBlocked(breakTablet()));
	}

	@Test
	public void uncheckedLootingBagAloneDoesNotBlock()
	{
		when(config.blockThreshold()).thenReturn(0);
		carry(new Item(ItemID.LOOTING_BAG, 1));
		assertFalse(isBlocked(breakTablet()));

		when(itemManager.getItemPrice(ItemID.NATURERUNE)).thenReturn(0L);
		assertFalse(isBlocked(breakTablet()));
	}

	@Test
	public void unloadedPricesBlockUnlessEverythingIsKept()
	{
		when(itemManager.getItemPrice(ItemID.NATURERUNE)).thenReturn(0L);
		carry(new Item(VALUABLE, 3));
		assertFalse(isBlocked(breakTablet()));

		carry(new Item(VALUABLE, 4));
		assertTrue(isBlocked(breakTablet()));
		assertEquals("Wilderness Risk: entry blocked. Item prices haven't loaded, so risk is unknown.", sentMessage());
	}

	@Test
	public void blockedClickDoesNotReachLootingBagTracking()
	{
		riskSkulled(LIMIT + 1);
		assertTrue(isBlocked(breakTablet()));
		// Looting bag tracking reads the tick for every click it handles.
		verify(client, never()).getTickCount();

		when(config.blockEntry()).thenReturn(false);
		assertFalse(isBlocked(breakTablet()));
		verify(client, atLeastOnce()).getTickCount();
	}

	@Test
	public void ignoresClicksThatAnotherPluginConsumed()
	{
		riskSkulled(LIMIT + 1);
		final MenuOptionClicked event = breakTablet();
		event.consume();
		plugin.onMenuOptionClicked(event);
		verify(chatMessageManager, never()).queue(any());
		verify(client, never()).getTickCount();
	}

	@Test
	public void overlayStillUsesTheActualWildernessLevel()
	{
		final Widget level = mock(Widget.class);
		when(client.getWidget(InterfaceID.PvpIcons.WILDERNESSLEVEL)).thenReturn(level);
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(1);
		when(config.tier2Threshold()).thenReturn(Integer.MAX_VALUE);
		when(config.tier3Threshold()).thenReturn(Integer.MAX_VALUE);
		when(config.tier4Threshold()).thenReturn(Integer.MAX_VALUE);
		when(config.tier5Threshold()).thenReturn(Integer.MAX_VALUE);
		carry(new Item(ItemID.INFERNAL_CAPE_TROUVER, 1));

		when(level.getText()).thenReturn("Level: 20");
		plugin.onGameTick(new GameTick());
		assertEquals(225_000, plugin.getRisk());

		when(level.getText()).thenReturn("Level: 21");
		plugin.onGameTick(new GameTick());
		assertEquals(500_000, plugin.getRisk());
	}
}
