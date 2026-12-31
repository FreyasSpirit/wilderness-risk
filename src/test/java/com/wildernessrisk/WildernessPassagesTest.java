package com.wildernessrisk;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.ObjectID;
import org.junit.Before;
import org.junit.Test;

/** Tests which objects lead into the Wilderness. Positions are as logged in game, unless a comment says otherwise. */
public class WildernessPassagesTest
{
	private static final WorldPoint LUMBRIDGE = new WorldPoint(3222, 3218, 0);

	private final Client client = mock(Client.class);
	private final Player player = mock(Player.class);

	@Before
	public void setUp()
	{
		final WorldView worldView = MenuClicks.worldView();
		when(client.getWorldView(anyInt())).thenReturn(worldView);
		when(client.getLocalPlayer()).thenReturn(player);
	}

	private void assertEntry(boolean expected, String description, int objectId, WorldPoint object, WorldPoint from)
	{
		when(player.getWorldLocation()).thenReturn(from);
		final MenuOptionClicked event = MenuClicks.objectAt(objectId, object);
		assertEquals(description, expected, WildernessEntries.isEntry(client, event));
	}

	private static WorldPoint at(int x, int y)
	{
		return new WorldPoint(x, y, 0);
	}

	@Test
	public void oneWayPassagesEnter()
	{
		assertEntry(true, "Ardougne lever", ObjectID.WILDINLEVER, at(2561, 3311), at(2562, 3311));
		assertEntry(true, "Edgeville lever", ObjectID.EDGEVILLE_WILDY_LEVER, at(3090, 3475), at(3088, 3488));
		assertEntry(true, "Mage Arena bank", ObjectID.MAGEARENA_LEVER_FROM_CELLAR, at(2539, 4712), at(2539, 4712));
		assertEntry(true, "Corporeal Beast cave", ObjectID.CORP_CAVE_EXIT, at(2963, 4254), at(2966, 4252));
		assertEntry(true, "Entrana dungeon", ObjectID.ZANARISMAGICDOOR, at(2874, 9750), at(2860, 9754));
		assertEntry(true, "God Wars", ObjectID.GODWARS_CLIMBING_ROCKS_PLAIN_DOWN, at(2943, 3768), at(2935, 3766));
	}

	@Test
	public void leavingFeroxEnclaveEnters()
	{
		assertEntry(true, "East barrier", ObjectID.WILDY_HUB_ENTRY_BARRIER_M, at(3154, 3635), at(3151, 3632));
		assertEntry(true, "North barrier", ObjectID.WILDY_HUB_ENTRY_BARRIER, at(3135, 3639), at(3135, 3630));
	}

	@Test
	public void waysOutAndPassagesLeftOutOnPurposeAreNotEntries()
	{
		assertEntry(false, "Lever out", ObjectID.WILDOUTLEVER, at(3153, 3923), at(3154, 3924));
		assertEntry(false, "Lever to Mage Arena bank", ObjectID.MAGEARENA_LEVER_TO_CELLAR, at(3090, 3956), at(3093, 3957));
		// Blocking the way out of the lair could trap a player who came through the Wilderness.
		assertEntry(false, "King Black Dragon lever", ObjectID.DRAGONKINGOUTLEVER, at(2271, 4680), at(2271, 4680));
		// The confirmation is blocked instead, because Guardians of the Rift uses the altar too.
		assertEntry(false, "Chaos altar portal", ObjectID.CHAOSTEMPLE_EXIT_PORTAL, at(2276, 4847), at(2276, 4848));
		assertEntry(false, "Safe God Wars rocks", ObjectID.GODWARS_CLIMBING_ROCKS_UP, at(2928, 3758), at(2916, 3747));
	}

	@Test
	public void ditchEntersFromTheSafeSideOnly()
	{
		for (int ditch : new int[]{ObjectID.DITCH_WILDERNESS_COVER, ObjectID.DITCH_WILDERNESS_COVER_MEMBERS})
		{
			assertEntry(true, "From far south", ditch, at(3087, 3521), at(3087, 3500));
			assertEntry(true, "From beside it", ditch, at(3063, 3521), at(3069, 3520));
			// These tiles are across the ditch but don't count as inside the Wilderness.
			assertEntry(false, "Back from beside it", ditch, at(3087, 3521), at(3087, 3523));
			assertEntry(false, "Back from a little further", ditch, at(3087, 3521), at(3085, 3525));
		}
	}

	@Test
	public void ditchEntersFromEastToWestBesideTheFortress()
	{
		final int ditch = ObjectID.DITCH_WILDERNESS_COVER;
		assertEntry(true, "West", ditch, at(2996, 3533), at(2998, 3533));
		assertEntry(false, "Back east", ditch, at(2996, 3533), at(2995, 3533));
		// Not logged: from the shape of the map.
		assertEntry(true, "West from the south end", ditch, at(2996, 3530), at(2998, 3521));
		assertEntry(false, "Back over another part of the ditch", ditch, at(2991, 3521), at(2995, 3533));
		assertEntry(false, "East of the safe area", ditch, at(3042, 3521), at(3039, 3523));
	}

	@Test
	public void trollheimRocksEnterOnlyWhenClimbingEast()
	{
		final int rocks = ObjectID.TROLLHEIM_WILDY_CLIMB_ROCKS;
		assertEntry(true, "First climb", rocks, at(2916, 3672), at(2912, 3683));
		// Not logged: the player can stand level with the first rocks, further north.
		assertEntry(true, "First climb, level with it", rocks, at(2916, 3672), at(2916, 3680));
		assertEntry(true, "Second climb", rocks, at(2922, 3672), at(2918, 3672));
		assertEntry(true, "Last climb", rocks, at(2947, 3678), at(2946, 3678));
		assertEntry(false, "Second climb back", rocks, at(2923, 3673), at(2924, 3673));
		assertEntry(false, "First climb back", rocks, at(2917, 3672), at(2921, 3672));
	}

	@Test
	public void edgevilleDungeonGatesEnterOnlyWhenGoingNorth()
	{
		assertEntry(true, "Left gate", ObjectID.MEMBERGATEL, at(3131, 9917), at(3106, 9910));
		assertEntry(true, "Right gate", ObjectID.MEMBERGATER, at(3132, 9917), at(3132, 9917));
		// This tile doesn't count as inside the Wilderness.
		assertEntry(false, "Left gate back", ObjectID.MEMBERGATEL, at(3131, 9917), at(3131, 9918));
		assertEntry(false, "Right gate back", ObjectID.MEMBERGATER, at(3132, 9917), at(3132, 9918));
	}

	@Test
	public void sharedObjectsAreNotEntriesElsewhere()
	{
		for (int objectId : new int[]{
			ObjectID.MEMBERGATEL, ObjectID.MEMBERGATER, ObjectID.ZANARISMAGICDOOR,
			ObjectID.GODWARS_CLIMBING_ROCKS_PLAIN_DOWN})
		{
			assertEntry(false, "Object " + objectId, objectId, LUMBRIDGE, LUMBRIDGE);
		}
	}

	@Test
	public void otherOptionsAreNotEntries()
	{
		when(player.getWorldLocation()).thenReturn(at(3087, 3500));
		for (MenuAction action : new MenuAction[]{MenuAction.EXAMINE_OBJECT, MenuAction.GAME_OBJECT_SECOND_OPTION})
		{
			assertEquals(action.name(), false,
				WildernessEntries.isEntry(client, MenuClicks.object(ObjectID.DITCH_WILDERNESS_COVER, action)));
		}
	}
}
