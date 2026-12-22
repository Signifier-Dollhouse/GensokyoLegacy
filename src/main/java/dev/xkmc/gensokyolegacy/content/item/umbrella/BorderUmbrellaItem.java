package dev.xkmc.gensokyolegacy.content.item.umbrella;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.util.CreativeModeTabModifier;
import dev.xkmc.gensokyolegacy.content.client.render.UmbrellaArmPose;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderSlot;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaMode;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaSlots;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaUnlock;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2itemselector.init.data.L2Keys;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

public class BorderUmbrellaItem extends Item {

	public BorderUmbrellaItem(Properties props) {
		super(props.stacksTo(1));
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(UmbrellaArmPose.INSTANCE);
	}

	public static BorderSlot getSelectedSlotData(ItemStack stack) {
		var slots = GLItems.UMBRELLA_SLOTS.getOrDefault(stack, BorderUmbrellaSlots.defaultSlots());
		int idx = GLItems.UMBRELLA_SLOT_SELECTED.getOrDefault(stack, 0);
		return slots.get(idx);
	}

	public static void fillCreativeModeTab(DataGenContext<Item, BorderUmbrellaItem> a, CreativeModeTabModifier b) {
		b.accept(a.get());
		var stack = new ItemStack(a.get());
		GLItems.UMBRELLA_TRAVEL_UNLOCK.set(stack, true);
		GLItems.UMBRELLA_CAPTURE_UNLOCK.set(stack, true);
		b.accept(stack);
	}

	/**
	 * Model-override value for {@code gensokyolegacy:umbrella_display}, mirroring {@code
	 * DollGloveItem.displayPredicate}: plain stacks keep the base model (0, open/closed still by {@code
	 * umbrella_open}), an {@code ICON} stack uses its mode's icon range.
	 */
	public static float displayPredicate(ItemStack stack, Level level, LivingEntity entity, int seed) {
		if (!GLItems.ICON.has(stack)) return 0;
		return GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD).ordinal() + 1;
	}

	/**
	 * Model-override value for {@code gensokyolegacy:umbrella_upgraded}: 1 once the umbrella has
	 * both unlockable modes, which selects the upgraded skins.
	 */
	public static float upgradedPredicate(ItemStack stack, Level level, LivingEntity entity, int seed) {
		return getUnlock(stack).fullyUnlocked() ? 1 : 0;
	}

	/**
	 * Reads the split unlock flags, falling back to the legacy combined component on old stacks.
	 */
	public static BorderUmbrellaUnlock getUnlock(ItemStack stack) {
		BorderUmbrellaUnlock legacy = GLItems.UMBRELLA_UNLOCK.get(stack);
		boolean travel = GLItems.UMBRELLA_TRAVEL_UNLOCK.getOrDefault(stack, false)
				|| legacy != null && legacy.travelUnlocked();
		boolean capture = GLItems.UMBRELLA_CAPTURE_UNLOCK.getOrDefault(stack, false)
				|| legacy != null && legacy.captureUnlocked();
		return new BorderUmbrellaUnlock(travel, capture);
	}

	/**
	 * Display stack for a mode's icon (client-side only): a fresh umbrella with the given mode.
	 */
	public static ItemStack displayStack(BorderUmbrellaMode mode) {
		ItemStack stack = new ItemStack(GLItems.BORDER_UMBRELLA.get());
		GLItems.UMBRELLA_TYPE.set(stack, mode);
		return stack;
	}

	public static ItemStack iconStack(BorderUmbrellaMode mode) {
		ItemStack stack = displayStack(mode);
		GLItems.ICON.set(stack, Unit.INSTANCE);
		return stack;
	}

	@Override
	public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		var unlock = GLItems.UMBRELLA_UNLOCK.getOrDefault(stack, BorderUmbrellaUnlock.DEFAULT);
		list.add(GLLang.ItemUmbrella.MODE.get(mode.displayName()).withStyle(ChatFormatting.GRAY));
		if (mode.showsSlot()) {
			var selected = GLItems.UMBRELLA_SLOT_SELECTED.getOrDefault(stack, 0);
			var slot = getSelectedSlotData(stack);
			var sel = GLLang.ItemUmbrella.SLOT.get(String.valueOf(selected)).withStyle(ChatFormatting.GRAY).append(Component.literal(" -> "));
			if (!slot.isEmptySlot()) {
				list.add(sel.append(slot.displayName().copy().withStyle(ChatFormatting.YELLOW)));
			} else {
				list.add(sel.append(GLLang.ItemUmbrella.SLOT_EMPTY_ITEM.get()));
			}
		} else if (mode.showsDistance()) {
			int dist = GLItems.UMBRELLA_DISTANCE.getOrDefault(stack, 1000);
			list.add(GLLang.ItemUmbrella.DISTANCE.get(String.valueOf(dist)).withStyle(ChatFormatting.GRAY));
		}
		list.add(GLLang.ItemUmbrella.WHEEL.get(L2Keys.WHEEL.map.getKey().getDisplayName()).withStyle(ChatFormatting.GRAY));
		if (unlock.travelUnlocked()) {
			list.add(GLLang.ItemUmbrella.UNLOCKED_TRAVEL.get());
		}
		if (unlock.captureUnlocked()) {
			list.add(GLLang.ItemUmbrella.UNLOCKED_CAPTURE.get());
		}
		list.add(mode.description());
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		var stack = context.getItemInHand();
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		return mode.handleUseOn(context, stack, this);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		return mode.handleUse(level, player, hand, stack, this);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		var result = mode.handleInteractLiving(stack, player, target, hand, this);
		if (result != InteractionResult.PASS) return result;
		return super.interactLivingEntity(stack, player, target, hand);
	}

	@Override
	public int getUseDuration(ItemStack stack) {
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		int d = mode.getUseDuration(stack);
		return d != 0 ? d : super.getUseDuration(stack);
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		var anim = mode.getUseAnimation(stack);
		return anim != UseAnim.NONE ? anim : super.getUseAnimation(stack);
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		mode.onUseTick(level, entity, stack, remainingUseDuration, this);
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		var mode = GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD);
		mode.onReleaseUsing(stack, level, entity, timeLeft, this);
		super.releaseUsing(stack, level, entity, timeLeft);
	}

	public static boolean isOpen(ItemStack stack) {
		// icon display stacks always resolve through umbrella_display, never the open model:
		// display takes priority over the open flag by construction, not by override order
		if (GLItems.ICON.has(stack)) return false;
		return GLItems.UMBRELLA_TYPE.getOrDefault(stack, BorderUmbrellaMode.RECORD) != BorderUmbrellaMode.RECORD;
	}

	public static float isOpen(ItemStack stack, Level level, LivingEntity user, int index) {
		return isOpen(stack) ? 1 : 0;
	}

}
