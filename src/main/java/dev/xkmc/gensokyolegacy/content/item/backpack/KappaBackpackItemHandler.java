package dev.xkmc.gensokyolegacy.content.item.backpack;

import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/**
 * Kappa automation view: open storage alone, so no other section is ever touched. It composes only
 * the open handler, whose rightmost columns are reserved for fluid tanks.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class KappaBackpackItemHandler extends BackpackItemHandler {

	public KappaBackpackItemHandler(MinecraftServer server, UUID id) {
		super(new OpenSectionHandler(server, id));
	}

}
