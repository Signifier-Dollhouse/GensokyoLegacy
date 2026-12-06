package dev.xkmc.gensokyolegacy.content.attachment.party.core;

import dev.xkmc.gensokyolegacy.content.entity.behavior.module.PartyHelperModule;
import dev.xkmc.gensokyolegacy.content.entity.characters.mystia.MystiaEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.requirement.PartyAidRequirement;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/**
 * Mystia's paid party aid: a hired Mystia brings a fixed menu, stocks the grills during the party,
 * and dumps what is left when it ends. The quest's started flag is the only record of the hire, so
 * the promise survives a relog and the next party can still collect it.
 *
 * @see "doc/design/item/grill.md"
 */
public final class PartyAid {

	public static final ResourceLocation QUEST = GensokyoLegacy.loc("mystia/party_aid");
	public static final int COST = 16;

	/**
	 * How many of each dish Mystia brings.
	 */
	private static final int COUNT = 4;

	/**
	 * Ticks between two items going onto a grill, so the food appears over the party rather than all at once.
	 */
	public static final int PLACE_INTERVAL = 40;

	private static final Item[] MENU = {
			Items.COOKED_BEEF, Items.COOKED_MUTTON, Items.COOKED_PORKCHOP, Items.BAKED_POTATO,
			Items.COOKED_COD, Items.COOKED_SALMON, GLItems.GRILLED_LAMPREY.get(),
			GLItems.GRILLED_MUSHROOM.get(), GLItems.GRILLED_SQUID.get()
	};

	/**
	 * Whether this player has already paid for aid at the next party.
	 */
	public static boolean hired(ServerPlayer sp) {
		return GLMeta.QUEST.type().getOrCreate(sp).hasStarted(QUEST);
	}

	/**
	 * The promised menu, or empty when she is not hired or fewer than three grills stand in the party.
	 */
	public static List<ItemStack> offer(ServerPlayer sp, List<BlockPos> grills) {
		if (grills.size() < 3 || !hired(sp)) return List.of();
		var ans = new ArrayList<ItemStack>();
		for (var item : MENU) ans.add(new ItemStack(item, COUNT));
		return ans;
	}

	/**
	 * Hunger the promised food will feed. Attraction is added separately by {@link #appeal(List)},
	 * which counts each dish once as if it were already laid out.
	 */
	public static int hunger(List<ItemStack> food) {
		int ans = 0;
		for (var stack : food) ans += hunger(stack);
		return ans;
	}

	/**
	 * Hunger one item of this dish feeds, ignoring the rest of the stack.
	 */
	public static int serving(ItemStack stack) {
		if (stack.isEmpty()) return 0;
		var props = stack.get(DataComponents.FOOD);
		return props == null ? 0 : props.nutrition();
	}

	/**
	 * Hunger the whole stack feeds.
	 */
	public static int hunger(ItemStack stack) {
		return stack.isEmpty() ? 0 : serving(stack) * stack.getCount();
	}

	/**
	 * Attraction of the promised menu, each distinct dish counted once, exactly as the scan
	 * counts food already on the table. Without it a bare table would draw nobody however much
	 * she promised to bring.
	 */
	public static int appeal(List<ItemStack> food) {
		var seen = new HashSet<ResourceLocation>();
		int ans = 0;
		for (var stack : food) {
			var props = stack.get(DataComponents.FOOD);
			if (props == null) continue;
			if (!seen.add(BuiltInRegistries.ITEM.getKey(stack.getItem()))) continue;
			ans += PartyFoodValue.appealOf(props);
		}
		return ans;
	}

	/**
	 * Put her on site at send time with the promised menu in hand. She is a real character with the
	 * {@code PARTY_HELPER} activity, not a frozen prop, so she can still be talked to while she works.
	 */
	public static void deploy(ServerLevel level, PartyAttachment party, List<BlockPos> grills, List<ItemStack> aid) {
		if (aid.isEmpty()) return;
		if (grills.size() < 3) {
			refund(level, party, aid);
			return;
		}
		var anchor = party.liveAnchor();
		faceOutward(level, anchor, grills);
		var grill = middleGrill(grills);
		var work = BlockPos.containing(standBeside(level, grill, outward(anchor, grill)));
		if (!(GLEntities.MYSTIA_LORELEI.get().create(level) instanceof MystiaEntity mystia)) {
			refund(level, party, aid);
			return;
		}
		var module = mystia.getModule(PartyHelperModule.class).orElse(null);
		if (module == null) {
			mystia.discard();
			refund(level, party, aid);
			return;
		}
		var arrival = PartySend.arrivalNear(level, anchor, mystia);
		mystia.setPos(arrival != null ? arrival : work.getCenter());
		mystia.setInvulnerable(true);
		mystia.setPersistenceRequired();
		module.begin(level, party.chunk(), anchor, party.host(), grills, aid, work, grill);
		level.addFreshEntity(mystia);
		party.setHelper(mystia.getUUID());
		party.setHelperActive(true);
	}

	/**
	 * Turn every grill so its front points away from the table, which is how she sets up a stall.
	 */
	private static void faceOutward(ServerLevel level, BlockPos anchor, List<BlockPos> grills) {
		for (var pos : grills) {
			var state = level.getBlockState(pos);
			if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) continue;
			var facing = outward(anchor, pos);
			if (state.getValue(BlockStateProperties.HORIZONTAL_FACING) == facing) continue;
			level.setBlock(pos, state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing), Block.UPDATE_ALL);
		}
	}

	/**
	 * The grill nearest the centre of the run, which is the one she stands behind.
	 */
	private static BlockPos middleGrill(List<BlockPos> grills) {
		double x = 0, y = 0, z = 0;
		for (var pos : grills) {
			x += pos.getX();
			y += pos.getY();
			z += pos.getZ();
		}
		int n = grills.size();
		x /= n;
		y /= n;
		z /= n;
		var ans = grills.getFirst();
		double best = Double.MAX_VALUE;
		for (var pos : grills) {
			double dx = pos.getX() - x;
			double dy = pos.getY() - y;
			double dz = pos.getZ() - z;
			double d = dx * dx + dy * dy + dz * dz;
			if (d < best) {
				best = d;
				ans = pos;
			}
		}
		return ans;
	}

	/**
	 * The horizontal face pointing from the anchor to a grill: the way it should face and the
	 * side Mystia works from.
	 */
	private static Direction outward(BlockPos anchor, BlockPos grill) {
		int dx = grill.getX() - anchor.getX();
		int dz = grill.getZ() - anchor.getZ();
		if (Math.abs(dx) >= Math.abs(dz))
			return dx >= 0 ? Direction.EAST : Direction.WEST;
		return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
	}

	/**
	 * The block just outside the grill, so she works from the far side of the counter rather
	 * than standing on it. Steps past a grill that happens to sit in the way, and never falls
	 * back to the grill's own block.
	 */
	private static Vec3 standBeside(ServerLevel level, BlockPos grill, Direction outward) {
		for (int d = 1; d <= 4; d++) {
			var beside = grill.relative(outward, d);
			if (PartySend.isStandable(level, beside)) return beside.getCenter();
			if (level.getBlockState(beside).getBlock() != GLBlocks.GRILL.get()) break;
		}
		var pos = PartySend.freeSpaceNear(level, grill.relative(outward), 2);
		if (pos != null) return pos;
		pos = PartySend.freeSpaceNear(level, grill, 8);
		if (pos != null) return pos;
		return grill.relative(outward, 4).getCenter();
	}

	/**
	 * End of the party: put out everything still in her hands, then close the quest. Safe to call
	 * more than once, and only does anything for a party she actually worked.
	 */
	public static void finish(ServerLevel level, PartyAttachment party) {
		if (!party.helperActive()) return;
		var helper = findHelper(level, party);
		if (helper != null) {
			var module = helper.getModule(PartyHelperModule.class).orElse(null);
			// she walks off on her own after the dump, like a guest, so no discard here
			if (module != null) module.finish(level);
			else helper.discard();
		} else {
			// her chunk is not loaded: advance the receipt now, the rest settles when she reloads
			complete(level, party.host(), null);
		}
		party.setHelper(null);
		party.setHelperActive(false);
		party.aidDone();
	}

	/**
	 * Finish the hire's quest if the host is reachable. Called by the helper at party end, so an
	 * unloaded helper completes it when she comes back rather than losing the work.
	 */
	public static void complete(ServerLevel level, @Nullable UUID host, @Nullable YoukaiEntity helper) {
		if (host == null) return;
		if (!(level.getPlayerByUUID(host) instanceof ServerPlayer sp)) return;
		var holder = level.registryAccess().holder(ResourceKey.create(CodecRegistry.Keys.QUEST, QUEST));
		if (holder.isEmpty()) return;
		var quests = GLMeta.QUEST.type().getOrCreate(sp);
		var data = quests.getData(QUEST);
		if (!data.started) return;
		boolean changed = false;
		for (var entry : holder.get().value().requirements().entrySet()) {
			if (entry.getValue() instanceof PartyAidRequirement) {
				int max = entry.getValue().getMaxProgress();
				if (data.progress.getOrDefault(entry.getKey(), 0) < max) {
					data.progress.put(entry.getKey(), max);
					changed = true;
				}
			}
		}
		if (helper != null) quests.complete(sp, holder.get(), helper);
		if (changed) sp.sendSystemMessage(GLLang.Party.AID_DONE.get());
	}

	/**
	 * The hire could not be put to work: leave the promised food at the table rather than lose it.
	 */
	private static void refund(ServerLevel level, PartyAttachment party, List<ItemStack> aid) {
		var at = party.anchor();
		if (at != null) {
			for (var stack : aid) {
				if (!stack.isEmpty()) Block.popResource(level, at, stack.copy());
			}
		}
		party.setHelperActive(false);
		party.aidDone();
	}

	@Nullable
	private static MystiaEntity findHelper(ServerLevel level, PartyAttachment party) {
		var id = party.helper();
		if (id == null) return null;
		return level.getEntity(id) instanceof MystiaEntity mystia && mystia.isAlive() ? mystia : null;
	}

	private PartyAid() {
	}

}
