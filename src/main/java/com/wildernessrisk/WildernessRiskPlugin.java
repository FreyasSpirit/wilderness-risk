package com.wildernessrisk;

import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ParamID;
import net.runelite.api.Player;
import net.runelite.api.SkullIcon;
import net.runelite.api.WorldType;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.QuantityFormatter;

@Slf4j
@PluginDescriptor(
	name = "Wilderness Risk",
	description = "Shows how much GP you would lose on death in the Wilderness",
	tags = {"wilderness", "wildy", "risk", "pk", "pvp", "skull", "deadman"}
)
public class WildernessRiskPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private WildernessRiskConfig config;

	@Inject
	private ItemManager itemManager;

	@Inject
	private SpriteManager spriteManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private RiskOverlay overlay;

	private final LootingBag lootingBag = new LootingBag();

	// State read by RiskOverlay; tier == null means nothing is drawn.
	@Getter
	private RiskTier tier;

	@Getter
	private BufferedImage skullImage;

	@Getter
	private long risk;

	@Getter
	private String tooltip;

	@Provides
	WildernessRiskConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(WildernessRiskConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		clear();
		lootingBag.forget();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			clear();
		}
		// Not on every state change: LOADING also happens when walking between map regions.
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			lootingBag.forget();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		lootingBag.onContainerChanged(event.getContainerId(), event.getItemContainer());
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		// Before the area check, so checking the bag outside the Wilderness counts too.
		lootingBag.checkForEmptyBag(client);

		// Recalculating every tick keeps up with skull, prayer, item and price changes;
		// it is only ~40 items so it is cheap.
		if (!inDangerousArea() && !(config.showWithClue() && hasClueScroll()))
		{
			clear();
			return;
		}
		update();
	}

	private boolean hasClueScroll()
	{
		final ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (inventory == null)
		{
			return false;
		}

		for (Item item : inventory.getItems())
		{
			if (item.getId() > 0 && isClueScroll(itemManager.getItemComposition(item.getId())))
			{
				return true;
			}
		}
		return false;
	}

	// Same detection the core Clue Scroll plugin uses: the clue param, with a name fallback.
	private static boolean isClueScroll(ItemComposition comp)
	{
		if (comp.getIntValue(ParamID.CLUE_SCROLL) != -1)
		{
			return true;
		}
		final String name = comp.getName();
		return name.startsWith("Clue scroll")
			|| name.startsWith("Challenge scroll")
			|| name.startsWith("Treasure scroll");
	}

	private boolean inDangerousArea()
	{
		if (client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1)
		{
			return true;
		}
		return config.showOnPvpWorlds() && WorldType.isPvpWorld(client.getWorldType());
	}

	private void update()
	{
		final Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}

		final boolean skulled = config.assumeSkulled() || local.getSkullIcon() != SkullIcon.NONE;
		final boolean protectItem = client.getVarbitValue(VarbitID.PRAYER_PROTECTITEM) == 1;
		final boolean highRisk = client.getWorldType().contains(WorldType.HIGH_RISK);
		final int keepCount = RiskCalculator.keptItemCount(skulled, protectItem, highRisk);

		final int wildernessLevel = WildernessLevel.get(client);
		final List<RiskCalculator.Entry> entries = new ArrayList<>();
		final List<RiskCalculator.Entry> alwaysLost = new ArrayList<>();
		final ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		addContainer(entries, alwaysLost, inventory, wildernessLevel);
		addContainer(entries, alwaysLost, client.getItemContainer(InventoryID.WORN), wildernessLevel);

		final boolean hasLootingBag = inventory != null && LootingBag.containsLootingBag(inventory);
		if (hasLootingBag)
		{
			for (Item item : lootingBag.getItems())
			{
				alwaysLost.add(toEntry(item));
			}
		}

		final RiskCalculator.Result result = RiskCalculator.calculate(entries, alwaysLost, keepCount);
		final RiskTier newTier = RiskTier.forRisk(result.getRisk(), config);

		if (newTier != tier || skullImage == null)
		{
			// The sprite can be null for a tick while the cache loads; retried next tick.
			skullImage = getSprite(newTier);
		}
		risk = result.getRisk();
		tooltip = buildTooltip(result, skulled, protectItem, highRisk, hasLootingBag);
		tier = newTier;
	}

	/** Adds the container's items to entries, and locked items and the contents of any rune pouch to alwaysLost. */
	private void addContainer(List<RiskCalculator.Entry> entries, List<RiskCalculator.Entry> alwaysLost,
		ItemContainer container, int wildernessLevel)
	{
		if (container == null)
		{
			return;
		}

		for (Item item : container.getItems())
		{
			if (item.getId() <= 0 || item.getQuantity() <= 0)
			{
				continue;
			}

			if (RunePouch.isRunePouch(item.getId()))
			{
				// The pouch itself is left out: it has no GE price, and as an entry it could
				// wrongly take a kept slot from a valuable item.
				for (Item rune : RunePouch.getRunes(client))
				{
					alwaysLost.add(toEntry(rune));
				}
				continue;
			}

			if (LootingBag.isLootingBag(item.getId()))
			{
				// Never kept, so like the pouch it must not take a kept slot. update() adds its contents.
				continue;
			}

			final RepairCosts.Repair repair = RepairCosts.forItem(item.getId());
			if (repair == null)
			{
				entries.add(toEntry(item));
				continue;
			}

			// Locked items stay with the player without a kept slot, but always need repairing. "Always lost"
			// here means the repair cost.
			(repair.isLocked() ? alwaysLost : entries).add(toEntry(item, repair, wildernessLevel));
		}
	}

	private RiskCalculator.Entry toEntry(Item item)
	{
		final ItemComposition comp = itemManager.getItemComposition(item.getId());
		return new RiskCalculator.Entry(
			comp.getMembersName(),
			item.getQuantity(),
			comp.getHaPrice(),
			itemManager.getItemPrice(item.getId()),
			0,
			false);
	}

	private RiskCalculator.Entry toEntry(Item item, RepairCosts.Repair repair, int wildernessLevel)
	{
		final ItemComposition comp = itemManager.getItemComposition(item.getId());
		return new RiskCalculator.Entry(
			comp.getMembersName(),
			item.getQuantity(),
			comp.getHaPrice(),
			// Not getItemPrice(item): for a locked item that is the price of the parchment and the locking fee,
			// which aren't lost on death.
			repair.getOrnamentKitPrice(itemManager::getItemPrice),
			repair.getCost(wildernessLevel, itemManager::getItemPrice),
			repair.isDestroyedAt(wildernessLevel));
	}

	private BufferedImage getSprite(RiskTier tier)
	{
		// Called on the client thread, so the cache is available.
		return spriteManager.getSprite(tier.getSpriteId(), 0);
	}

	private String buildTooltip(RiskCalculator.Result result, boolean skulled, boolean protectItem, boolean highRisk,
		boolean hasLootingBag)
	{
		final StringBuilder sb = new StringBuilder();
		sb.append("Risk: ").append(QuantityFormatter.formatNumber(result.getRisk())).append(" gp");
		sb.append("</br>Carried: ").append(QuantityFormatter.formatNumber(result.getTotalValue())).append(" gp");
		if (result.getRepairCost() > 0)
		{
			sb.append("</br>Repairs: ").append(QuantityFormatter.formatNumber(result.getRepairCost())).append(" gp");
		}
		if (!result.getDestroyed().isEmpty())
		{
			sb.append("</br>Lost for good: ").append(String.join(", ", result.getDestroyed()));
		}
		sb.append("</br>Skulled: ");
		if (highRisk)
		{
			sb.append("Always (high risk world)");
		}
		else
		{
			sb.append(skulled ? "Yes" : "No");
		}
		sb.append("</br>Protect Item: ");
		if (highRisk)
		{
			sb.append("Disabled (high risk world)");
		}
		else
		{
			sb.append(protectItem ? "On" : "Off");
		}

		if (hasLootingBag)
		{
			sb.append("</br>Looting bag: ")
				.append(lootingBag.isKnown() ? "Counted as last checked" : "Not counted, check it first");
		}

		if (config.showKeptItems() && !result.getKept().isEmpty())
		{
			sb.append("</br>Kept:");
			for (RiskCalculator.Entry e : result.getKept())
			{
				sb.append("</br>- ").append(e.getName())
					.append(" (").append(QuantityFormatter.quantityToStackSize(e.getLossValue())).append(")");
			}
		}
		return sb.toString();
	}

	private void clear()
	{
		tier = null;
		skullImage = null;
		tooltip = null;
		risk = 0;
	}
}
