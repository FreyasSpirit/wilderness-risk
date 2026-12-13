package com.wildernessrisk;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Run with {@code ./gradlew shadowJar} then {@code java -ea -jar build/libs/wilderness-risk-1.0-all.jar}
 * to launch RuneLite with this plugin loaded.
 */
public class WildernessRiskPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(WildernessRiskPlugin.class);
		RuneLite.main(args);
	}
}
