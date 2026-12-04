package dev.xkmc.gensokyolegacy.content.attachment.home.datamap;

import dev.xkmc.gensokyolegacy.content.attachment.index.StructureKey;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;

public record StructureConfig(
		LinkedHashSet<EntityType<?>> entities,
		LinkedHashMap<EntityType<?>, CharacterVisit> visitors,
		ArrayList<PieceConfig> pieces,
		@Nullable ResourceLocation outsideBlock,
		@Nullable ResourceLocation primaryFix,
		@Nullable ResourceLocation wouldFix
) {

	/**
	 * The root piece is authored first, so its boxes map against the start piece even when the
	 * structure has no template id of its own.
	 */
	public PieceConfig root() {
		return pieces.get(0);
	}

	/**
	 * The config of the structure this home is an instance of, or null when it
	 * has none.
	 */
	@Nullable
	public static StructureConfig of(RegistryAccess access, StructureKey key) {
		return access.registryOrThrow(Registries.STRUCTURE).getHolder(key.getStructure())
				.map(h -> GLMeta.STRUCTURE_DATA.get(access, h)).orElse(null);
	}

	/**
	 * How the given character is allowed to visit this structure, or null when it
	 * never visits.
	 */
	@Nullable
	public static CharacterVisit visitOf(RegistryAccess access, StructureKey key, EntityType<?> guest) {
		var config = of(access, key);
		return config == null ? null : config.visitors().get(guest);
	}

	public static Builder builder() {
		return new Builder();
	}

	public boolean isOutside(Level level, BlockPos ans) {
		if (level.canSeeSky(ans)) return true;
		if (outsideBlock == null) return false;
		BlockState floor = level.getBlockState(ans.below());
		BlockState on = level.getBlockState(ans);
		TagKey<Block> key = TagKey.create(Registries.BLOCK, outsideBlock);
		return floor.is(key) || on.is(key);
	}

	public boolean isPrimary(BlockState state) {
		return is(primaryFix, state);
	}

	public boolean wouldFix(BlockState state) {
		return is(wouldFix, state);
	}

	private boolean is(@Nullable ResourceLocation tag, BlockState state) {
		if (tag == null) return false;
		TagKey<Block> key = TagKey.create(Registries.BLOCK, tag);
		return state.is(key);
	}

	/**
	 * One character's visit schedule at this structure: a length plus the share of days she shows up
	 * at all. The window itself comes from the structure position, her type and the day (see
	 * {@code VisitTable}), so nothing here is per-day state.
	 *
	 * @param chance  share of days she visits at all, 0..1
	 * @param minStay shortest visit in ticks
	 * @param maxStay longest visit in ticks
	 */
	public record CharacterVisit(float chance, int minStay, int maxStay) {

		public CharacterVisit {
			chance = Mth.clamp(chance, 0f, 1f);
			minStay = Math.max(1, minStay);
			maxStay = Math.max(minStay, maxStay);
		}

		/**
		 * Whether she visits at all today. A daily gate rather than a spawn-time
		 * roll, so the whole schedule stays a pure function of the day seed.
		 */
		public boolean roll(RandomSource rand) {
			return rand.nextFloat() < chance;
		}

		/**
		 * Today's length in ticks, or 0 for no visit, scaled by the global multiplier.
		 * The visit window is capped by the caller, so nothing here needs to know how long a day is.
		 */
		public int rollStay(RandomSource rand, double multiplier) {
			int min = scale(minStay, multiplier);
			int max = scale(maxStay, multiplier);
			return min >= max ? min : min + rand.nextInt(max - min + 1);
		}

		private static int scale(int stay, double multiplier) {
			return Math.max(1, (int) Math.round(stay * Math.max(0, multiplier)));
		}
	}

	public static class Builder {

		@Nullable
		ResourceLocation outSideBlock, primaryFix, wouldFix;

		LinkedHashSet<EntityType<?>> entities = new LinkedHashSet<>();
		LinkedHashMap<EntityType<?>, CharacterVisit> visitors = new LinkedHashMap<>();
		List<BoundingBox> rooms = new ArrayList<>();
		StructureInterior interior = StructureInterior.empty();
		List<BoundingBox> house = new ArrayList<>();
		List<PieceConfig> pieces = new ArrayList<>();

		public Builder house(List<BoundingBox> house) {
			this.house = new ArrayList<>(house);
			return this;
		}

		/**
		 * Bounds on a separate jigsaw piece, in that piece's template-local coordinates.
		 */
		public Builder piece(String part, StructureInterior interior, List<BoundingBox> house) {
			pieces.add(new PieceConfig(part, new ArrayList<>(), interior, new ArrayList<>(house)));
			return this;
		}

		/**
		 * Legacy room boxes and house boxes on a separate jigsaw piece.
		 */
		public Builder piece(String part, List<BoundingBox> rooms, List<BoundingBox> house) {
			pieces.add(new PieceConfig(part, new ArrayList<>(rooms), StructureInterior.empty(), new ArrayList<>(house)));
			return this;
		}

		public Builder rooms(List<BoundingBox> rooms) {
			this.rooms = new ArrayList<>(rooms);
			return this;
		}

		public Builder interior(StructureInterior interior) {
			this.interior = interior;
			return this;
		}

		public Builder outside(TagKey<Block> tag) {
			this.outSideBlock = tag.location();
			return this;
		}

		public Builder primary(TagKey<Block> tag) {
			this.primaryFix = tag.location();
			return this;
		}

		public Builder wouldFix(TagKey<Block> tag) {
			this.wouldFix = tag.location();
			return this;
		}


		public void addEntity(EntityType<?> type) {
			entities.add(type);
		}

		/**
		 * Let the given character visit this structure on a share of days.
		 */
		public Builder visit(EntityType<?> guest, float chance, int minStay, int maxStay) {
			return visit(guest, new CharacterVisit(chance, minStay, maxStay));
		}

		/**
		 * Let the given character visit this structure on a fixed-length visit.
		 */
		public Builder visitor(EntityType<?> guest, int stay) {
			return visit(guest, new CharacterVisit(1f, stay, stay));
		}

		/**
		 * Declare a prebuilt guest slot, as authored on the structure itself.
		 */
		public Builder visit(EntityType<?> guest, CharacterVisit visit) {
			visitors.put(guest, visit);
			return this;
		}

		public StructureConfig build() {
			var all = new ArrayList<PieceConfig>(pieces.size() + 1);
			all.add(new PieceConfig("root", new ArrayList<>(rooms), interior, new ArrayList<>(house)));
			all.addAll(pieces);
			return new StructureConfig(entities, new LinkedHashMap<>(visitors),
					all, outSideBlock, primaryFix, wouldFix);
		}

	}

}
