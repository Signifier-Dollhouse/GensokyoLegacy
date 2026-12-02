package dev.xkmc.gensokyolegacy.content.entity.characters.mystia;

import dev.xkmc.gensokyolegacy.content.entity.behavior.brain.TaskBoard;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.AbstractYoukaiModule;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.PartyHelperModule;
import dev.xkmc.gensokyolegacy.content.entity.behavior.task.core.YoukaiDoNothing;
import dev.xkmc.gensokyolegacy.content.entity.youkai.BossYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.GeoYoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Mystia Lorelei, the night sparrow who runs a lamprey stand. Her rig ships stall clips, so trading
 * puts her to work, and her gift reactions borrow her yes and no.
 */
@SerialClass
public class MystiaEntity extends BossYoukaiEntity implements GeoYoukaiAnim {

	protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	protected static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	protected static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
	protected static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("sleep");
	private static final RawAnimation WORK = RawAnimation.begin().thenLoop("work");
	private static final RawAnimation WORK_START = RawAnimation.begin().thenPlay("work_start");
	private static final RawAnimation WORK_END = RawAnimation.begin().thenPlay("work_end");
	private static final RawAnimation USE_MAINHAND = RawAnimation.begin().thenPlay("swing");
	private static final RawAnimation GREET = RawAnimation.begin().thenPlay("hello");
	private static final RawAnimation TALK_01 = RawAnimation.begin().thenPlay("talk_01");
	private static final RawAnimation TALK_02 = RawAnimation.begin().thenPlay("talk_02");
	private static final RawAnimation TALK_03 = RawAnimation.begin().thenPlay("talk_03");
	private static final RawAnimation THINK = RawAnimation.begin().thenPlay("think_01");
	private static final RawAnimation THINK_02 = RawAnimation.begin().thenPlay("think_02");
	private static final RawAnimation CONFUSED = RawAnimation.begin().thenPlay("puzzle");
	private static final RawAnimation AGREE = RawAnimation.begin().thenPlay("agree");
	private static final RawAnimation DECLINE = RawAnimation.begin().thenPlay("refuse");

	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	public MystiaEntity(EntityType<? extends BossYoukaiEntity> pEntityType, Level pLevel) {
		super(pEntityType, pLevel);
	}

	@Override
	protected List<AbstractYoukaiModule> createModules() {
		List<AbstractYoukaiModule> list = new ArrayList<>(super.createModules());
		list.add(new PartyHelperModule(this));
		return list;
	}

	@Override
	protected void constructTaskBoard(TaskBoard board) {
		super.constructTaskBoard(board);
		board.addPrioritizedActivity(GLBrains.PARTY_HELPER.get(), GLBrains.MEM_HELPER.get(), 350);
		board.addExclusive(0, new YoukaiDoNothing<>(20, 40), GLBrains.PARTY_HELPER.get());
	}

	@Override
	public SoundEvent getDialogChatSound() {
		return GLSounds.DIALOG_CHAT_YOUNG.get();
	}

	public PlayState stateAnimController(AnimationState<?> event) {
		if (isSleeping()) {
			return event.setAndContinue(SLEEP);
		}
		if (isPassenger()) {
			return event.setAndContinue(SIT);
		}
		if (isWorking() || isHelping()) {
			return event.setAndContinue(WORK);
		}
		if (getFlag(YoukaiFlags.FLYING)) {
			return event.setAndContinue(IDLE);
		}
		if (event.isMoving()) {
			return event.setAndContinue(WALK);
		}
		return event.setAndContinue(IDLE);
	}

	@Override
	public Optional<RawAnimation> getAnim(YoukaiAnim anim) {
		return switch (anim) {
			case USE_MAINHAND -> Optional.of(USE_MAINHAND);
			case SHOP_START -> Optional.of(WORK_START);
			case SHOP_END -> Optional.of(WORK_END);
			case GREET -> Optional.of(GREET);
			case TALK_01, TALK_04 -> Optional.of(TALK_01);
			case TALK_02, TALK_05 -> Optional.of(TALK_02);
			case TALK_03 -> Optional.of(TALK_03);
			case THINK -> Optional.of(THINK);
			case THINK_02 -> Optional.of(THINK_02);
			case CONFUSED -> Optional.of(CONFUSED);
			case AGREE -> Optional.of(AGREE);
			case DECLINE -> Optional.of(DECLINE);
			case LIKE -> Optional.of(AGREE);
			case DISLIKE -> Optional.of(DECLINE);
			case EAT -> Optional.of(EAT);
			case HURT -> Optional.of(HURT);
			default -> Optional.empty();
		};
	}

	/**
	 * {@code work_start} runs 1.5 s on top of the 5-tick fade-in, so the menu waits it out.
	 */
	@Override
	public int tradeIntroTicks() {
		return 35;
	}

	public boolean isWorking() {
		return getFlag(YoukaiFlags.TRADING);
	}

	/**
	 * Whether she is working at her grill. Synced, because the work clip is a client-side state.
	 */
	public boolean isHelping() {
		return getFlag(YoukaiFlags.HELPING);
	}

	/**
	 * Whether she is on hired party duty, including the walk in and out. Synced, so the renderer
	 * can keep her work outfit on for the whole job.
	 */
	public boolean isCatering() {
		return getFlag(YoukaiFlags.CATERING);
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (level().isClientSide() && handleAnimEvent(id)) return;
		super.handleEntityEvent(id);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return geoCache;
	}

}
