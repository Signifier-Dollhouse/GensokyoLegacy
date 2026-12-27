package dev.xkmc.gensokyolegacy.init.registrate;

import com.tterrag.registrate.util.entry.EntityEntry;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.entity.ItemBulletRenderer;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyTaste;
import dev.xkmc.gensokyolegacy.content.block.deco.seat.ChairEntity;
import dev.xkmc.gensokyolegacy.content.block.deco.seat.NothingRenderer;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.EntityInteractions;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotRenderer;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmineRenderer;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaMissile;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaMissileRenderer;
import dev.xkmc.gensokyolegacy.content.entity.broom.BroomEntity;
import dev.xkmc.gensokyolegacy.content.entity.broom.BroomRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.byakuren.ByakurenEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.byakuren.ByakurenRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.fairy.*;
import dev.xkmc.gensokyolegacy.content.entity.characters.magician.AliceEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.magician.AliceRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.maiden.MarisaEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.maiden.MarisaRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.maiden.ReimuEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.maiden.ReimuRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.merchant.MorichikaEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.merchant.MorichikaRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.minamitsu.MinamitsuEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.minamitsu.MinamitsuRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.mystia.MystiaEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.mystia.MystiaRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.nazrin.NazrinEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.nazrin.NazrinRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.nitori.NitoriEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.nitori.NitoriRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.nue.NueEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.nue.NueRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.oni.SuikaEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.oni.SuikaRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.sakuya.SakuyaEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.sakuya.SakuyaRenderer;
import dev.xkmc.gensokyolegacy.content.entity.characters.yuyuko.YuyukoEntity;
import dev.xkmc.gensokyolegacy.content.entity.characters.yuyuko.YuyukoRenderer;
import dev.xkmc.gensokyolegacy.content.entity.dolls.DollEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.SekibankiHeadEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.StrayDollEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.GhostEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.StrayGhostEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.render.*;
import dev.xkmc.gensokyolegacy.content.entity.misc.*;
import dev.xkmc.gensokyolegacy.content.entity.misc.anchor.AnchorBulletEntity;
import dev.xkmc.gensokyolegacy.content.entity.misc.anchor.AnchorHookEntity;
import dev.xkmc.gensokyolegacy.content.entity.misc.render.AnchorHookRenderer;
import dev.xkmc.gensokyolegacy.content.entity.misc.render.MissingTowerRenderer;
import dev.xkmc.gensokyolegacy.content.entity.misc.render.NoFadeBulletRenderer;
import dev.xkmc.gensokyolegacy.content.entity.misc.render.TreasureTowerRenderer;
import dev.xkmc.gensokyolegacy.content.entity.youkai.BossYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.GeneralYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.item.gift.GiftPreference;
import dev.xkmc.gensokyolegacy.content.item.gift.GiftType;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.data.loot.EntityLootGen;
import dev.xkmc.gensokyolegacy.util.MobSpawnRules;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

import java.util.Map;

public class GLEntities {

	public static final EntityEntry<ReimuEntity> REIMU;
	public static final EntityEntry<CirnoEntity> CIRNO;
	public static final EntityEntry<MarisaEntity> MARISA;
	public static final EntityEntry<MorichikaEntity> MORICHIKA;
	public static final EntityEntry<AliceEntity> ALICE;
	public static final EntityEntry<SakuyaEntity> IZAYOI_SAKUYA;
	public static final EntityEntry<SuikaEntity> IBUKI_SUIKA;
	public static final EntityEntry<YuyukoEntity> SAIGYOUJI_YUYUKO;
	public static final EntityEntry<MinamitsuEntity> MINAMITSU;
	public static final EntityEntry<NazrinEntity> NAZRIN;
	public static final EntityEntry<NitoriEntity> KAWASHIRO_NITORI;
	public static final EntityEntry<ByakurenEntity> HIJIRI_BYAKUREN;
	public static final EntityEntry<NueEntity> HOUJUU_NUE;
	public static final EntityEntry<MystiaEntity> MYSTIA_LORELEI;

	public static final EntityEntry<PlainFairyEntity> PLAIN_FAIRY;

	public static final EntityEntry<DollEntity> DOLL;
	public static final EntityEntry<SekibankiHeadEntity> SEKIBANKI_HEAD;
	public static final EntityEntry<StrayDollEntity> STRAY_DOLL;
	public static final EntityEntry<StrayGhostEntity> STRAY_GHOST;
	public static final EntityEntry<GhostEntity> GHOST;

	public static final EntityEntry<ChairEntity> CHAIR;
	public static final EntityEntry<BroomEntity> BROOM;
	public static final EntityEntry<FrozenFrog> FROZEN_FROG;
	public static final EntityEntry<FairyIce> FAIRY_ICE;
	public static final EntityEntry<HexBrewBottleEntity> HEXBREW_BOTTLE;
	public static final EntityEntry<IronDaggerBulletEntity> IRON_DAGGER;
	public static final EntityEntry<ButterflyDanmakuBulletEntity> BUTTERFLY_DANMAKU;
	public static final EntityEntry<WaterDropletBulletEntity> WATER_DROPLET;
	public static final EntityEntry<CoinDanmakuBulletEntity> COIN;
	public static final EntityEntry<AnchorHookEntity> ANCHOR_HOOK;
	public static final EntityEntry<AnchorBulletEntity> ANCHOR_BULLET;
	public static final EntityEntry<NueTridentProjectile> NUE_TRIDENT;
	public static final EntityEntry<TreasureTowerEntity> TREASURE_TOWER;
	public static final EntityEntry<MissingTowerEntity> MISSING_TOWER;
	public static final EntityEntry<MechaBotEntity> MECHA_BOT;
	public static final EntityEntry<ItemBulletEntity> MECHA_BULLET;
	public static final EntityEntry<MechaMissile> MECHA_MISSILE;
	public static final EntityEntry<MechaLandmine> MECHA_LANDMINE;


	// No character has a spawn egg: every mob is met in the world or summoned in-game, never placed.
	static {

		PartyTaste TASTE_CIRNO, TASTE_REIMU, TASTE_MARISA, TASTE_MORICHIKA,
				TASTE_ALICE, TASTE_SAKUYA, TASTE_SUIKA, TASTE_YUYUKO, TASTE_MINAMITSU, TASTE_NUE,
				TASTE_NAZRIN, TASTE_NITORI;

		GiftPreference GIFT_CIRNO, GIFT_REIMU, GIFT_MARISA, GIFT_MORICHIKA,
				GIFT_ALICE, GIFT_SAKUYA, GIFT_SUIKA, GIFT_YUYUKO, GIFT_MINAMITSU, GIFT_NUE,
				GIFT_NAZRIN, GIFT_NITORI, GIFT_FAIRY;

		// taste
		{

			// weight, minRep, maxRep, repBonus, minAppeal, maxAppeal, fulfillment,
			// hungrySeat, fullSeat, leaveChance, repGain.
			TASTE_CIRNO = new PartyTaste(100, 0, 150, 1, 4, 20, 6, 60, 160, 0.05, 0.05);
			TASTE_REIMU = new PartyTaste(100, 0, 200, 1, 50, 300, 20, 60, 160, 0.05, 0.05);
			TASTE_MARISA = new PartyTaste(100, 0, 200, 1, 100, 400, 20, 60, 160, 0.05, 0.05);
			TASTE_MORICHIKA = new PartyTaste(100, 0, 200, 1, 100, 400, 20, 60, 160, 0.05, 0.05);
			TASTE_ALICE = new PartyTaste(100, 0, 250, 1, 150, 500, 12, 60, 160, 0.05, 0.05);
			TASTE_SAKUYA = new PartyTaste(100, 0, 250, 1, 200, 500, 20, 60, 160, 0.05, 0.05);
			TASTE_MINAMITSU = new PartyTaste(100, 0, 200, 1, 100, 400, 20, 60, 160, 0.05, 0.05);
			TASTE_NAZRIN = new PartyTaste(100, 0, 200, 1, 100, 500, 20, 60, 160, 0.05, 0.05);
			TASTE_NITORI = new PartyTaste(100, 0, 200, 1, 100, 400, 20, 60, 160, 0.05, 0.05);
			TASTE_NUE = new PartyTaste(100, 0, 200, 1, 100, 400, 20, 60, 160, 0.05, 0.05);
			// they eat a lot
			TASTE_SUIKA = new PartyTaste(10, 0, 250, 1, 500, 1000, 400, 60, 160, 0.05, 0.01);
			// she only ever turns up for a lavish spread
			TASTE_YUYUKO = new PartyTaste(10, 0, 250, 1, 500, 1000, 500, 20, 80, 0.05, 0.01);
		}

		//gift
		{
			// what every fairy refuses and what she takes gladly; Cirno raises only her frog off this
			// rather than restating it, which the datamap would not merge
			GIFT_FAIRY = GiftPreference.of(Map.of(
					GiftType.TOY, 2.0,
					GiftType.FOOD, 1.5,
					GiftType.BOOK, 0.0,
					GiftType.ALCOHOL, 0.0,
					GiftType.MAGIC, 0.0,
					GiftType.COLLECTION, 0.5,
					GiftType.TOOL, 0.0,
					GiftType.FROG, 1.5
			));
			GIFT_CIRNO = GIFT_FAIRY.and(GiftType.FROG, 3.0);
			GIFT_REIMU = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 2.0,
					GiftType.DRINK, 2.0,
					GiftType.BOOK, 1.5,
					GiftType.FOOD, 1.5,
					GiftType.COLLECTION, 1.5
			));
			GIFT_MARISA = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 2.0,
					GiftType.MAGIC, 2.0,
					GiftType.BOOK, 2.0,
					GiftType.COLLECTION, 1.5
			));
			GIFT_ALICE = GiftPreference.of(Map.of(
					GiftType.BOOK, 2.0,
					GiftType.TOY, 1.5,
					GiftType.DRINK, 1.5,
					GiftType.MAGIC, 1.5,
					GiftType.COLLECTION, 1.5
			));
			GIFT_SAKUYA = GiftPreference.of(Map.of(
					GiftType.DRINK, 2.0,
					GiftType.TOOL, 1.5
			));
			GIFT_MORICHIKA = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 1.5,
					GiftType.DRINK, 1.5,
					GiftType.TOOL, 1.5,
					GiftType.BOOK, 1.5,
					GiftType.MAGIC, 0.5
			));
			GIFT_SUIKA = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 3.0,
					GiftType.FOOD, 1.5,
					GiftType.COLLECTION, 0.5,
					GiftType.TOY, 0.0,
					GiftType.MAGIC, 0.0,
					GiftType.BOOK, 0.0
			));
			GIFT_YUYUKO = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 2.0,
					GiftType.DRINK, 2.0,
					GiftType.FOOD, 2.0,
					GiftType.MAGIC, 0.5,
					GiftType.TOOL, 0.0
			));
			GIFT_MINAMITSU = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 2.0,
					GiftType.FOOD, 1.5,
					GiftType.COLLECTION, 1.5,
					GiftType.TOOL, 1.0
			));
			GIFT_NAZRIN = GiftPreference.of(Map.of(
					GiftType.COLLECTION, 2.0,
					GiftType.FOOD, 2.0,
					GiftType.TOOL, 1.5
			));
			// a kappa engineer takes tools, gadgets and a good lunch; a toy is beneath her
			GIFT_NITORI = GiftPreference.of(Map.of(
					GiftType.TOOL, 2.0,
					GiftType.FOOD, 2.0,
					GiftType.COLLECTION, 1.5,
					GiftType.MAGIC, 1.5,
					GiftType.BOOK, 1.0,
					GiftType.DRINK, 1.0,
					GiftType.ALCOHOL, 1.0,
					GiftType.TOY, 0.5
			));
			GIFT_NUE = GiftPreference.of(Map.of(
					GiftType.ALCOHOL, 2.0,
					GiftType.FOOD, 1.5,
					GiftType.COLLECTION, 1.5,
					GiftType.TOOL, 1.0
			));
		}

		// misc
		{
			CHAIR = GensokyoLegacy.REGISTRATE
					.<ChairEntity>entity("dining_chair", ChairEntity::new, MobCategory.MISC)
					.properties(e -> e.sized(0f, 0f))
					.renderer(() -> NothingRenderer::new)
					.register();

			BROOM = GensokyoLegacy.REGISTRATE
					.entity("broom", BroomEntity::new, MobCategory.MISC)
					.properties(e -> e.sized(0.6f, 1.8f).clientTrackingRange(10).updateInterval(2))
					.renderer(() -> BroomRenderer::new)
					.tag(EntityTypeTags.FALL_DAMAGE_IMMUNE, GLTagGen.CARRYON_BLACKLIST)
					.register();

			DOLL = GensokyoLegacy.REGISTRATE
					.entity("doll", DollEntity::new, MobCategory.MISC)
					.properties(e -> e.sized(0.4F, 0.9F).clientTrackingRange(10))
					.attributes(DollEntity::createAttributes)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.renderer(() -> DollRenderer::new)
					.register();

			SEKIBANKI_HEAD = GensokyoLegacy.REGISTRATE
					.entity("sekibanki_head", SekibankiHeadEntity::new, MobCategory.MISC)
					.properties(e -> e.sized(0.4F, 0.4F).clientTrackingRange(10))
					.attributes(DollEntity::createAttributes)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.renderer(() -> SekibankiHeadRenderer::new)
					.register();

			STRAY_DOLL = GensokyoLegacy.REGISTRATE
					.entity("stray_doll", StrayDollEntity::new, MobCategory.MONSTER)
					.properties(e -> e.sized(0.4F, 0.9F).clientTrackingRange(10))
					.attributes(StrayDollEntity::createAttributes)
					.tag(EntityTypeTags.FALL_DAMAGE_IMMUNE)
					.loot(EntityLootGen::strayDoll)
					.spawnPlacement(SpawnPlacementTypes.ON_GROUND,
							Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MobSpawnRules::hostileGround,
							RegisterSpawnPlacementsEvent.Operation.REPLACE)
					.spawnEgg(0xE6D5B8, 0x8B6B4A).build()
					.renderer(() -> StrayDollRenderer::new)
					.register();

			STRAY_GHOST = GensokyoLegacy.REGISTRATE
					.entity("stray_ghost", StrayGhostEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 0.9F).clientTrackingRange(10))
					.attributes(StrayGhostEntity::createAttributes)
					.tag(EntityTypeTags.FALL_DAMAGE_IMMUNE)
					.loot(EntityLootGen::noLoot)
					.spawnEgg(0xBFD8E6, 0x5A7D8C).build()
					.spawnPlacement(SpawnPlacementTypes.ON_GROUND,
							Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MobSpawnRules::onLitAnimalGround,
							RegisterSpawnPlacementsEvent.Operation.REPLACE)
					.renderer(() -> StrayGhostRenderer::new)
					.register();

			GHOST = GensokyoLegacy.REGISTRATE
					.entity("ghost", GhostEntity::new, MobCategory.MISC)
					.properties(e -> e.sized(0.4F, 0.9F).clientTrackingRange(10))
					.attributes(DollEntity::createAttributes)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.renderer(() -> GhostRenderer::new)
					.register();

			FROZEN_FROG = GensokyoLegacy.REGISTRATE
					.<FrozenFrog>entity("frozen_frog", FrozenFrog::new, MobCategory.MISC)
					.properties(p -> p.sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10))
					.renderer(() -> ThrownItemRenderer::new)
					.register();

			FAIRY_ICE = GensokyoLegacy.REGISTRATE
					.<FairyIce>entity("fairy_ice_crystal", FairyIce::new, MobCategory.MISC)
					.properties(p -> p.sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10))
					.renderer(() -> ThrownItemRenderer::new)
					.register();

			HEXBREW_BOTTLE = GensokyoLegacy.REGISTRATE
					.<HexBrewBottleEntity>entity("hexbrew_bottle", HexBrewBottleEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10))
					.renderer(() -> ThrownItemRenderer::new)
					.register();

			// the thrown iron dagger: same danmaku bullet, but it returns to its owner
			// instead of vanishing, so it needs its own entity type
			IRON_DAGGER = GensokyoLegacy.REGISTRATE
					.<IronDaggerBulletEntity>entity("iron_dagger", IronDaggerBulletEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> ItemBulletRenderer::new)
					.register();

			// the butterfly danmaku: same bullet, but it leaves a petal trail, so it needs its own
			// entity type
			BUTTERFLY_DANMAKU = GensokyoLegacy.REGISTRATE
					.<ButterflyDanmakuBulletEntity>entity("butterfly_danmaku", ButterflyDanmakuBulletEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> ItemBulletRenderer<ButterflyDanmakuBulletEntity>::new)
					.register();

			// the water droplet: same bullet, but it leaves a wake of falling drops, so it needs its own
			// entity type
			WATER_DROPLET = GensokyoLegacy.REGISTRATE
					.<WaterDropletBulletEntity>entity("droplet_danmaku", WaterDropletBulletEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> ItemBulletRenderer<WaterDropletBulletEntity>::new)
					.register();

			// the directly thrown coin: same bullet, but it leaves the paid coin where it lands
			COIN = GensokyoLegacy.REGISTRATE
					.<CoinDanmakuBulletEntity>entity("coin_danmaku", CoinDanmakuBulletEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> NoFadeBulletRenderer<CoinDanmakuBulletEntity>::new)
					.register();

			// the bounded anchor is a real projectile: the client must see where it stopped
			ANCHOR_HOOK = GensokyoLegacy.REGISTRATE
					.<AnchorHookEntity>entity("minamitsu_anchor", AnchorHookEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(1))
					.renderer(() -> AnchorHookRenderer::new)
					.register();

			// only the unbound anchors stay danmaku, so they keep the fully predicted movement
			ANCHOR_BULLET = GensokyoLegacy.REGISTRATE
					.<AnchorBulletEntity>entity("minamitsu_anchor_unbound", AnchorBulletEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> NoFadeBulletRenderer<AnchorBulletEntity>::new)
					.register();

			// thrown weapons keep their own opacity and sight-line position, unlike danmaku
			NUE_TRIDENT = GensokyoLegacy.REGISTRATE
					.<NueTridentProjectile>entity("nue_trident", NueTridentProjectile::new, MobCategory.MISC)
					.properties(p -> p.sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> NoFadeBulletRenderer<NueTridentProjectile>::new)
					.register();

			// the tower leaves the hand and comes back; the server owns its position every tick
			TREASURE_TOWER = GensokyoLegacy.REGISTRATE
					.<TreasureTowerEntity>entity("treasure_tower", TreasureTowerEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1))
					.renderer(() -> TreasureTowerRenderer::new)
					.register();

			// the quest tower is a plain world object, not the cast projectile
			MISSING_TOWER = GensokyoLegacy.REGISTRATE
					.<MissingTowerEntity>entity("missing_treasure_tower", MissingTowerEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.45F, 0.45F).clientTrackingRange(12).updateInterval(2))
					.renderer(() -> MissingTowerRenderer::new)
					.register();

			// the straight-fired danmaku bullet; homing rockets stay a separate GeoEntity missile
			MECHA_BULLET = GensokyoLegacy.REGISTRATE
					.<ItemBulletEntity>entity("mecha_bullet", ItemBulletEntity::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.4F).clientTrackingRange(4).updateInterval(1 << 16))
					.renderer(() -> NoFadeBulletRenderer<ItemBulletEntity>::new)
					.register();

			MECHA_MISSILE = GensokyoLegacy.REGISTRATE
					.<MechaMissile>entity("mecha_missile", MechaMissile::new, MobCategory.MISC)
					.properties(p -> p.sized(0.3F, 0.3F).clientTrackingRange(6).updateInterval(2))
					.renderer(() -> MechaMissileRenderer::new)
					.register();

			MECHA_LANDMINE = GensokyoLegacy.REGISTRATE
					.<MechaLandmine>entity("mecha_landmine", MechaLandmine::new, MobCategory.MISC)
					.properties(p -> p.sized(0.4F, 0.2F).clientTrackingRange(6).updateInterval(2))
					.renderer(() -> MechaLandmineRenderer::new)
					.register();
		}

		// characters
		{

			PLAIN_FAIRY = GensokyoLegacy.REGISTRATE
					.entity("plain_fairy", PlainFairyEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(FairyEntity::createAttributes)
					.renderer(() -> PlainFairyRenderer::new)
					.loot(EntityLootGen::noLoot)
					.spawnPlacement(SpawnPlacementTypes.ON_GROUND,
							Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PlainFairyEntity::checkFairySpawnRules,
							RegisterSpawnPlacementsEvent.Operation.REPLACE)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_FAIRY)
					.register();
			EntityInteractions.register(PLAIN_FAIRY.getId(), PlainFairyEntity::interactions);

			CIRNO = GensokyoLegacy.REGISTRATE
					.entity("cirno", CirnoEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(CirnoEntity::createAttributes)
					.renderer(() -> CirnoRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_CIRNO)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_CIRNO)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			EntityInteractions.register(CIRNO.getId(), CirnoEntity::interactions);

			REIMU = GensokyoLegacy.REGISTRATE
					.entity("hakurei_reimu", ReimuEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> ReimuRenderer::new)
					.loot(EntityLootGen::reimu)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_REIMU)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_REIMU)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			MARISA = GensokyoLegacy.REGISTRATE
					.entity("kirisame_marisa", MarisaEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> MarisaRenderer::new)
					.loot(EntityLootGen::marisa)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_MARISA)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_MARISA)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			MORICHIKA = GensokyoLegacy.REGISTRATE
					.entity("morichika_rinnosuke", MorichikaEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(GeneralYoukaiEntity::createAttributes)
					.renderer(() -> MorichikaRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_MORICHIKA)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_MORICHIKA)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			ALICE = GensokyoLegacy.REGISTRATE
					.entity("alice_margatroid", AliceEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> AliceRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_ALICE)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_ALICE)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			IZAYOI_SAKUYA = GensokyoLegacy.REGISTRATE
					.entity("izayoi_sakuya", SakuyaEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> SakuyaRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_SAKUYA)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_SAKUYA)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			IBUKI_SUIKA = GensokyoLegacy.REGISTRATE
					.entity("ibuki_suika", SuikaEntity::new, MobCategory.MONSTER)
					.properties(e -> e.sized(0.5F, 1.9f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> SuikaRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_SUIKA)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_SUIKA)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			SAIGYOUJI_YUYUKO = GensokyoLegacy.REGISTRATE
					.entity("saigyouji_yuyuko", YuyukoEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.5F, 1.9f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> YuyukoRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_YUYUKO)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_YUYUKO)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			MINAMITSU = GensokyoLegacy.REGISTRATE
					.entity("murasa_minamitsu", MinamitsuEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> MinamitsuRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_MINAMITSU)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_MINAMITSU)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			NAZRIN = GensokyoLegacy.REGISTRATE
					.entity("nazrin", NazrinEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> NazrinRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_NAZRIN)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_NAZRIN)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			KAWASHIRO_NITORI = GensokyoLegacy.REGISTRATE
					.entity("kawashiro_nitori", NitoriEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> NitoriRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_NITORI)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_NITORI)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			HIJIRI_BYAKUREN = GensokyoLegacy.REGISTRATE
					.entity("hijiri_byakuren", ByakurenEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> ByakurenRenderer::new)
					.loot(EntityLootGen::noLoot)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			HOUJUU_NUE = GensokyoLegacy.REGISTRATE
					.entity("houjuu_nue", NueEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(BossYoukaiEntity::createAttributes)
					.renderer(() -> NueRenderer::new)
					.loot(EntityLootGen::noLoot)
					.dataMap(GLMeta.GIFT_PREFERENCE.reg(), GIFT_NUE)
					.dataMap(GLMeta.PARTY_TASTE.reg(), TASTE_NUE)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			MYSTIA_LORELEI = GensokyoLegacy.REGISTRATE
					.entity("mystia_lorelei", MystiaEntity::new, MobCategory.CREATURE)
					.properties(e -> e.sized(0.4F, 1.8f).clientTrackingRange(10))
					.attributes(GeneralYoukaiEntity::createAttributes)
					.renderer(() -> MystiaRenderer::new)
					.loot(EntityLootGen::mystia)
					.tag(GLTagGen.CARRYON_BLACKLIST)
					.register();

			// no summon method or loot yet: only spawned in-game for the fight
			MECHA_BOT = GensokyoLegacy.REGISTRATE
					.entity("mecha_bot", MechaBotEntity::new, MobCategory.CREATURE)
					.properties(p -> p.sized(1.2F, 2.4F).clientTrackingRange(16).updateInterval(1))
					.attributes(MechaBotEntity::createAttributes)
					.renderer(() -> MechaBotRenderer::new)
					.loot(EntityLootGen::noLoot)
					.tag(GLTagGen.CARRYON_BLACKLIST, EntityTypeTags.FALL_DAMAGE_IMMUNE)
					.register();
		}

	}

	public static void register() {

	}

}
