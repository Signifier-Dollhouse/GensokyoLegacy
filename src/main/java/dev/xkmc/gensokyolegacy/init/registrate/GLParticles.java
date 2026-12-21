package dev.xkmc.gensokyolegacy.init.registrate;

import dev.xkmc.gensokyolegacy.content.particle.AngryParticle;
import dev.xkmc.gensokyolegacy.content.particle.AngryParticleOptions;
import dev.xkmc.gensokyolegacy.content.particle.BakaParticle;
import dev.xkmc.gensokyolegacy.content.particle.BlackSmokeParticle;
import dev.xkmc.gensokyolegacy.content.particle.ButterflyTrailParticle;
import dev.xkmc.gensokyolegacy.content.particle.FallingLeafParticle;
import dev.xkmc.gensokyolegacy.content.particle.FollowingExplosionOptions;
import dev.xkmc.gensokyolegacy.content.particle.FollowingExplosionParticle;
import dev.xkmc.gensokyolegacy.content.particle.GapParticle;
import dev.xkmc.gensokyolegacy.content.particle.GapParticleOptions;
import dev.xkmc.gensokyolegacy.content.particle.GunShotParticle;
import dev.xkmc.gensokyolegacy.content.particle.KnifeParticle;
import dev.xkmc.gensokyolegacy.content.particle.MiasmaParticle;
import dev.xkmc.gensokyolegacy.content.particle.ScrollHitParticle;
import dev.xkmc.gensokyolegacy.content.particle.SleepParticle;
import dev.xkmc.gensokyolegacy.content.particle.SpearParticle;
import dev.xkmc.gensokyolegacy.content.particle.StunParticle;
import dev.xkmc.gensokyolegacy.content.particle.StunParticleOptions;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate.ParticleSupplier;
import dev.xkmc.l2core.init.reg.simple.Val;
import net.minecraft.core.particles.SimpleParticleType;

public class GLParticles {

	public static final Val<AngryParticleOptions.Type> ANGRY = GensokyoLegacy.REGISTRATE.particle("angry",
			AngryParticleOptions.Type::new,
			() -> ParticleSupplier.spriteSet(() -> AngryParticle.Provider::new));

	public static final Val<StunParticleOptions.Type> STUN = GensokyoLegacy.REGISTRATE.particle("stun",
			StunParticleOptions.Type::new,
			() -> ParticleSupplier.spriteSet(() -> StunParticle.Provider::new));

	public static final Val<FollowingExplosionOptions.Type> FOLLOWING_EXPLOSION =
			GensokyoLegacy.REGISTRATE.particle("following_explosion", FollowingExplosionOptions.Type::new,
					() -> ParticleSupplier.spriteSet(() -> FollowingExplosionParticle.Provider::new));

	public static final Val<SimpleParticleType> DEVIL_SCROLL_PUNCH = GensokyoLegacy.REGISTRATE.particle("devil_scroll_punch",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> ScrollHitParticle.Provider::new));

	public static final Val<SimpleParticleType> DEVIL_SCROLL_SMASH = GensokyoLegacy.REGISTRATE.particle("devil_scroll_smash",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> ScrollHitParticle.Provider::new));

	public static final Val<SimpleParticleType> BAKA = GensokyoLegacy.REGISTRATE.particle("baka",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> BakaParticle.Provider::new));

	public static final Val<SimpleParticleType> SLEEP = GensokyoLegacy.REGISTRATE.particle("sleep",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> SleepParticle.Provider::new));

	public static final Val<SimpleParticleType> BLACK_SMOKE = GensokyoLegacy.REGISTRATE.particle("black_smoke",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> BlackSmokeParticle.Provider::new));

	public static final Val<SimpleParticleType> MIASMA = GensokyoLegacy.REGISTRATE.particle("miasma",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> MiasmaParticle.Provider::new));

	public static final Val<SimpleParticleType> MIASMA_SMALL = GensokyoLegacy.REGISTRATE.particle("miasma_small",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> MiasmaParticle.SmallProvider::new));

	public static final Val<GapParticleOptions.Type> GAP = GensokyoLegacy.REGISTRATE.particle("gap",
			GapParticleOptions.Type::new,
			() -> ParticleSupplier.spriteSet(() -> GapParticle.Provider::new));

	public static final Val<SimpleParticleType> KNIFE = GensokyoLegacy.REGISTRATE.particle("knife",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> KnifeParticle.Provider::new));

	public static final Val<SimpleParticleType> SPEAR = GensokyoLegacy.REGISTRATE.particle("spear",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> SpearParticle.Provider::new));

	// the petals and the leaves that fall out of the canopy, one per species
	public static final Val<SimpleParticleType> PINK_CHERRY_BLOSSOM = GensokyoLegacy.REGISTRATE.particle("pink_cherry_blossom",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> FallingLeafParticle.Provider::new));

	public static final Val<SimpleParticleType> PURPLE_CHERRY_BLOSSOM = GensokyoLegacy.REGISTRATE.particle("purple_cherry_blossom",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> FallingLeafParticle.Provider::new));

	// the trail of a butterfly danmaku: the same petals, but short-lived and shrinking
	public static final Val<SimpleParticleType> PINK_BUTTERFLY_TRAIL = GensokyoLegacy.REGISTRATE.particle("pink_butterfly_trail",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> ButterflyTrailParticle.Provider::new));

	public static final Val<SimpleParticleType> PURPLE_BUTTERFLY_TRAIL = GensokyoLegacy.REGISTRATE.particle("purple_butterfly_trail",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> ButterflyTrailParticle.Provider::new));

	public static final Val<SimpleParticleType> ORANGE_MAPLE_LEAF = GensokyoLegacy.REGISTRATE.particle("orange_maple_leaf",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> FallingLeafParticle.Provider::new));

	public static final Val<SimpleParticleType> RED_MAPLE_LEAF = GensokyoLegacy.REGISTRATE.particle("red_maple_leaf",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> FallingLeafParticle.Provider::new));

	public static final Val<SimpleParticleType> YELLOW_MAPLE_LEAF = GensokyoLegacy.REGISTRATE.particle("yellow_maple_leaf",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> FallingLeafParticle.Provider::new));

	public static final Val<SimpleParticleType> LOCUST_LEAF = GensokyoLegacy.REGISTRATE.particle("locust_leaf",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> FallingLeafParticle.Provider::new));

	/**
	 * The water pistol's muzzle flash.
	 */
	public static final Val<SimpleParticleType> GUN_SHOT = GensokyoLegacy.REGISTRATE.particle("gun_shot",
			() -> new SimpleParticleType(false),
			() -> ParticleSupplier.spriteSet(() -> GunShotParticle.Provider::new));

	public static void register() {

	}

}
