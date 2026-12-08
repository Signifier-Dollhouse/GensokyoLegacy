package dev.xkmc.gensokyolegacy.content.entity.characters.mystia;

import dev.xkmc.gensokyolegacy.content.attachment.home.core.HomeBlockKind;
import dev.xkmc.gensokyolegacy.content.entity.behavior.brain.TaskBoard;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.AbstractYoukaiModule;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.PartyHelperModule;
import dev.xkmc.gensokyolegacy.content.entity.behavior.sensor.YoukaiHomeBlocksSensor;
import dev.xkmc.gensokyolegacy.content.entity.behavior.task.core.YoukaiDoNothing;
import dev.xkmc.gensokyolegacy.content.entity.behavior.task.mystia.MystiaWorkTask;
import dev.xkmc.gensokyolegacy.content.entity.youkai.BossYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.GeneralYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.GeoYoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import net.minecraft.world.entity.schedule.ScheduleBuilder;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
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
public class MystiaEntity extends GeneralYoukaiEntity implements GeoYoukaiAnim {

	protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	protected static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	protected static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
	protected static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("sleep");
	/**
	 * Enters through {@code work_start}, whose last pose is the loop's first, then holds the loop.
	 */
	private static final RawAnimation WORK = RawAnimation.begin().thenPlay("work_start").thenLoop("work");
	/**
	 * Starts on the loop's pose and ends neutral, so the hand-back to idle or walk is invisible.
	 */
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

	/**
	 * Client-side latches for the work exit: {@code work} became {@code WORK_END} on the frame the
	 * working state fell, and it stays latched until the clip finishes.
	 */
	private boolean wasWorking, workEnding;

	public MystiaEntity(EntityType<? extends GeneralYoukaiEntity> pEntityType, Level pLevel) {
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
		board.addExclusive(0, new MystiaWorkTask<>(), Activity.WORK);
		board.addSensor(new YoukaiHomeBlocksSensor<>(HomeBlockKind.GRILL));
		board.addScheduledActivity(Activity.WORK, MemoryModuleType.HOME);
		// Night shift: sleep through the day, work the whole night, idle in between.
		board.setSchedule(new ScheduleBuilder(new Schedule())
				.changeActivityAt(0, Activity.IDLE)
				.changeActivityAt(2000, Activity.REST)
				.changeActivityAt(10000, Activity.IDLE)
				.changeActivityAt(18000, Activity.WORK)
				.build());
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		// Saved work state outlives the task that set it; a reload at night must not leave the
		// work clip and outfit on until the next morning.
		if (getFlag(YoukaiFlags.WORKING) && getActivity() != Activity.WORK)
			setFlag(YoukaiFlags.WORKING, false);
	}

	@Override
	public SoundEvent getDialogChatSound() {
		return GLSounds.DIALOG_CHAT_YOUNG.get();
	}

	public PlayState stateAnimController(AnimationState<?> event) {
		if (isWorking() || isHelping()) {
			workEnding = false;
			wasWorking = true;
			return event.setAndContinue(WORK);
		}
		if (wasWorking) {
			wasWorking = false;
			workEnding = true;
		}
		if (workEnding) {
			AnimationController<?> controller = event.getController();
			if (controller.getCurrentRawAnimation() == WORK_END && controller.hasAnimationFinished())
				workEnding = false;
			else
				return event.setAndContinue(WORK_END);
		}
		if (isSleeping()) {
			return event.setAndContinue(SLEEP);
		}
		if (isPassenger()) {
			return event.setAndContinue(SIT);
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
			case GREET -> Optional.of(GREET);
			case TALK_01, TALK_04 -> Optional.of(TALK_01);
			case TALK_02, TALK_05 -> Optional.of(TALK_02);
			case TALK_03 -> Optional.of(TALK_03);
			case THINK -> Optional.of(THINK);
			case THINK_02 -> Optional.of(THINK_02);
			case CONFUSED -> Optional.of(CONFUSED);
			case AGREE, LIKE -> Optional.of(AGREE);
			case DECLINE, DISLIKE -> Optional.of(DECLINE);
			case EAT -> Optional.of(EAT);
			case HURT -> Optional.of(HURT);
			default -> Optional.empty();
		};
	}

	public boolean isWorking() {
		return getFlag(YoukaiFlags.WORKING);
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

	/**
	 * Whether the work outfit is on: trading, on party duty, or still playing the work exit.
	 */
	public boolean wearsWorkOutfit() {
		return isWorking() || isCatering() || workEnding;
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
