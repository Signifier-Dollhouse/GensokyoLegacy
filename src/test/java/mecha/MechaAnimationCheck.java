package mecha;

import com.google.gson.JsonParser;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaActionController;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaBotAnim;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.InstancedAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.util.JsonUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public final class MechaAnimationCheck extends DefaultedEntityGeoModel<MechaAnimationCheck> implements GeoAnimatable {

	private final BakedAnimations sheet;
	private final AnimatableInstanceCache cache = new InstancedAnimatableInstanceCache(this);
	private final MechaActionController<MechaAnimationCheck> action = new MechaActionController<>(this, "one_shot");
	private final AnimatableManager<MechaAnimationCheck> manager = cache.getManagerForId(0);

	public static void main(String[] args) throws IOException {
		var file = Path.of("src/main/resources/assets/gensokyolegacy/animations/mecha.animation.json");
		var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		var sheet = JsonUtil.GEO_GSON.fromJson(json.get("animations"), BakedAnimations.class);
		for (int fps : new int[]{20, 30, 60, 120, 144}) {
			new MechaAnimationCheck(sheet).check(fps);
		}
	}

	private MechaAnimationCheck(BakedAnimations sheet) {
		super(new ResourceLocation("gensokyolegacy", "mecha"));
		this.sheet = sheet;
		for (var animation : sheet.animations().values()) {
			for (var track : animation.boneAnimations()) {
				String name = track.boneName();
				if (getBone(name).isEmpty())
					getAnimationProcessor().registerGeoBone(new GeoBone(null, name, false, 0d, false, false));
			}
		}
	}

	@Override
	public Animation getAnimation(MechaAnimationCheck bot, String name) {
		return Objects.requireNonNull(sheet.getAnimation(name), name);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		var hover = RawAnimation.begin().thenLoop("fly_front");
		controllers.add(new AnimationController<>(this, "main", 5, state -> state.setAndContinue(hover)), action);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public double getTick(Object bot) {
		return manager.getLastUpdateTime();
	}

	private void check(int fps) {
		var processor = getAnimationProcessor();
		var leg = getBone("Left_Leg").orElseThrow();
		var arm = getBone("Left_Arm").orElseThrow();
		var effect = getBone("Effect").orElseThrow();
		var right = getBone("Light_01").orElseThrow();
		var left = getBone("Light_02").orElseThrow();
		int tick = -1;
		int flashes = 0;
		int lit = 0;
		for (int frame = -fps; frame < fps * 7; frame++) {
			double time = frame * 20d / fps;
			boolean leavingStun = false;
			while (tick < (int) Math.floor(time)) {
				switch (++tick) {
					case 0 -> action.play(MechaBotAnim.TAKEOFF);
					case 8 -> action.stop(MechaBotAnim.TAKEOFF);
					case 10 -> action.play(MechaBotAnim.LANDMINE_START);
					case 25 -> action.play(MechaBotAnim.LANDMINE);
					case 36 -> action.play(MechaBotAnim.LANDMINE_END);
					case 50 -> action.play(MechaBotAnim.MISSILE_P2_SUSTAIN_START);
					case 52 -> action.stop(MechaBotAnim.TAKEOFF);
					case 120 -> action.play(MechaBotAnim.STUN_START);
					case 122 -> {
						leavingStun = true;
						action.play(MechaBotAnim.STUN_END);
					}
					case 131 -> action.stop(MechaBotAnim.STUN_END);
				}
				if (tick == 50 + MechaAnimTiming.SUSTAIN_OUTRO_TICK) action.play(MechaBotAnim.MISSILE_P2_SUSTAIN_END);
			}
			float lastLeg = leg.getRotX();
			float lastArm = arm.getRotZ();
			manager.updatedAt(100 + time);
			processor.tickAnimation(this, this, manager, 100 + time, new AnimationState<>(this, 0, 0, 0, false), true);
			action.blend(processor.getRegisteredBones(), 100 + time);
			if (time >= 0 && time <= 10 && Math.abs(leg.getRotX() - lastLeg) > Math.toRadians(25))
				throw new AssertionError("Takeoff snap at " + time + " ticks, " + fps + " FPS");
			if (time >= 35 && time < 36 && Math.abs(Math.toDegrees(arm.getRotX()) - 90) > 1)
				throw new AssertionError("Lost throw pose at " + time + " ticks, " + fps + " FPS");
			if (leavingStun && Math.abs(arm.getRotZ() - lastArm) > Math.toRadians(1))
				throw new AssertionError("Interrupted stun snapped at " + time + " ticks, " + fps + " FPS");
			if (time < 50 || time >= 120) continue;
			int flash = effect.getScaleX() <= 0.5 ? 0 : right.getScaleX() > 0.5 ? 1 : left.getScaleX() > 0.5 ? 2 : 0;
			if (flash != 0 && flash != lit) {
				int elapsed = tick - 50;
				if (MechaAnimTiming.sustainShotAt(elapsed) != flashes
						&& MechaAnimTiming.sustainShotAt(elapsed - 1) != flashes
						&& MechaAnimTiming.sustainShotAt(elapsed + 1) != flashes)
					throw new AssertionError("Shot " + flashes + " out of sync at " + time + " ticks, " + fps + " FPS");
				flashes++;
			}
			lit = flash;
		}
		if (flashes != 8) throw new AssertionError(flashes + " sustained flashes at " + fps + " FPS");
	}

}
