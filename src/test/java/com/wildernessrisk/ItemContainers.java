package com.wildernessrisk;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;

/** Creates item containers for tests. */
final class ItemContainers
{
	private ItemContainers()
	{
	}

	/** Returns a mock container that holds the items. */
	static ItemContainer containerOf(Item... items)
	{
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenReturn(items);
		for (Item item : items)
		{
			when(container.contains(item.getId())).thenReturn(true);
		}
		return container;
	}
}
