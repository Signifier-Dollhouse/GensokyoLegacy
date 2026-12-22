package dev.xkmc.gensokyolegacy.content.item.umbrella.data;

public record BorderUmbrellaUnlock(boolean travelUnlocked, boolean captureUnlocked) {

	public static BorderUmbrellaUnlock DEFAULT = new BorderUmbrellaUnlock(false, false);

	public boolean fullyUnlocked() {
		return travelUnlocked && captureUnlocked;
	}
}
