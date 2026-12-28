package dev.xkmc.gensokyolegacy.init.data;

import com.tterrag.registrate.providers.RegistrateTagsProvider;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import dev.xkmc.danmakuapi.init.data.DanmakuDamageTypes;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import dev.xkmc.l2damagetracker.init.data.DamageTypeAndTagsGen;
import dev.xkmc.l2damagetracker.init.data.L2DamageTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class GLDamageTypes extends DamageTypeAndTagsGen {

	public static final ResourceKey<DamageType> KOISHI = create("koishi_attack"
			, "Koishi stabbed %s in the back", "%2$s stabbed %1$s in the back");
	public static final ResourceKey<DamageType> RUMIA = create("rumia_attack",
			"%s is eaten by Rumia", "%s is eaten by %s");
	public static final ResourceKey<DamageType> DROWNING = create("drowning");
	public static final ResourceKey<DamageType> PHYSICAL_DANMAKU = create("physical_danmaku",
			"%s lost the danmaku battle", "%s lost the danmaku battle to %s");

	public static final TagKey<DamageType> IS_NATURE = TagKey.create(Registries.DAMAGE_TYPE, GensokyoLegacy.loc("is_nature"));

	public GLDamageTypes(L2Registrate reg) {
		super(reg);
		new DamageTypeHolder(KOISHI, new DamageType("koishi_attack", 0.1f))
				.add(L2DamageTypes.BYPASS_MAGIC);
		new DamageTypeHolder(RUMIA, new DamageType("rumia_attack", 0.1f))
				.add(L2DamageTypes.BYPASS_MAGIC);
		new DamageTypeHolder(PHYSICAL_DANMAKU, new DamageType("physical_danmaku", 0.1f))
				.add(DamageTypeTags.BYPASSES_COOLDOWN, DanmakuDamageTypes.DANMAKU_TYPE);
		new DamageTypeHolder(DROWNING, new DamageType("drown", 0.0F, DamageEffects.DROWNING))
				.add(DamageTypeTags.BYPASSES_ARMOR, DamageTypeTags.BYPASSES_WOLF_ARMOR,
						DamageTypeTags.IS_DROWNING, DamageTypeTags.NO_IMPACT,
						DamageTypeTags.NO_KNOCKBACK, DamageTypeTags.WITHER_IMMUNE_TO,
						DamageTypeTags.BYPASSES_COOLDOWN);
	}

	@Override
	protected void addDamageTypeTags(RegistrateTagsProvider.Impl<DamageType> pvd) {
		super.addDamageTypeTags(pvd);
		pvd.addTag(IS_NATURE).add(DamageTypes.CACTUS, DamageTypes.SWEET_BERRY_BUSH);
	}

	public static DamageSource koishi(LivingEntity target, Vec3 source) {
		return new DamageSource(target.level().registryAccess()
				.registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KOISHI),
				source);
	}

	public static DamageSource rumia(LivingEntity self) {
		return new DamageSource(self.level().registryAccess()
				.registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(RUMIA), self);
	}

	public static DamageSource physicalDanmaku(IDanmakuEntity self) {
		return new DamageSource(self.self().level().registryAccess()
				.registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PHYSICAL_DANMAKU), self.self(),
				self.self().getOwner());
	}

	public static DamageSource drowning(LivingEntity target) {
		return new DamageSource(target.level().registryAccess()
				.registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DROWNING));
	}

	private static ResourceKey<DamageType> create(String id, String msg) {
		return create(id, msg, msg);
	}

	private static ResourceKey<DamageType> create(String id, String msg, String player) {
		return create(id, msg, player, player);
	}

	private static ResourceKey<DamageType> create(String id, String msg, String player, String item) {
		GensokyoLegacy.REGISTRATE.addRawLang("death.attack." + id, msg);
		GensokyoLegacy.REGISTRATE.addRawLang("death.attack." + id + ".player", player);
		GensokyoLegacy.REGISTRATE.addRawLang("death.attack." + id + ".item", item);
		return create(id);
	}

	private static ResourceKey<DamageType> create(String id) {
		return ResourceKey.create(Registries.DAMAGE_TYPE, GensokyoLegacy.loc(id));
	}

}
