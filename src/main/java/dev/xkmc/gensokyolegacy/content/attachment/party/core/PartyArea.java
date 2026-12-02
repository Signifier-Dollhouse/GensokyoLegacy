package dev.xkmc.gensokyolegacy.content.attachment.party.core;

import dev.xkmc.gensokyolegacy.content.attachment.area.ChunkPosRange;
import dev.xkmc.gensokyolegacy.content.block.deco.seat.ISeatableBlock;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Everything one party occupies, found by walking out from the clicked table. The scan is the
 * unit of "a party": it runs once at send and again on the party's periodic rescan, never per tick.
 *
 * @param anchor      the table block the player clicked
 * @param food        every party-food block laid out for the spread, in walk order
 * @param seats       every seat block the walk reached
 * @param tables      every table block the walk reached
 * @param grills      every grill block the walk reached among the furniture, sorted
 * @param appeal      attraction of {@link #food} counting each food once; scales {@link PartyMath#weight},
 *                    otherwise unused
 * @param fulfillment total hunger in {@link #food}; what the planner budgets and a
 *                    guest's fulfillment is measured against. Unlike {@link #appeal}
 *                    this <b>does</b> scale with what is left on the table. select.md §2.1
 * @see "doc/design/party/area.md"
 */
public record PartyArea(BlockPos anchor, List<BlockPos> food, List<BlockPos> seats,
						List<BlockPos> tables, List<BlockPos> grills, int appeal, int fulfillment) {

	/**
	 * How far the walk reaches around each chair or table: a 9 x 3 x 9 box, centred.
	 */
	private static final int POKE_X = 4;
	private static final int POKE_Y = 1;
	private static final int POKE_Z = 4;

	/**
	 * Every face but the underside, which is the separate "standing on a table" case.
	 */
	private static final Direction[] TOUCHING = {
			Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};

	/**
	 * A safety valve: the distance limit alone allows the better part of a million blocks.
	 */
	private static final int MAX_VISITED = 1 << 16;

	/**
	 * Walks out from the anchor and collects the furniture and the food of one party; the four
	 * rules are in area.md §2. The walk passes only through standable space, furniture extends it
	 * by a box, a dish that is not <i>valid</i> food is dropped, and nothing beyond {@code distance}
	 * or in an unloaded chunk is read at all.
	 */
	public static PartyArea scan(ServerLevel level, BlockPos anchor, int distance) {
		var access = level.registryAccess();
		var food = new ArrayList<BlockPos>();
		var seats = new ArrayList<BlockPos>();
		var tables = new ArrayList<BlockPos>();
		var grills = new ArrayList<BlockPos>();
		int appeal = 0;
		int fulfillment = 0;
		long reach = (long) distance * distance;
		var seen = new HashSet<BlockPos>();
		// The foods already paid for. The dedupe the appeal rule needs can only live
		// here: this is the one walk over the whole spread.
		var counted = new HashSet<ResourceLocation>();
		var queue = new ArrayDeque<BlockPos>();
		queue.add(anchor.immutable());
		while (!queue.isEmpty() && seen.size() < MAX_VISITED) {
			var pos = queue.poll();
			if (!seen.add(pos)) continue;
			if (!within(anchor, pos, reach) || !level.isLoaded(pos)) continue;
			var state = level.getBlockState(pos);
			var furniture = false;
			if (state.is(GLTagGen.PARTY_SEAT)) {
				furniture = true;
				// a two-block chair is furniture on both halves, a seat on the lower one only
				if (isSeatState(state)) seats.add(pos);
			}
			if (state.is(GLTagGen.PARTY_TABLE)) {
				tables.add(pos);
				furniture = true;
			}
			// A grill is furniture too: it need not touch the table, only stand in the same
			// walked space, and it extends the walk so a run of grills stays one party.
			if (state.getBlock() == GLBlocks.GRILL.get()) {
				grills.add(pos);
				furniture = true;
			}
			// Furniture is solid, so the walk stops at one; its box carries it past.
			if (furniture) poke(queue, pos);
			if (PartyFoodValue.isFood(level, pos, state) && isLaidOut(level, pos, state)) {
				// by food, never by block, so the set decides what is new
				var worth = PartyFoodValue.appealPerFood(access, level, pos, state);
				if (!worth.isEmpty()) {
					// A second cake adds no appeal but still feeds seven more guests, so
					// it stays in the spread either way.
					food.add(pos);
					for (var entry : worth) {
						if (counted.add(entry.id())) appeal += entry.appeal();
					}
					fulfillment += PartyFoodValue.totalHunger(level, pos, state);
				}
			}
		}
		grills.sort(ORDER);
		return new PartyArea(anchor.immutable(), food, seats, tables, grills, appeal, fulfillment);
	}

	private static final Comparator<BlockPos> ORDER = Comparator
			.<BlockPos>comparingInt(BlockPos::getX)
			.thenComparingInt(BlockPos::getY)
			.thenComparingInt(BlockPos::getZ);

	/**
	 * The grills set out in the party, sorted. Mystia needs three of them to set up her stall;
	 * they do not have to touch each other, only stand among the party's furniture.
	 */
	public List<BlockPos> grillComponent() {
		return List.copyOf(grills);
	}

	/**
	 * Whether a position is within the scan distance of the anchor.
	 */
	private static boolean within(BlockPos anchor, BlockPos pos, long reach) {
		long dx = pos.getX() - anchor.getX();
		long dy = pos.getY() - anchor.getY();
		long dz = pos.getZ() - anchor.getZ();
		return dx * dx + dy * dy + dz * dz <= reach;
	}

	/**
	 * Whether a block is a chair a guest may sit in. The tag names the <i>block</i>, so both halves
	 * of a large chair carry it and only {@link ISeatableBlock#isSeatPos} tells them apart.
	 */
	public static boolean isSeatState(BlockState state) {
		return state.is(GLTagGen.PARTY_SEAT) && ISeatableBlock.isSeatPos(state);
	}

	/**
	 * Queue the box around one piece of furniture, for the walk to read from.
	 */
	private static void poke(Deque<BlockPos> queue, BlockPos from) {
		for (int dx = -POKE_X; dx <= POKE_X; dx++) {
			for (int dy = -POKE_Y; dy <= POKE_Y; dy++) {
				for (int dz = -POKE_Z; dz <= POKE_Z; dz++) {
					queue.add(new BlockPos(from.getX() + dx, from.getY() + dy, from.getZ() + dz));
				}
			}
		}
	}

	/**
	 * Whether a dish was put out for the party: standing on a table or a chair, or touching a seat
	 * or a table. A chair is a surface too, so a plate on a guest's own seat is budgeted. Shared
	 * with {@code PartyTasks} so a guest can only eat a dish the scan would have counted.
	 * <p>
	 * For state-described food only; containers judge their own placement.
	 */
	public static boolean touchingFurniture(Level level, BlockPos pos) {
		var under = level.getBlockState(pos.below());
		if (under.is(GLTagGen.PARTY_TABLE) || under.is(GLTagGen.PARTY_SEAT)) return true;
		for (var face : TOUCHING) {
			var touching = level.getBlockState(pos.relative(face));
			if (touching.is(GLTagGen.PARTY_TABLE) || touching.is(GLTagGen.PARTY_SEAT)) return true;
		}
		return false;
	}

	/**
	 * Dispatches to the container's own rule where there is one, else {@link #touchingFurniture}:
	 * the rule differs by container, so the handler owns it.
	 */
	public static boolean isLaidOut(Level level, BlockPos pos, BlockState state) {
		var container = PartyFoodHandler.containerOf(state.getBlock());
		return container != null
				? container.isPutOut(level, pos, state)
				: touchingFurniture(level, pos);
	}

	/**
	 * The first solid block under {@code pos}, falling through anything with no collision shape —
	 * what a thing is standing <i>in</i>: a steamer's rack is inside the pot. Bounded, so an empty
	 * shaft does not reach the world bottom.
	 *
	 * @return that block, or null if nothing solid is within {@code maxDrop}
	 */
	@Nullable
	public static BlockPos supportOf(Level level, BlockPos pos, int maxDrop) {
		for (int d = 1; d <= maxDrop; d++) {
			var below = pos.below(d);
			if (!level.isLoaded(below)) return null;
			var state = level.getBlockState(below);
			if (state.getCollisionShape(level, below).isEmpty()) continue;
			return below.immutable();
		}
		return null;
	}

	/**
	 * The mean of the food positions; the chunk containing it owns the party.
	 */
	@Nullable
	public static BlockPos center(List<BlockPos> food) {
		if (food.isEmpty()) return null;
		long x = 0, y = 0, z = 0;
		for (var p : food) {
			x += p.getX();
			y += p.getY();
			z += p.getZ();
		}
		int n = food.size();
		// floorDiv, not /, so a negative-coordinate spread does not bias the centre
		return new BlockPos((int) Math.floorDiv(x, n), (int) Math.floorDiv(y, n), (int) Math.floorDiv(z, n));
	}

	/**
	 * Every chunk the food touches. A party may not overlap another party's.
	 */
	@Nullable
	public static ChunkPosRange touchedChunks(List<BlockPos> food) {
		if (food.isEmpty()) return null;
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (var p : food) {
			minX = Math.min(minX, p.getX());
			maxX = Math.max(maxX, p.getX());
			minY = Math.min(minY, p.getY());
			maxY = Math.max(maxY, p.getY());
			minZ = Math.min(minZ, p.getZ());
			maxZ = Math.max(maxZ, p.getZ());
		}
		return ChunkPosRange.ofBlocks(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
	}

}