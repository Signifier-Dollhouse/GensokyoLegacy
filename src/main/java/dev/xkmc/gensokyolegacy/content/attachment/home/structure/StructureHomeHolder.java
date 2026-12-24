package dev.xkmc.gensokyolegacy.content.attachment.home.structure;

import dev.xkmc.gensokyolegacy.content.attachment.home.core.*;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.InteriorRoom;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.PieceConfig;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.StructureConfig;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.StructureInterior;
import dev.xkmc.gensokyolegacy.content.attachment.index.StructureKey;
import dev.xkmc.gensokyolegacy.content.client.structure.StructureBoundUpdateToClient;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.l2serial.network.RecordPacketBase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.Registries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;

public record StructureHomeHolder(
		ServerLevel level, LevelChunk chunk, StructureKey key,
		StructureConfig config, StructureAttachment attachment, StructureHomeData data
) implements IFixableHomeHolder {

	@Nullable
	public static StructureHomeHolder of(ServerLevel level, StructureKey key) {
		if (!level.isLoaded(key.pos())) return null;
		var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key.getStructure());
		if (structure.isEmpty()) return null;
		var config = GLMeta.STRUCTURE_DATA.get(level.registryAccess(), structure.get());
		if (config == null) {
			LinkedHashSet<EntityType<?>> entities = new LinkedHashSet<>();
			entities.add(GLEntities.CIRNO.get());
			//TODO 结构自定义
			config = new StructureConfig(entities, new LinkedHashMap<>(),
					new ArrayList<>(List.of(new PieceConfig("root"))),
					null, null, null);
		}
		var chunk = level.getChunkAt(key.pos());
		var att = GLMeta.STRUCTURE.type().getOrCreate(chunk);
		var home = att.data.computeIfAbsent(key, k -> new StructureHomeData());
		return new StructureHomeHolder(level, chunk, key, config, att, home);
	}

	public boolean isValid() {
		return level.isLoaded(key.pos()) && data.checkInit(this);
	}

	@Override
	public boolean supportEntity(EntityType<?> type) {
		return config().entities().contains(type);
	}

	public boolean isInRoom(BlockPos pos) {
		if (!data.checkInit(this)) return false;
		return data.isInRoom(config, pos);
	}

	@Nullable
	public Vec3 getRandomPosInRoom(YoukaiEntity e) {
		if (!data.checkInit(this)) return null;
		return HomeSearchUtil.getRandomPos(roomBoundsFor(e), e, ans -> !config.isOutside(e.level(), ans));
	}

	/**
	 * Volume-weighted sampler over the rooms this entity may pick: private rooms only for their
	 * owner, everything else for anyone. Routing is unaffected, so pass-by stays allowed.
	 */
	private MultiStructureBound roomBoundsFor(YoukaiEntity e) {
		List<BoundingBox> allowed = new ArrayList<>();
		for (var room : data.getRooms(config)) {
			if (room.owner() == null || room.owner() == e.getType())
				allowed.add(room.bound());
		}
		// degenerate data (all rooms private to others): keep the old union behaviour
		return allowed.isEmpty() ? data.getRoomBounds(config) : MultiStructureBound.of(allowed);
	}

	@Nullable
	public Vec3 getRandomPosInBound(YoukaiEntity e) {
		if (!data.checkInit(this)) return null;
		var rooms = data.getRooms(config);
		var roof = getRoofBound();
		EntityType<?> type = e.getType();
		return HomeSearchUtil.getRandomPos(data.getTotalBound(), e,
				ans -> !inForeignRoom(rooms, type, ans) && (roof == null || !roof.isRoof(ans)));
	}

	private static boolean inForeignRoom(List<InteriorRoom> rooms, EntityType<?> type, BlockPos pos) {
		for (var room : rooms) {
			if (room.owner() == null || room.owner() == type) continue;
			if (room.bound().isInside(pos)) return true;
		}
		return false;
	}

	@Nullable
	public BlockPos getBlockAround(HomeBlockKind kind, BlockPos pos) {
		if (!data.checkInit(this)) return null;
		return data.getBlockAround(kind, this, pos);
	}

	@Nullable
	public RoofBound getRoofBound() {
		if (!data.checkInit(this)) return null;
		return new RoofBound(data.getPieceBounds(), data.getRoomBounds(config)::isInside, data.getHouseBounds(config));
	}

	public StructureInterior getInterior() {
		if (!data.checkInit(this)) return StructureInterior.empty();
		return data.getInterior(config);
	}

	@Nullable
	public BoundingBox getRoomUnion() {
		if (!data.checkInit(this)) return null;
		return data.getRoomBounds(config).union();
	}

	@Nullable
	public BlockPos getWanderCenter() {
		if (!data.checkInit(this)) return null;
		var box = data.getTotalBound();
		return box.getCenter();
	}

	public int getWanderBaseRadius() {
		if (!data.checkInit(this)) return 0;
		var box = data.getTotalBound();
		return Math.min(box.getXSpan() / 2, box.getZSpan() / 2);
	}

	public void tick() {
		if (!data.checkInit(this)) return;
		data.tick(this);
	}

	public List<BlockFix> popFix(int count, FixStage stage) {
		if (!data.checkInit(this)) return List.of();
		return data.popFix(count, stage);
	}

	public int doFix(int count, FixStage stage) {
		if (!data.checkInit(this)) return 0;
		var list = data.popFix(count, stage);
		for (var e : list) {
			e.fix(level);
		}
		return list.size();
	}

	public boolean isBroken() {
		if (!data.checkInit(this)) return false;
		return data.getBrokenCount() >= PerformanceConstants.COMMAND_PLACE_STEP;
	}

	@Override
	public RecordPacketBase toBoundPacket() {
		return new StructureBoundUpdateToClient(
				key(), data().getTotalBound(),
				data().getHouseBounds(config()).boxes(),
				data().getRoomBounds(config()).boxes(),
				data().getInterior(config)
		);
	}

	@Override
	public RecordPacketBase getUpdatePacket() {
		return data().getAbnormality(key);
	}

}
