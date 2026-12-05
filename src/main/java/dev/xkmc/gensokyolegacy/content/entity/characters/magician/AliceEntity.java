package dev.xkmc.gensokyolegacy.content.entity.characters.magician;

import dev.xkmc.gensokyolegacy.content.attachment.doll.DelegateDollHost;
import dev.xkmc.gensokyolegacy.content.attachment.doll.DollHost;
import dev.xkmc.gensokyolegacy.content.entity.behavior.brain.TaskBoard;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.*;
import dev.xkmc.gensokyolegacy.content.entity.behavior.task.combat.YoukaiUpdateTargetTask;
import dev.xkmc.gensokyolegacy.content.entity.dolls.BaseDollEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.BossYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.GeneralYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.GeoYoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.Optional;

/**
 * Alice Margatroid, the doll master. She is a {@link DollHost} in her own right: the roster,
 * arming and orders live in {@link AliceDollHost}, and this class only has to <b>be</b> the
 * host — {@link BaseDollEntity#getHost} asks the owning entity, which {@link DelegateDollHost}
 * forwards here (host.md §1).
 */
@SerialClass
public class AliceEntity extends BossYoukaiEntity implements GeoYoukaiAnim, DelegateDollHost {

	protected static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	protected static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	protected static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
	protected static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("sleep");
	private static final RawAnimation USE_MAINHAND = RawAnimation.begin().thenPlay("swing");
	// the rig names its greeting plainly, like the other characters' (the clip itself
	// is still the colder variant this rig has always shipped)
	private static final RawAnimation GREET = RawAnimation.begin().thenPlay("hello");
	private static final RawAnimation TALK_01 = RawAnimation.begin().thenPlay("talk_01");
	private static final RawAnimation TALK_02 = RawAnimation.begin().thenPlay("talk_02");
	private static final RawAnimation TALK_03 = RawAnimation.begin().thenPlay("talk_03");
	private static final RawAnimation TALK_04 = RawAnimation.begin().thenPlay("talk_04");
	private static final RawAnimation TALK_05 = RawAnimation.begin().thenPlay("talk_05");
	private static final RawAnimation THINK = RawAnimation.begin().thenPlay("think_01");
	private static final RawAnimation THINK_02 = RawAnimation.begin().thenPlay("think_02");
	private static final RawAnimation CONFUSED = RawAnimation.begin().thenPlay("puzzle");
	private static final RawAnimation AGREE = RawAnimation.begin().thenPlay("agree");
	private static final RawAnimation DECLINE = RawAnimation.begin().thenPlay("refuse");
	/**
	 * The idle flourish the current export added as {@code idle_animation}, taking the outdoor idle
	 * slot other characters fill with a stretch or a gaze. Nothing about it is Alice-specific.
	 */
	private static final RawAnimation IDLE_FIDGET = RawAnimation.begin().thenPlay("idle_animation");

	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

	public AliceEntity(EntityType<? extends BossYoukaiEntity> pEntityType, Level pLevel) {
		super(pEntityType, pLevel);
	}

	@Override
	public SoundEvent getDialogChatSound() {
		return GLSounds.DIALOG_CHAT_MATURE.get();
	}

	@Override
	protected List<AbstractYoukaiModule> createModules() {
		return List.of(
				new HomeModule(this),
				// she is a declared guest at Marisa's house (GLStructureGen), so she
				// needs the visit module like everyone else
				new VisitModule(this),
				new PartyModule(this),
				new GiftModule(this),
				new TalkModule(this),
				new AliceDollHost(this)
		);
	}

	// ---------- doll host ----------
	// All state lives in the module, and DelegateDollHost forwards every method there.

	/**
	 * Her retinue: the ledger she conjures from and hands her orders.
	 */
	@Override
	public DollHost dolls() {
		return AliceDollHost.hostOf(this);
	}

	/**
	 * She fights at range, so the stock melee-then-strafe pair is wrong: both close to
	 * contact. {@link AliceRangeTask} holds a 16-24 band instead, on the full 3D vector.
	 */
	@Override
	protected void addFightTasks(TaskBoard board) {
		board.addAlways(new YoukaiUpdateTargetTask<>(), Activity.FIGHT);
		board.addAlways(new AliceRangeTask(), Activity.FIGHT);
	}

	public PlayState stateAnimController(AnimationState<?> event) {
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
			case TALK_01 -> Optional.of(TALK_01);
			case TALK_02 -> Optional.of(TALK_02);
			case TALK_03 -> Optional.of(TALK_03);
			case TALK_04 -> Optional.of(TALK_04);
			case TALK_05 -> Optional.of(TALK_05);
			case THINK -> Optional.of(THINK);
			case THINK_02 -> Optional.of(THINK_02);
			case CONFUSED -> Optional.of(CONFUSED);
			case AGREE -> Optional.of(AGREE);
			case DECLINE -> Optional.of(DECLINE);
			case LIKE -> Optional.of(LIKE);
			case DISLIKE -> Optional.of(DISLIKE);
			case EAT -> Optional.of(EAT);
			case HURT -> Optional.of(HURT);
			case OUTDOOR_IDLE -> Optional.of(IDLE_FIDGET);
			default -> Optional.empty();
		};
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (level().isClientSide() && handleAnimEvent(id)) return;
		super.handleEntityEvent(id);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.geoCache;
	}

}
