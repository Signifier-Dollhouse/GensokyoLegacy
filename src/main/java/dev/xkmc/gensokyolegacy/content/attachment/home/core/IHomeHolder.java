package dev.xkmc.gensokyolegacy.content.attachment.home.core;

import dev.xkmc.gensokyolegacy.content.attachment.home.custom.CustomHomeHolder;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.StructureInterior;
import dev.xkmc.gensokyolegacy.content.attachment.home.structure.StructureHomeHolder;
import dev.xkmc.gensokyolegacy.content.attachment.index.StructureKey;
import dev.xkmc.gensokyolegacy.content.entity.youkai.SmartYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.l2serial.network.RecordPacketBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public interface IHomeHolder {

	/**
	 * Find the home structure linked to this entity
	 */
	@Nullable
	static IHomeHolder of(ServerLevel sl, SmartYoukaiEntity entity) {
		var key = StructureKey.of(entity);
		if (key.isEmpty()) return null;
		var ans = StructureHomeHolder.of(sl, key.get());
		if (ans != null) return ans;
		return CustomHomeHolder.of(sl, key.get().pos());
	}

	/**
	 * Find a home structure that contains this particular position in its largest bound.
	 */
	@Nullable
	static IHomeHolder find(ServerLevel sl, BlockPos pos) {
		if (!sl.isLoaded(pos)) return null;

		// First, check for manually created structures in StructureAttachment
		int r = 1;
		for (int ix = -r; ix <= r; ix++) {
			for (int iz = -r; iz <= r; iz++) {
				var chunk = sl.getChunkAt(pos.offset(ix * 16, 0, iz * 16));
				var att = GLMeta.STRUCTURE.type().getOrCreate(chunk);
				for (var pair : att.custom.entrySet()) {
					if (pair.getValue().getTotalBound().isInside(pos)) {
						return new CustomHomeHolder(sl, chunk, StructureKey.custom(sl.dimension(), pair.getKey()), att, pair.getValue());
					}
				}
			}
		}

		// If not found, check for world-generated structures
		var manager = sl.structureManager();
		var map = manager.getAllStructuresAt(pos);
		var reg = sl.registryAccess().registryOrThrow(Registries.STRUCTURE);
		for (var e : map.keySet()) {
			var start = manager.getStructureWithPieceAt(pos, e);
			if (!start.isValid()) continue;
			var id = reg.getHolder(reg.getId(start.getStructure()));
			if (id.isEmpty()) continue;
			if (start.getPieces().isEmpty()) continue;
			var root = start.getPieces().get(0).getLocatorPosition();
			return StructureHomeHolder.of(sl, new StructureKey(id.get().key(), sl.dimension(), root));
		}
		return null;

	}

	/**
	 * Fetch the home structure that is indexed by the key.
	 */
	@Nullable
	static IHomeHolder of(ServerLevel sl, StructureKey key) {
		var ans = StructureHomeHolder.of(sl, key);
		if (ans != null) return ans;
		return CustomHomeHolder.of(sl, key.pos());
	}

	StructureKey key();

	boolean isValid();

	/**
	 * check if a youkai entity is supported by this structure.
	 * Custom structure supports all entities.
	 */
	boolean supportEntity(EntityType<?> type);

	/**
	 * Whether a block pos is inside a room, counting only air: a solid block is not "in room"
	 * for custom structures. To test a solid block, check whether any of its surrounding blocks
	 * are air and in room.
	 */
	boolean isInRoom(BlockPos pos);

	@Nullable
	Vec3 getRandomPosInRoom(YoukaiEntity e);

	@Nullable
	Vec3 getRandomPosInBound(YoukaiEntity e);

	@Nullable
	BlockPos getBlockAround(HomeBlockKind kind, BlockPos pos);

	/**
	 * Roof bounds for random walk targets: positions outside all rooms, inside (or standing on)
	 * the overall structure piece bounds and at least 4 blocks above the nearest house bound's
	 * minY are roofs.
	 */
	record RoofBound(MultiStructureBound structure, Predicate<BlockPos> rooms, MultiStructureBound houses) {

		public boolean isRoof(BlockPos pos) {
			if (!structure.isInside(pos) && !structure.isInside(pos.below())) return false;
			if (rooms.test(pos)) return false;
			int groundY = nearestHouseMinY(pos);
			return groundY != Integer.MAX_VALUE && pos.getY() >= groundY + 4;
		}

		private int nearestHouseMinY(BlockPos pos) {
			long best = Long.MAX_VALUE;
			int groundY = Integer.MAX_VALUE;
			for (var box : houses.boxes()) {
				long dx = Math.max(0, Math.max(box.minX() - pos.getX(), pos.getX() - box.maxX()));
				long dy = Math.max(0, Math.max(box.minY() - pos.getY(), pos.getY() - box.maxY()));
				long dz = Math.max(0, Math.max(box.minZ() - pos.getZ(), pos.getZ() - box.maxZ()));
				long dist = dx * dx + dy * dy + dz * dz;
				if (dist < best) {
					best = dist;
					groundY = box.minY();
				}
			}
			return groundY;
		}

	}

	@Nullable
	RoofBound getRoofBound();

	/**
	 * World-mapped interior room graph, or empty when the structure has none.
	 */
	StructureInterior getInterior();

	@Nullable
	BoundingBox getRoomUnion();

	@Nullable
	BlockPos getWanderCenter();

	int getWanderBaseRadius();


	void tick();

	/**
	 * Get the bound debug packet
	 */
	RecordPacketBase toBoundPacket();

	/**
	 * Get structure fix debug packet
	 */
	RecordPacketBase getUpdatePacket();

}
