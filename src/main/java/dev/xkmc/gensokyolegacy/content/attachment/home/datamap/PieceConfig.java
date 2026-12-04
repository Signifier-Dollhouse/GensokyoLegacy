package dev.xkmc.gensokyolegacy.content.attachment.home.datamap;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;

/**
 * One jigsaw piece's bounds, in that piece's template-local coordinates. A non-rigid connection may
 * place it at a different height than the root, so boxes map with its own position and rotation.
 *
 * @param part template id suffix under the structure, or {@code "root"} for the start piece
 * @see "doc/design/structure/interior.md"
 */
public record PieceConfig(
		String part,
		ArrayList<BoundingBox> rooms,
		StructureInterior interior,
		ArrayList<BoundingBox> house
) {

	public PieceConfig(String part) {
		this(part, new ArrayList<>(), StructureInterior.empty(), new ArrayList<>());
	}

}
