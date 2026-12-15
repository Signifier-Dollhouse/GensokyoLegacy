package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import net.minecraft.server.MinecraftServer;

import java.util.Arrays;
import java.util.UUID;

/**
 * Kappa automation view: every slot maps to open storage, so no other list is ever touched.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class KappaBackpackItemHandler extends BackpackItemHandler {

	private static final BackpackSection[] SLOTS = new BackpackSection[BackpackSection.OPEN.size];

	static {
		Arrays.fill(SLOTS, BackpackSection.OPEN);
	}

	public KappaBackpackItemHandler(MinecraftServer server, UUID id) {
		super(server, id, SLOTS);
	}

}
