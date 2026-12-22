package com.shortestpathhighlight;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class MinigameOverlayTest
{
	private static final WorldPoint HERE = new WorldPoint(3200, 3200, 0);
	private static final WorldPoint FAR = new WorldPoint(2531, 3577, 0);

	private static String minigame(String displayInfo, WorldPoint here)
	{
		return MinigameOverlay.minigame(List.of(new RouteStep(HERE, FAR, null, displayInfo)), here);
	}

	@Test
	public void readsTheMinigame()
	{
		assertEquals("Barbarian Assault", minigame("Barbarian Assault Minigame Teleport", HERE));
		assertEquals("Rat Pits", minigame("Rat Pits Minigame Teleport: 1. Ardougne", HERE));
		assertNull(minigame("Varrock Teleport", HERE));
		assertNull(minigame(null, HERE));
	}

	@Test
	public void onlyWhereItIsUsed()
	{
		assertNull(minigame("Barbarian Assault Minigame Teleport", FAR));
		assertNull(minigame("Barbarian Assault Minigame Teleport", null));
	}
}
