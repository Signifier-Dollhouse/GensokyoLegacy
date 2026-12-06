package dev.xkmc.gensokyolegacy.content.entity.behavior.module;

import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyAid;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyAttachment;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartySend;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlock;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Mystia's hired party work: the walk in, the spread she is carrying, the grills she stocks, and
 * the walk out. The promise is stored on the character rather than on the party, so it survives
 * her chunk unloading; the party only keeps the UUID and whether it is still waiting.
 *
 * @see "doc/design/item/grill.md"
 */
@SerialClass
public class PartyHelperModule extends AbstractYoukaiModule {

	private static final ResourceLocation ID = GensokyoLegacy.loc("party_helper");

	/**
	 * How long she may take to reach her grill before she is put there, as for a guest who
	 * cannot find her chair.
	 */
	private static final int ARRIVE_TIMEOUT = 600;

	/**
	 * How long she may spend walking away before she is let go regardless; the stop clip is extra.
	 */
	private static final int LEAVE_TIMEOUT = 200;

	/**
	 * Looser than the working spot: she is walking away, not picking anything up.
	 */
	private static final double DEPART_REACH = 2;

	/**
	 * {@code work_end} runs 1.5 s; she holds still at the grill that long so the stop clip plays
	 * before she walks off.
	 */
	private static final int WORK_END_TICKS = 30;

	@SerialField
	private boolean active;

	@SerialField
	private boolean arrived;

	@SerialField
	private boolean leaving;

	@Nullable
	@SerialField
	private BlockPos workPos;

	/**
	 * The middle grill she stands at, which she faces while working.
	 */
	@Nullable
	@SerialField
	private BlockPos workGrill;

	@Nullable
	@SerialField
	private BlockPos leaveDest;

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

	@SerialField
	private long arriveAt;

	@SerialField
	private long leaveAt;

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
	 * Take the job: remember the party, the promised menu and where she is to work.
	 */
	public void begin(ServerLevel level, ChunkPos partyChunk, BlockPos anchor, @Nullable UUID host,
					  List<BlockPos> grills, List<ItemStack> food, BlockPos workPos, BlockPos workGrill) {
		this.active = true;
		this.arrived = false;
		this.leaving = false;
		this.workPos = workPos.immutable();
		this.workGrill = workGrill.immutable();
		this.partyChunk = partyChunk;
		this.anchor = anchor.immutable();
		this.host = host;
		this.grills.clear();
		this.grills.addAll(grills);
		this.food.clear();
		for (var stack : food) this.food.add(stack.copy());
		setLit(level, this.grills, true);
		long now = level.getGameTime();
		this.nextAt = now;
		this.arriveAt = now + ARRIVE_TIMEOUT;
		// the helper activity keeps her from wandering off on the way in; the outfit is on for the
		// whole job, but she only looks like she is working once she is at the grill
		self.setFlag(YoukaiFlags.CATERING, true);
		self.setFlag(YoukaiFlags.HELPING, false);
		self.navCtrl.setWalking();
		self.restrictTo(this.workPos, GLModConfig.SERVER.partyGuestRadius.get());
		BrainUtils.setMemory(self, GLBrains.MEM_HELPER.get(), new GlobalPos(level.dimension(), this.workPos));
	}

	@Override
	public void tickServer() {
		if (!active && !leaving) return;
		if (!(self.level() instanceof ServerLevel sl)) return;
		if (leaving) {
			tickLeave(sl);
			return;
		}
		if (partyChunk == null) {
			release();
			return;
		}
		var party = PartyAttachment.of(sl, partyChunk);
		if (party == null) return;
		// the party may have ended while she was unloaded; put the rest out and walk off
		if (!party.active()) {
			finish(sl);
			return;
		}
		BlockPos focus = arrived ? (grills.isEmpty() ? anchor : grills.getFirst()) : workPos;
		if (focus != null) {
			BrainUtils.setMemory(self, GLBrains.MEM_HELPER.get(), new GlobalPos(sl.dimension(), focus));
		}
		if (!arrived) {
			if (!walkIn(sl)) return;
			arrived = true;
			self.setFlag(YoukaiFlags.HELPING, true);
		}
		holdWorkSpot();
		faceGrill();
		if (!pending()) return;
		long time = sl.getGameTime();
		if (time < nextAt) return;
		nextAt = time + PartyAid.PLACE_INTERVAL;
		// a random dish each time, so the first few placements already show variety
		var live = new ArrayList<Integer>();
		for (int i = 0; i < food.size(); i++)
			if (!food.get(i).isEmpty()) live.add(i);
		if (!live.isEmpty()) {
			int start = sl.getRandom().nextInt(live.size());
			for (int i = 0; i < live.size(); i++) {
				var stack = food.get(live.get((start + i) % live.size()));
				if (!placeOne(sl, grills, stack)) continue;
				party.aidPlaced(PartyAid.serving(stack));
				stack.shrink(1);
				break;
			}
		}
		if (!pending()) party.aidDone();
	}

	/**
	 * Walk her to the working spot. A walk that never closes is worse than a blink, so the
	 * deadline puts her there, as {@code PartyDirectorTask} does for a guest.
	 *
	 * @return whether she is there now
	 */
	private boolean walkIn(ServerLevel level) {
		if (workPos == null) return true;
		if (self.blockPosition().equals(workPos)) {
			stopWalk();
			return true;
		}
		if (level.getGameTime() > arriveAt) {
			stopWalk();
			self.teleportTo(workPos.getX() + 0.5, workPos.getY(), workPos.getZ() + 0.5);
			return true;
		}
		if (BrainUtils.getMemory(self, MemoryModuleType.WALK_TARGET) == null) {
			// closeEnough 0: stopping beside the grill is not standing at it
			BrainUtils.setMemory(self, MemoryModuleType.WALK_TARGET,
					new WalkTarget(Vec3.atCenterOf(workPos), 1, 0));
		}
		return false;
	}

	/**
	 * Keep her on the working block, so a shove cannot drift her away from the grill.
	 */
	private void holdWorkSpot() {
		if (workPos == null) return;
		var at = Vec3.atBottomCenterOf(workPos);
		self.setDeltaMovement(Vec3.ZERO);
		if (self.position().distanceToSqr(at) > 1e-4) self.setPos(at.x, at.y, at.z);
	}

	/**
	 * Keep her turned to the grill she works at. The body is set directly because a look target
	 * only turns the head; the look target is skipped while talking, so she can face the player.
	 */
	private void faceGrill() {
		if (workGrill == null) return;
		float yaw = (float) (Mth.atan2(workGrill.getZ() + 0.5 - self.getZ(),
				workGrill.getX() + 0.5 - self.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		self.setYRot(yaw);
		self.setYBodyRot(yaw);
		if (self.getModule(TalkModule.class).map(TalkModule::isTalking).orElse(false)) return;
		BrainUtils.setMemory(self, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(workGrill));
	}

	/**
	 * Put out everything she still carries, settle the quest, and walk off like a summoned guest.
	 * Safe to call more than once.
	 */
	public void finish(ServerLevel level) {
		if (!active) return;
		setLit(level, grills, false);
		dump(level);
		PartyAid.complete(level, host, self);
		active = false;
		leaving = true;
		// the outfit stays on for the walk out; only the work clip ends here
		self.setFlag(YoukaiFlags.HELPING, false);
		leaveAt = level.getGameTime();
		var table = anchor;
		leaveDest = table == null ? null : PartySend.walkOut(level, table, self.getRandom());
		if (leaveDest == null) {
			release();
			self.discard();
			return;
		}
		BrainUtils.setMemory(self, GLBrains.MEM_HELPER.get(), new GlobalPos(level.dimension(), leaveDest));
	}

	private void tickLeave(ServerLevel level) {
		if (leaveDest == null) {
			release();
			self.discard();
			return;
		}
		// keep the helper activity on her while she walks out, or the schedule would wander her off
		BrainUtils.setMemory(self, GLBrains.MEM_HELPER.get(), new GlobalPos(level.dimension(), leaveDest));
		if (arrived && level.getGameTime() - leaveAt < WORK_END_TICKS) {
			stopWalk();
			holdWorkSpot();
			return;
		}
		if (self.distanceToSqr(Vec3.atCenterOf(leaveDest)) <= DEPART_REACH * DEPART_REACH
				|| level.getGameTime() - leaveAt > LEAVE_TIMEOUT + WORK_END_TICKS) {
			release();
			self.discard();
			return;
		}
		if (BrainUtils.getMemory(self, MemoryModuleType.WALK_TARGET) == null) {
			BrainUtils.setMemory(self, MemoryModuleType.WALK_TARGET,
					new WalkTarget(Vec3.atCenterOf(leaveDest), 1, 2));
		}
	}

	@Override
	public void onKilled() {
		if (!active && !leaving) return;
		if (active && self.level() instanceof ServerLevel sl) {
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

	private static void setLit(ServerLevel level, List<BlockPos> grills, boolean lit) {
		for (var pos : grills) GrillBlock.setLit(level, pos, lit);
	}

	private void stopWalk() {
		BrainUtils.clearMemory(self, MemoryModuleType.WALK_TARGET);
		BrainUtils.clearMemory(self, MemoryModuleType.LOOK_TARGET);
		self.getNavigation().stop();
	}

	private void release() {
		if (self.level() instanceof ServerLevel sl) setLit(sl, grills, false);
		active = false;
		arrived = false;
		leaving = false;
		workPos = null;
		workGrill = null;
		leaveDest = null;
		partyChunk = null;
		anchor = null;
		host = null;
		grills.clear();
		food.clear();
		nextAt = 0;
		arriveAt = 0;
		leaveAt = 0;
		stopWalk();
		BrainUtils.clearMemory(self, GLBrains.MEM_HELPER.get());
		self.setFlag(YoukaiFlags.HELPING, false);
		self.setFlag(YoukaiFlags.CATERING, false);
	}

}
