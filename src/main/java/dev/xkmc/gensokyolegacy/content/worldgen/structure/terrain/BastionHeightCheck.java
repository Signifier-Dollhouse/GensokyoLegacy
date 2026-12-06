package dev.xkmc.gensokyolegacy.content.worldgen.structure.terrain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.PieceTree;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Bastion rule: the anchor piece (the gate) sits on the terrain and may not deviate more than the tolerance;
 * under every other rigid piece the terrain must stay below {@code ground + tolerance}: the piece may float
 * any distance above it, but may not be buried deeper than the tolerance. {@link #afterPlace} fills the gap and
 * clears terrain above every piece whose top lies below {@code ground + minClearance}, up to that plane.
 */
public record BastionHeightCheck(ResourceLocation anchor, int tolerance, int minClearance,
								 BlockState fill) implements TerrainPredicate {

	public static final ResourceLocation ID = GensokyoLegacy.loc("bastion_height");

	public static final MapCodec<BastionHeightCheck> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			ResourceLocation.CODEC.fieldOf("anchor").forGetter(BastionHeightCheck::anchor),
			Codec.intRange(1, 128).optionalFieldOf("height_tolerance", 4).forGetter(BastionHeightCheck::tolerance),
			Codec.intRange(0, 128).optionalFieldOf("min_clearance", 0).forGetter(BastionHeightCheck::minClearance),
			BlockState.CODEC.optionalFieldOf("fill", Blocks.DIRT.defaultBlockState()).forGetter(BastionHeightCheck::fill)
	).apply(i, BastionHeightCheck::new));

	@Override
	public ResourceLocation type() {
		return ID;
	}

	@Override
	public MapCodec<BastionHeightCheck> codec() {
		return CODEC;
	}

	/**
	 * The one-sided rule depends on which way the footprint faces: only the gate is anchored, and terrain rising
	 * under any other wing fails the fit. The four rotations sample almost disjoint ground, so all four are tried.
	 */
	@Override
	public boolean triesAllRotations() {
		return true;
	}

	@Override
	public boolean needsBeardifier() {
		return true;
	}

	/**
	 * Only the gate blends into the terrain; every other piece opts out, so the Beardifier leaves the gap under
	 * the temple air-only for {@link #afterPlace} to fill.
	 */
	@Nullable
	@Override
	public TerrainAdjustment beardAdjustment(PoolElementStructurePiece piece) {
		return anchor.equals(PieceTree.templateId(piece.getElement()))
				? TerrainAdjustment.BEARD_THIN : TerrainAdjustment.NONE;
	}

	@Override
	public FitResult fit(TerrainFit fit) {
		PieceTree tree = fit.tree();
		int sea = fit.seaLevel();
		int anchor = tree.findPiece(this.anchor);
		if (anchor < 0) {
			return FitResult.fail();
		}
		if (!tree.isRigid(anchor) || !tree.isRigid(0) || tree.rigidRootOf(anchor) != tree.rigidRootOf(0)) {
			return FitResult.fail();
		}
		int[] gate = fit.ring(tree.piece(anchor).getBoundingBox());
		int min = TerrainFit.min(gate), max = TerrainFit.max(gate);
		for (int h : gate) {
			if (h <= sea) {
				return FitResult.fail();
			}
		}
		// spawn is the anchor ring midpoint, so |h - spawn| <= t is exactly max - min <= 2 * t.
		int spawn = (min + max) / 2;
		int delta = tree.shiftRigidGroupToGround(anchor, spawn);
		for (int h : gate) {
			if (Math.abs(h - spawn) > tolerance) {
				return FitResult.fail();
			}
		}
		for (int i = 0; i < tree.size(); i++) {
			if (!tree.isRigid(i) || i == anchor) continue;
			BoundingBox b = tree.piece(i).getBoundingBox();
			int h = fit.height((b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2);
			if (h <= sea) {
				return FitResult.fail();
			}
			int g = tree.groundOf(i);
			// Floating is free (the fill closes the gap); only burial fails, with the same sampling slack.
			if (h >= g + tolerance) {
				return FitResult.fail();
			}
		}
		return FitResult.pass(delta);
	}

	/**
	 * Only the root and the anchor gate must sit in the target biome: the wings may cross into a neighbouring
	 * biome, so a temple on the barrens' edge is not rejected for reaching outside it.
	 */
	@Override
	public List<BoundingBox> biomeBoxes(PieceTree tree) {
		int anchor = tree.findPiece(this.anchor);
		BoundingBox root = tree.piece(0).getBoundingBox();
		if (anchor < 0 || anchor == 0) {
			return List.of(root);
		}
		return List.of(root, tree.piece(anchor).getBoundingBox());
	}

	/**
	 * Clears terrain above a piece whose box top lies below the anchor's {@code ground + minClearance}, up to that
	 * clearance plane. A template's saved air clears terrain inside its own box, so only terrain above the top can
	 * cover it; the fit bounds burial at piece centres only, not at the edges. Scanning stops at the first position
	 * inside another piece, so the cut never removes structure blocks. Each piece tests only the boxes that overlap
	 * its xz footprint and reach into the clearance band, not all pieces per block.
	 */
	private void clearAbove(WorldGenLevel level, BoundingBox chunk, PiecesContainer pieces, int groundY) {
		if (minClearance <= 0) {
			return;
		}
		int clearTop = Math.min(chunk.maxY(), groundY + minClearance);
		List<StructurePiece> all = pieces.pieces();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (StructurePiece p : all) {
			if (!(p instanceof PoolElementStructurePiece pool)) {
				continue;
			}
			BoundingBox b = pool.getBoundingBox();
			int from = b.maxY() + 1;
			if (from > clearTop) {
				continue;
			}
			int x0 = Math.max(b.minX(), chunk.minX()), x1 = Math.min(b.maxX(), chunk.maxX());
			int z0 = Math.max(b.minZ(), chunk.minZ()), z1 = Math.min(b.maxZ(), chunk.maxZ());
			List<BoundingBox> blockers = blockersOf(pool, all, x0, z0, x1, z1, from, clearTop);
			for (int x = x0; x <= x1; x++) {
				for (int z = z0; z <= z1; z++) {
					for (int y = from; y <= clearTop; y++) {
						cursor.set(x, y, z);
						if (isInsideAny(blockers, cursor)) {
							break;
						}
						if (!level.isEmptyBlock(cursor)) {
							level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
			}
		}
	}

	/**
	 * Boxes of the other pieces that share the xz region and reach into {@code [from, clearTop]}; a box outside
	 * either range can never contain a cleared position.
	 */
	private static List<BoundingBox> blockersOf(StructurePiece self, List<StructurePiece> all,
												int x0, int z0, int x1, int z1, int from, int clearTop) {
		List<BoundingBox> ans = new ArrayList<>();
		for (StructurePiece other : all) {
			if (other == self) {
				continue;
			}
			BoundingBox o = other.getBoundingBox();
			if (o.maxY() < from || o.minY() > clearTop || !o.intersects(x0, z0, x1, z1)) {
				continue;
			}
			ans.add(o);
		}
		return ans;
	}

	private static boolean isInsideAny(List<BoundingBox> boxes, BlockPos pos) {
		for (BoundingBox box : boxes) {
			if (box.isInside(pos)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Vanilla-mansion fill: from the anchor group's bottom layer down to the first non-air block, air only.
	 * The scan is bounded only by the build height, because a piece may float any distance.
	 */
	@Override
	public void afterPlace(WorldGenLevel level, BoundingBox chunk, PiecesContainer pieces) {
		int groundY = Integer.MIN_VALUE;
		for (StructurePiece p : pieces.pieces()) {
			if (p instanceof PoolElementStructurePiece pool
					&& anchor.equals(PieceTree.templateId(pool.getElement()))) {
				groundY = PieceTree.groundOf(pool);
				break;
			}
		}
		if (groundY == Integer.MIN_VALUE) {
			return;
		}
		clearAbove(level, chunk, pieces, groundY);
		int top = groundY - 1;
		int minBuild = level.getMinBuildHeight();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int x = chunk.minX(); x <= chunk.maxX(); x++) {
			for (int z = chunk.minZ(); z <= chunk.maxZ(); z++) {
				cursor.set(x, top, z);
				if (level.isEmptyBlock(cursor) || !pieces.isInsidePiece(cursor)) {
					continue;
				}
				for (int y = top - 1; y > minBuild; y--) {
					cursor.setY(y);
					if (!level.isEmptyBlock(cursor)) {
						break;
					}
					level.setBlock(cursor, fill, 2);
				}
			}
		}
	}

}
