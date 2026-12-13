package com.wildernessrisk;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.SkullIcon;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;
import net.runelite.client.util.QuantityFormatter;

/**
 * Draws the risk tier skull above the local player's head, stacked above any
 * real head icons (PK skull, overhead prayer) so they don't overlap.
 */
class RiskOverlay extends Overlay
{
	// Height above the model at which the first icon sits. Tweak if it clips the head.
	private static final int BASE_Z_OFFSET = 40;
	private static final int ICON_GAP = 2;

	private final Client client;
	private final WildernessRiskPlugin plugin;
	private final TooltipManager tooltipManager;

	@Inject
	RiskOverlay(Client client, WildernessRiskPlugin plugin, TooltipManager tooltipManager)
	{
		this.client = client;
		this.plugin = plugin;
		this.tooltipManager = tooltipManager;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		final RiskTier tier = plugin.getTier();
		final BufferedImage image = plugin.getSkullImage();
		final Player local = client.getLocalPlayer();
		if (tier == null || image == null || local == null)
		{
			return null;
		}

		final Point base = local.getCanvasImageLocation(image, local.getLogicalHeight() + BASE_Z_OFFSET);
		if (base == null)
		{
			return null;
		}

		// Move up past the game's own head icons so ours sits on top of the stack.
		int nativeIcons = 0;
		if (local.getSkullIcon() != SkullIcon.NONE)
		{
			nativeIcons++;
		}
		if (local.getOverheadIcon() != null)
		{
			nativeIcons++;
		}
		final int y = base.getY() - nativeIcons * (image.getHeight() + ICON_GAP);
		final Point imageLoc = new Point(base.getX(), y);

		OverlayUtil.renderImageLocation(graphics, imageLoc, image);

		// Risk amount just above the skull, in the tier colour.
		graphics.setFont(FontManager.getRunescapeSmallFont());
		final String text = QuantityFormatter.quantityToStackSize(plugin.getRisk());
		final int textWidth = graphics.getFontMetrics().stringWidth(text);
		final Point textLoc = new Point(
			imageLoc.getX() + (image.getWidth() - textWidth) / 2,
			imageLoc.getY() - ICON_GAP);
		OverlayUtil.renderTextLocation(graphics, textLoc, text, tier.getColor());

		final Rectangle bounds = new Rectangle(imageLoc.getX(), imageLoc.getY(), image.getWidth(), image.getHeight());
		final Point mouse = client.getMouseCanvasPosition();
		final String tooltip = plugin.getTooltip();
		if (tooltip != null && mouse != null && bounds.contains(mouse.getX(), mouse.getY()))
		{
			tooltipManager.add(new Tooltip(tooltip));
		}

		return null;
	}
}
