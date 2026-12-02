package dev.xkmc.gensokyolegacy.content.entity.behavior.module;

import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyAid;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyAttachment;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlockEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Mystia's hired party work: the spread she is carrying, the grills she stocks, and the clock
 * between placements. The promise is stored on the character rather than on the party, so it
 * survives her chunk unloading; the party only keeps the UUID and whether it is still waiting.
 *
 * @see "doc/design/item/grill.md"
 */
@SerialClass
public class PartyHelperModule extends AbstractYoukaiModule {

	private static final ResourceLocation ID = GensokyoLegacy.loc("party_helper");

	@SerialField
	private boolean active;

	@Nullable
	@SerialField
	private ChunkPos partyChunk;

	@Nullable
	@SerialField
	private BlockPos anchor;

	@Nullable
	@SerialField
	private UUID host;

	@SerialField
	private final ArrayList<BlockPos> grills = new ArrayList<>();

	@SerialField
	private final ArrayList<ItemStack> food = new ArrayList<>();

	@SerialField
	private long nextAt;

	public PartyHelperModule(YoukaiEntity self) {
		super(ID, self);
	}

	public boolean active() {
		return active;
	}

	/**
	 * Whether any promised food has not reached a grill yet.
	 */
	public boolean pending() {
		for (var stack : food) {
			if (!stack.isEmpty()) return true;
		}
		return false;
	}

	/**
	 * Hunger still in her hands, which the party adds to the spread it can see.
	 */
	public int hunger() {
		return PartyAid.hunger(food);
	}

	/**
	 * Take the job: remember the party and the promised menu, and put her to work.
	 */
	public void begin(ServerLevel level, ChunkPos partyChunk, BlockPos anchor, @Nullable UUID host,
					  List<BlockPos> grills, List<ItemStack> food) {
		this.active = true;
		this.partyChunk = partyChunk;
		this.anchor = anchor.immutable();
		this.host = host;
		this.grills.clear();
		this.grills.addAll(grills);
		this.food.clear();
		for (var stack : food) this.food.add(stack.copy());
		this.nextAt = level.getGameTime();
		self.setFlag(YoukaiFlags.HELPING, true);
		self.navCtrl.setWalking();
		BlockPos focus = this.grills.isEmpty() ? anchor : this.grills.getFirst();
		self.restrictTo(focus, GLModConfig.SERVER.partyGuestRadius.get());
	}

	@Override
	public void tickServer() {
		if (!active) return;
		if (!(self.level() instanceof ServerLevel sl)) return;
		if (partyChunk == null) {
			release();
			return;
		}
		var party = PartyAttachment.of(sl, partyChunk);
		if (party == null) return;
		// the party may have ended while she was unloaded; put the rest out and stop
		if (!party.active()) {
			finish(sl);
			self.discard();
			return;
		}
		BlockPos focus = grills.isEmpty() ? anchor : grills.getFirst();
		if (focus != null) {
			BrainUtils.setMemory(self, GLBrains.MEM_HELPER.get(), new GlobalPos(sl.dimension(), focus));
		}
		if (!pending()) return;
		long time = sl.getGameTime();
		if (time < nextAt) return;
		nextAt = time + PartyAid.PLACE_INTERVAL;
		for (var stack : food) {
			if (stack.isEmpty()) continue;
			if (!placeOne(sl, grills, stack)) continue;
			party.aidPlaced(PartyAid.serving(stack));
			stack.shrink(1);
			break;
		}
		if (!pending()) party.aidDone();
	}

	/**
	 * Put out everything she still carries, then settle the quest. Safe to call more than once.
	 */
	public void finish(ServerLevel level) {
		if (!active) return;
		dump(level);
		PartyAid.complete(level, host, self);
		release();
	}

	@Override
	public void onKilled() {
		if (!active) return;
		if (self.level() instanceof ServerLevel sl) {
			dump(sl);
			PartyAid.complete(sl, host, self);
		}
		release();
	}

	private void dump(ServerLevel level) {
		BlockPos fallback = anchor;
		if (fallback == null && !grills.isEmpty()) fallback = grills.getFirst();
		if (fallback == null) fallback = self.blockPosition();
		for (var stack : food) {
			while (!stack.isEmpty()) {
				if (placeOne(level, grills, stack)) {
					stack.shrink(1);
					continue;
				}
				Block.popResource(level, fallback, stack.copy());
				stack.setCount(0);
			}
		}
		food.clear();
	}

	private static boolean placeOne(ServerLevel level, List<BlockPos> grills, ItemStack stack) {
		for (var pos : grills) {
			if (!(level.getBlockEntity(pos) instanceof GrillBlockEntity be)) continue;
			if (be.placeFree(stack)) return true;
		}
		return false;
	}

	private void release() {
		active = false;
		partyChunk = null;
		anchor = null;
		host = null;
		grills.clear();
		food.clear();
		nextAt = 0;
		BrainUtils.clearMemory(self, GLBrains.MEM_HELPER.get());
		self.setFlag(YoukaiFlags.HELPING, false);
	}

}
