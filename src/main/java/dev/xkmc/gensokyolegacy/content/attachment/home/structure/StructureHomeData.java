package dev.xkmc.gensokyolegacy.content.attachment.home.structure;

import dev.xkmc.gensokyolegacy.content.attachment.home.core.*;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.InteriorNode;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.InteriorRoom;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.PieceConfig;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.StructureConfig;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.StructureInterior;
import dev.xkmc.gensokyolegacy.content.attachment.index.StructureKey;
import dev.xkmc.gensokyolegacy.content.client.structure.StructureInfoUpdateToClient;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.PieceTree;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.core.registries.Registries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

@SerialClass
public class StructureHomeData implements IBlockSearchCache {

	private StructureStart start;
	private StructurePiece piece;
	@Nullable
	private ResourceLocation structureId;
	private StructureCache.Builder cacheBuilder;
	private IntegrityVerifier verifier;

	@SerialField
	private final LinkedHashMap<HomeBlockKind, BlockSearchCache> blocks = new LinkedHashMap<>();
	@SerialField
	private final AbnormalCache abnormal = new AbnormalCache();
	@SerialField
	private StructureCache cache;

	public boolean checkInit(StructureHomeHolder holder) {
		structureId = holder.key().structure();
		if (piece == null) {
			var structure = holder.level().registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(holder.key().getStructure());
			var start = holder.level().structureManager().getStructureWithPieceAt(holder.key().pos(), structure);
			if (start.getStructure() == structure && !start.getPieces().isEmpty()) {
				this.start = start;
				piece = start.getPieces().get(0);
			} else return false;
		}
		return true;
	}

	public void tick(StructureHomeHolder holder) {
		if (piece == null) return;
		if (cache == null) {
			if (cacheBuilder == null) {
				cacheBuilder = new StructureCache.Builder(holder.level(), getHouseBound(holder.config()));
			}
			cacheBuilder.tick();
			if (cacheBuilder.isDone()) {
				cache = cacheBuilder.build();
				holder.chunk().setUnsaved(true);
			}
		} else {
			if (verifier == null) {
				verifier = new IntegrityVerifier(holder, getHouseBound(holder.config()),
						getHouseBounds(holder.config()), getRoomBounds(holder.config()), cache, abnormal);
				if (!verifier.isValid()) {
					// snapshot box changed: drop the cache and the raster-indexed
					// abnormal entries along with it, then rescan from scratch
					cache = null;
					cacheBuilder = null;
					verifier = null;
					abnormal.clear();
					return;
				}
			}
			if (verifier.tick()) {
				holder.chunk().setUnsaved(true);
			}
		}
	}

	public BlockPos getRoot() {
		return piece.getLocatorPosition();
	}

	/**
	 * Bounds of every generated structure piece in this start.
	 */
	public MultiStructureBound getPieceBounds() {
		List<BoundingBox> boxes = new ArrayList<>(start.getPieces().size());
		for (var p : start.getPieces()) boxes.add(p.getBoundingBox());
		return new MultiStructureBound(boxes);
	}

	public boolean isInRoom(StructureConfig config, BlockPos pos) {
		return getRoomBounds(config).isInside(pos);
	}

	public MultiStructureBound getRoomBounds(StructureConfig config) {
		var interior = getInterior(config);
		if (!interior.isEmpty()) {
			List<BoundingBox> boxes = new ArrayList<>();
			for (var room : interior.rooms()) boxes.add(room.bound());
			return new MultiStructureBound(boxes);
		}
		var boxes = new ArrayList<BoundingBox>();
		addLegacyBoxes(boxes, config);
		if (!boxes.isEmpty()) return MultiStructureBound.of(boxes);
		return MultiStructureBound.of(piece.getBoundingBox());
	}

	/**
	 * World-mapped rooms with ownership; legacy room boxes become anonymous public rooms.
	 */
	public List<InteriorRoom> getRooms(StructureConfig config) {
		var interior = getInterior(config);
		if (!interior.isEmpty()) return interior.rooms();
		var boxes = new ArrayList<BoundingBox>();
		addLegacyBoxes(boxes, config);
		List<InteriorRoom> ans = new ArrayList<>(boxes.size());
		for (var box : boxes) ans.add(new InteriorRoom("room_" + ans.size(), box));
		return ans;
	}

	/**
	 * World-mapped interior: room boxes via corner mapping, node positions via single-point mapping.
	 * Every piece is mapped with its own transform; a piece's room indices are shifted past the
	 * rooms already mapped. Empty when no piece has interior data.
	 */
	public StructureInterior getInterior(StructureConfig config) {
		List<InteriorRoom> rooms = new ArrayList<>();
		List<InteriorNode> nodes = new ArrayList<>();
		for (int i = 0; i < config.pieces().size(); i++) {
			var part = pieceOf(config, i);
			if (part == null) continue;
			int offset = rooms.size();
			var mapped = mapInterior(config.pieces().get(i).interior(), part);
			rooms.addAll(mapped.rooms());
			for (var node : mapped.nodes()) {
				nodes.add(new InteriorNode(node.posA(), node.posB(),
						node.roomA() < 0 ? -1 : node.roomA() + offset,
						node.roomB() < 0 ? -1 : node.roomB() + offset));
			}
		}
		return new StructureInterior(new ArrayList<>(rooms), new ArrayList<>(nodes));
	}

	/**
	 * The actual start piece for a config entry: the root is the start's first piece, the rest
	 * are found by their template id suffix.
	 */
	@Nullable
	private StructurePiece pieceOf(StructureConfig config, int index) {
		if (index == 0) return piece;
		return findPiece(config.pieces().get(index).part());
	}

	private void addLegacyBoxes(List<BoundingBox> dest, StructureConfig config) {
		for (int i = 0; i < config.pieces().size(); i++) {
			var piece = pieceOf(config, i);
			if (piece != null) addBoxes(dest, config.pieces().get(i).rooms(), piece);
		}
	}

	private static StructureInterior mapInterior(StructureInterior local, StructurePiece piece) {
		var settings = settingsOf(piece);
		var origin = originOf(piece);
		if (local.isEmpty() || settings == null || origin == null) return StructureInterior.empty();
		List<InteriorRoom> rooms = new ArrayList<>(local.rooms().size());
		for (var room : local.rooms()) {
			rooms.add(new InteriorRoom(room.name(), worldBox(room.bound(), settings, origin), room.owner()));
		}
		List<InteriorNode> nodes = new ArrayList<>(local.nodes().size());
		for (var node : local.nodes()) {
			nodes.add(new InteriorNode(
					worldPos(node.posA(), settings, origin), worldPos(node.posB(), settings, origin),
					node.roomA(), node.roomB()));
		}
		return new StructureInterior(new ArrayList<>(rooms), new ArrayList<>(nodes));
	}

	/**
	 * The piece generated from {@code structureId/<part>}, or null while it is not in the start.
	 */
	@Nullable
	private PoolElementStructurePiece findPiece(String part) {
		if (structureId == null) return null;
		var id = structureId.withSuffix("/" + part);
		for (var p : start.getPieces()) {
			if (p instanceof PoolElementStructurePiece pool && id.equals(PieceTree.templateId(pool.getElement())))
				return pool;
		}
		return null;
	}

	@Nullable
	private static List<BoundingBox> mapRoomBoxes(List<BoundingBox> locals, StructurePiece piece) {
		if (locals.isEmpty()) return null;
		var settings = settingsOf(piece);
		var origin = originOf(piece);
		if (settings == null || origin == null) return null;
		List<BoundingBox> ans = new ArrayList<>(locals.size());
		for (var local : locals) {
			ans.add(worldBox(local, settings, origin));
		}
		return ans;
	}

	private static void addBoxes(List<BoundingBox> dest, List<BoundingBox> locals, StructurePiece piece) {
		var mapped = mapRoomBoxes(locals, piece);
		if (mapped != null) dest.addAll(mapped);
	}

	@Nullable
	private static StructurePlaceSettings settingsOf(StructurePiece piece) {
		if (piece instanceof TemplateStructurePiece template) {
			// map precalculated template-local boxes to world;
			// no scan here, just rotation/mirror/offset coordinate mapping
			return template.placeSettings();
		}
		if (piece instanceof PoolElementStructurePiece pool) {
			// jigsaw pieces are placed with rotation only (mirror NONE,
			// see SinglePoolElement); origin is the template position
			return new StructurePlaceSettings().setRotation(pool.getRotation());
		}
		return null;
	}

	@Nullable
	private static BlockPos originOf(StructurePiece piece) {
		if (piece instanceof TemplateStructurePiece template) return template.templatePosition();
		if (piece instanceof PoolElementStructurePiece pool) return pool.getPosition();
		return null;
	}

	private static BlockPos worldPos(BlockPos local, StructurePlaceSettings settings, BlockPos origin) {
		var w = StructureTemplate.calculateRelativePosition(settings, new BlockPos(local.getX(), local.getY(), local.getZ()));
		return w.offset(origin.getX(), origin.getY(), origin.getZ());
	}

	private static BoundingBox worldBox(BoundingBox local, StructurePlaceSettings settings, BlockPos origin) {
		var corner = new BlockPos.MutableBlockPos();
		int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
		int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
		for (int x : new int[]{local.minX(), local.maxX()})
			for (int y : new int[]{local.minY(), local.maxY()})
				for (int z : new int[]{local.minZ(), local.maxZ()}) {
					var w = StructureTemplate.calculateRelativePosition(settings, corner.set(x, y, z));
					x0 = Math.min(x0, w.getX() + origin.getX());
					y0 = Math.min(y0, w.getY() + origin.getY());
					z0 = Math.min(z0, w.getZ() + origin.getZ());
					x1 = Math.max(x1, w.getX() + origin.getX());
					y1 = Math.max(y1, w.getY() + origin.getY());
					z1 = Math.max(z1, w.getZ() + origin.getZ());
				}
		return new BoundingBox(x0, y0, z0, x1, y1, z1);
	}

	public BoundingBox getHouseBound(StructureConfig config) {
		return getHouseBounds(config).union();
	}

	/**
	 * World-mapped house boxes: the integrity snapshot domain. Cells outside every box (margin
	 * terrain, yard foliage) are never flagged nor fixed. A separate piece is mapped with its own
	 * transform, so a non-rigid connection that shifts it vertically stays covered.
	 */
	public MultiStructureBound getHouseBounds(StructureConfig config) {
		var mapped = new ArrayList<BoundingBox>();
		for (int i = 0; i < config.pieces().size(); i++) {
			var part = pieceOf(config, i);
			if (part != null) addBoxes(mapped, config.pieces().get(i).house(), part);
		}
		if (!mapped.isEmpty()) return MultiStructureBound.of(mapped);
		return MultiStructureBound.of(piece.getBoundingBox());
	}

	public BoundingBox getTotalBound() {
		return start.getBoundingBox().inflatedBy(-12);
	}

	@Override
	public BlockSearchCache cache(HomeBlockKind kind) {
		return blocks.computeIfAbsent(kind, k -> new BlockSearchCache());
	}

	@Nullable
	public BlockPos getBlockAround(HomeBlockKind kind, StructureHomeHolder holder, BlockPos center) {
		return HomeSearchUtil.searchKind(this, kind,
				getRoomBounds(holder.config()), holder.level(), center);
	}

	public List<BlockFix> popFix(int count, FixStage stage) {
		if (verifier == null || !verifier.isValid()) return List.of();
		return verifier.popFix(count, stage);
	}

	public int getBrokenCount() {
		return abnormal.air.size() + abnormal.primary.size() + abnormal.secondary.size();
	}

	public StructureInfoUpdateToClient getAbnormality(StructureKey key) {
		if (cache == null) {
			return new StructureInfoUpdateToClient(key, -1, -1, -1);
		}
		return new StructureInfoUpdateToClient(key,
				abnormal.air.size(), abnormal.primary.size(), abnormal.secondary.size()
		);
	}

}
