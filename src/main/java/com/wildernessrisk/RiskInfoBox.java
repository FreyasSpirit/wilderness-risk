package com.wildernessrisk;

import java.awt.Color;
import java.awt.image.BufferedImage;
import lombok.Getter;
import lombok.Setter;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.infobox.InfoBox;
import net.runelite.client.ui.overlay.infobox.InfoBoxPriority;
import net.runelite.client.util.QuantityFormatter;

class RiskInfoBox extends InfoBox
{
	@Getter
	@Setter
	private long risk;

	@Getter
	@Setter
	private RiskTier tier = RiskTier.TIER_1;

	RiskInfoBox(BufferedImage image, Plugin plugin)
	{
		super(image, plugin);
		setPriority(InfoBoxPriority.HIGH);
	}

	@Override
	public String getText()
	{
		return QuantityFormatter.quantityToStackSize(risk);
	}

	@Override
	public Color getTextColor()
	{
		return tier.getColor();
	}
}
