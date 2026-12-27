package dev.xkmc.gensokyolegacy.init.registrate;

import com.mojang.serialization.Codec;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.content.item.SpellItem;
import dev.xkmc.danmakuapi.init.data.DanmakuTagGen;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.gensokyolegacy.content.attachment.doll.DollInventory;
import dev.xkmc.gensokyolegacy.content.attachment.party.item.InvitationLetterItem;
import dev.xkmc.gensokyolegacy.content.attachment.party.item.PartyWand;
import dev.xkmc.gensokyolegacy.content.attachment.party.item.PartyWandData;
import dev.xkmc.gensokyolegacy.content.block.deco.shelf.MorichikaOfferData;
import dev.xkmc.gensokyolegacy.content.block.functional.portal.PortalSide;
import dev.xkmc.gensokyolegacy.content.client.model.FairyGarlandHatModel;
import dev.xkmc.gensokyolegacy.content.client.model.HatModel;
import dev.xkmc.gensokyolegacy.content.client.model.SuwakoHatModel;
import dev.xkmc.gensokyolegacy.content.client.render.UmbrellaArmPose;
import dev.xkmc.gensokyolegacy.content.client.render.WaterPistolArmPose;
import dev.xkmc.gensokyolegacy.content.entity.dolls.SekibankiHeadEntity;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorItem;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorMode;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorModel;
import dev.xkmc.gensokyolegacy.content.item.anchor.DropletDanmakuItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackHose;
import dev.xkmc.gensokyolegacy.content.item.boss.MechaLandmineItem;
import dev.xkmc.gensokyolegacy.content.item.character.*;
import dev.xkmc.gensokyolegacy.content.item.common.DefaultedItem;
import dev.xkmc.gensokyolegacy.content.item.currency.CoinItem;
import dev.xkmc.gensokyolegacy.content.item.currency.CoinStackItem;
import dev.xkmc.gensokyolegacy.content.item.currency.JoonLotteryItem;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveItem;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveMode;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveModel;
import dev.xkmc.gensokyolegacy.content.item.debug.*;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollItem;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollModel;
import dev.xkmc.gensokyolegacy.content.item.doll.*;
import dev.xkmc.gensokyolegacy.content.item.ghost.BoneFluteItem;
import dev.xkmc.gensokyolegacy.content.item.ghost.ButterflyDanmakuItem;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanItem;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanMode;
import dev.xkmc.gensokyolegacy.content.item.gift.*;
import dev.xkmc.gensokyolegacy.content.item.glove.DollGloveItem;
import dev.xkmc.gensokyolegacy.content.item.glove.DollGloveModel;
import dev.xkmc.gensokyolegacy.content.item.hakkero.Hakkero;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroData;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroMode;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroPrototype;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.StarDanmakuItem;
import dev.xkmc.gensokyolegacy.content.item.ingredient.FairyDustItem;
import dev.xkmc.gensokyolegacy.content.item.ingredient.FairyIceItem;
import dev.xkmc.gensokyolegacy.content.item.ingredient.FrozenFrogItem;
import dev.xkmc.gensokyolegacy.content.item.ingredient.MysticalThreadItem;
import dev.xkmc.gensokyolegacy.content.item.nue.NueTridentItem;
import dev.xkmc.gensokyolegacy.content.item.nue.UfoItem;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.GLTalismans;
import dev.xkmc.gensokyolegacy.content.item.tool.*;
import dev.xkmc.gensokyolegacy.content.item.treasure.TreasureTower;
import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaItem;
import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaModel;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaMode;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaSlots;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaTravelData;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaUnlock;
import dev.xkmc.gensokyolegacy.content.spell.item.*;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.data.loot.GiftBoxLootGen;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks;
import dev.xkmc.l2core.init.reg.registrate.SimpleEntry;
import dev.xkmc.l2core.init.reg.simple.DCReg;
import dev.xkmc.l2core.init.reg.simple.DCVal;
import dev.xkmc.l2core.init.reg.simple.EnumCodec;
import dev.xkmc.l2core.util.DCStack;
import dev.xkmc.l2itemselector.init.data.L2ISTagGen;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.FrogVariant;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.SeededContainerLoot;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.util.Locale;
import java.util.UUID;

public class GLItems {

	public static final SimpleEntry<CreativeModeTab> TAB;

	public static final ItemEntry<FairyIceItem> FAIRY_ICE_CRYSTAL;
	public static final ItemEntry<FairyDustItem> FAIRY_DUST;
	public static final ItemEntry<FrozenFrogItem> FROZEN_FROG_COLD, FROZEN_FROG_WARM, FROZEN_FROG_TEMPERATE;
	public static final ItemEntry<Item> MYSTICAL_STRAW;
	public static final ItemEntry<MysticalThreadItem> MYSTICAL_THREAD;

	public static final ItemEntry<CoinItem> COIN;
	public static final ItemEntry<CoinStackItem> COIN_STACK;
	public static final ItemEntry<JoonLotteryItem> JOON_LOTTERY;

	public static final ItemEntry<Item> HAKUREI_GOHEI;

	public static final ItemEntry<SpellItem> REIMU_SPELL, MARISA_SPELL, SANAE_SPELL, YUKARI_SPELL_BUTTERFLY, YUKARI_SPELL_LASER, MYSTIA_SPELL, SAKUYA_SPELL;

	public static final ItemEntry<StrawHatItem> STRAW_HAT;
	public static final ItemEntry<SuwakoHatItem> SUWAKO_HAT;
	public static final ItemEntry<KoishiHatItem> KOISHI_HAT;
	public static final ItemEntry<FairyGarlandItem> FAIRY_GARLAND_HAT;

	public static final ItemEntry<HakkeroPrototype> MINI_HAKKERO_PROTOTYPE;
	public static final ItemEntry<Hakkero> MINI_HAKKERO;
	public static final ItemEntry<CentiPickaxe> CENTIPICKAXE;
	public static final ItemEntry<Dowser> DOWSER;
	public static final ItemEntry<MermaidPearl> MERMAID_PEARL;
	public static final ItemEntry<CatBell> CAT_BELL;
	public static final ItemEntry<NitoriWrenchItem> NITORI_WRENCH;
	public static final ItemEntry<MystiaFishingRodItem> MYSTIA_FISHING_ROD;
	public static final ItemEntry<TreasureTower> TREASURE_TOWER;
	public static final ItemEntry<IronDaggerItem> IRON_DAGGER;
	public static final ItemEntry<DaggerGloveItem> DAGGER_GLOVE;

	public static final ItemEntry<AnchorItem> MINAMITSU_ANCHOR;
	public static final ItemEntry<DevilScrollItem> DEVILS_SCROLL;
	public static final ItemEntry<DanmakuItem> ANCHOR_WET;
	public static final ItemEntry<DropletDanmakuItem> DROPLET;
	public static final ItemEntry<NueTridentItem> NUE_TRIDENT;
	public static final ItemEntry<UfoItem> BLUE_UFO, RED_UFO, GREEN_UFO;
	public static final ItemEntry<GiftBoxItem> GIFT_BOX;
	public static final ItemEntry<MechaLandmineItem> MECHA_LANDMINE_ITEM;

	public static final ItemEntry<DrinkGiftItem> TENGU_SAKE, GHOST_SAKE, LUCKY_TEA, ZUN_BEER, GOLDEN_LOTUS_TEA;
	public static final ItemEntry<GourdItem> IBUKI_GOURD;
	public static final ItemEntry<Item> FAIRY_CAKE;
	public static final ItemEntry<MagicBookItem> MAGIC_BOOK;
	public static final ItemEntry<Item> MAGIC_CANDY, KAPPA_BENTO, GHOST_DANGO;
	public static final ItemEntry<Item> LAMPREY;
	public static final ItemEntry<Item> GRILLED_MUSHROOM, GRILLED_SQUID, GRILLED_LAMPREY;
	public static final ItemEntry<Item> RICE_BALL;
	public static final ItemEntry<FancyFanItem> FANCY_FAN;

	public static final ItemEntry<DebugGlasses> DEBUG_GLASSES;
	public static final ItemEntry<DebugWand> DEBUG_WAND;
	public static final ItemEntry<StructureWand> STRUCTURE_WAND;
	public static final ItemEntry<StructureMirrorStick> STRUCTURE_MIRROR_STICK;
	public static final ItemEntry<InteriorWandItem> INTERIOR_WAND;
	public static final ItemEntry<DoorDebugItem> DOOR_DEBUG_WAND;
	public static final ItemEntry<PartyWand> PARTY_WAND;

	public static final ItemEntry<BorderUmbrellaItem> BORDER_UMBRELLA;

	public static final ItemEntry<BroomItem> BROOM;

	public static final ItemEntry<DollItem> DOLL;

	/**
	 * The Sekibanki head gadget: a doll item that summons its own kind and carries nothing.
	 */
	public static final ItemEntry<SekibankiHeadItem> SEKIBANKI_HEAD;

	public static final ItemEntry<BoneFluteItem> BONE_FLUTE;

	public static final ItemEntry<YuyukoFanItem> YUYUKO_FAN;

	public static final ItemEntry<DollGloveItem> DOLL_GLOVE;

	public static final ItemEntry<DollLanceItem> DOLL_LANCE;

	public static final ItemEntry<ZunTrumpetItem> ZUN_TRUMPET;

	public static final ItemEntry<MiniShieldItem> MINI_SHIELD;

	public static final ItemEntry<StarDanmakuItem> STAR;
	public static final ItemEntry<ButterflyDanmakuItem> PINK_BUTTERFLY, BLUE_BUTTERFLY;
	public static final ItemEntry<StarWandItem> STAR_WAND;
	public static final ItemEntry<NitoriWaterPistolItem> NITORI_WATER_PISTOL;
	public static final ItemEntry<StrangeGlassesItem> STRANGE_GLASSES;
	public static final ItemEntry<IceWingsItem> ICE_WINGS;
	public static final ItemEntry<FairyWingsItem> FAIRY_WINGS;

	public static final ItemEntry<InvitationLetterItem> INVITATION_LETTER;
	public static final ItemEntry<Item> KAPPA_MAGNET;
	public static final ItemEntry<Item> IRON_DRAGONFLY;
	public static final ItemEntry<Item> AIR_TANK;
	public static final ItemEntry<Item> FLUID_TANK;
	public static final ItemEntry<Item> STACKING_UPGRADE;
	public static final ItemEntry<Item> FLUID_STACKING_UPGRADE;
	public static final ItemEntry<Item> DOLL_UPGRADE;
	public static final ItemEntry<BackpackHose> BACKPACK_HOSE;

	private static final DCReg DC = DCReg.of(GensokyoLegacy.REG);
	public static final DCVal<HakkeroPrototype.Data> DC_HAKKERO_PROTOTYPE = DC.reg("mini_furnace_1_data", HakkeroPrototype.Data.class, false);
	// all four constants, not just the lit ones: EnumCodec writes the enum ordinal and reads it back as an
	// index into the array it was given, so a subset decodes every mode to the wrong one. OFF is never stored.
	public static final DCVal<HakkeroMode> DC_HAKKERO_MODE = DC.enumVal("mini_furnace_2_mode", EnumCodec.of(HakkeroMode.class, HakkeroMode.values()));
	public static final DCVal<HakkeroData> DC_HAKKERO_INV = DC.reg("mini_furnace_2_inv", HakkeroData.class, false);
	public static final DCVal<UUID> DC_UUID = DC.uuid("uuid");
	public static final DCVal<PortalSide> DC_PORTAL_SIDE = DC.enumVal("portal_side", EnumCodec.of(PortalSide.class, PortalSide.values()));
	public static final DCVal<UUID> DC_DEBUG_YOUKAI = DC.uuid("debug_youkai");
	public static final DCVal<ResourceLocation> DC_OFFER = DC.loc("offer");
	// presence marker on client-side display stacks: draw the wheel icon range instead of the held model
	public static final DCVal<Unit> ICON = DC.unit("icon");
	public static final DCVal<BorderUmbrellaSlots> UMBRELLA_SLOTS = DC.reg("border_umbrella_slots", BorderUmbrellaSlots.class, false);
	public static final DCVal<Integer> UMBRELLA_SLOT_SELECTED = DC.intVal("border_umbrella_slot_selected");
	public static final DCVal<BorderUmbrellaMode> UMBRELLA_TYPE = DC.enumVal("border_umbrella_type", EnumCodec.of(BorderUmbrellaMode.class, BorderUmbrellaMode.values()));
	public static final DCVal<BorderUmbrellaUnlock> UMBRELLA_UNLOCK = DC.reg("border_umbrella_unlock", BorderUmbrellaUnlock.class, false);
	public static final DCVal<Boolean> UMBRELLA_TRAVEL_UNLOCK =
			DC.reg("border_umbrella_travel_unlocked", Codec.BOOL, ByteBufCodecs.BOOL, false);
	public static final DCVal<Boolean> UMBRELLA_CAPTURE_UNLOCK =
			DC.reg("border_umbrella_capture_unlocked", Codec.BOOL, ByteBufCodecs.BOOL, false);
	public static final DCVal<BorderUmbrellaTravelData> UMBRELLA_TRAVEL = DC.reg("border_umbrella_travel", BorderUmbrellaTravelData.class, false);
	public static final DCVal<Integer> UMBRELLA_DISTANCE = DC.intVal("border_umbrella_distance");
	public static final DCVal<DollItemData> DOLL_DATA = DC.reg("doll_item_data", DollItemData.class, false);
	public static final DCVal<DollInventory> DOLL_LOADOUT = DC.reg("doll_loadout", DollInventory.class, false);
	public static final DCVal<DyeColor> DOLL_COLOR = DC.enumVal("doll_color", EnumCodec.of(DyeColor.class, DyeColor.values()));
	public static final DCVal<Integer> DOLL_GLOVE_MODE = DC.intVal("doll_glove_mode");
	public static final DCVal<DaggerGloveMode> DAGGER_GLOVE_MODE = DC.enumVal("dagger_glove_mode", EnumCodec.of(DaggerGloveMode.class, DaggerGloveMode.values()));
	public static final DCVal<ResourceLocation> DAGGER_GLOVE_RUNE = DC.loc("dagger_glove_rune");
	public static final DCVal<Integer> SPIRITUAL_POWER = DC.intVal("spiritual_power");
	public static final DCVal<Integer> SPIRITUAL_POWER_MAX = DC.intVal("spiritual_power_max");
	public static final DCVal<YuyukoFanMode> YUYUKO_FAN_MODE =
			DC.enumVal("yuyuko_fan_mode", EnumCodec.of(YuyukoFanMode.class, YuyukoFanMode.values()));
	public static final DCVal<AnchorMode> ANCHOR_MODE =
			DC.enumVal("anchor_mode", EnumCodec.of(AnchorMode.class, AnchorMode.values()));
	public static final DCVal<Unit> DEVILS_SCROLL_ENABLED = DC.unit("devils_scroll_enabled");
	public static final DCVal<Integer> DEVILS_SCROLL_IDLE = DC.intVal("devils_scroll_idle");
	public static final DCVal<UUID> ANCHOR_LINK = DC.uuid("anchor_link");
	public static final DCVal<DowserHalf> DOWSER_HALF =
			DC.enumVal("dowser_half", EnumCodec.of(DowserHalf.class, DowserHalf.values()));
	public static final DCVal<DCStack> UFO_CONTENT = DC.stack("ufo_content");
	public static final DCVal<SimpleFluidContent> WATER_PISTOL_TANK =
			DC.reg("water_pistol_tank", SimpleFluidContent.CODEC, SimpleFluidContent.STREAM_CODEC, false);
	public static final DCVal<PartyWandData> PARTY_WAND_DATA = DC.reg("party_wand", PartyWandData.CODEC,
			ByteBufCodecs.fromCodecWithRegistries(PartyWandData.CODEC), false);
	public static final DCVal<StructureMirrorData> STRUCTURE_MIRROR = DC.reg("structure_mirror",
			StructureMirrorData.CODEC, ByteBufCodecs.fromCodecWithRegistries(StructureMirrorData.CODEC), false);
	public static final DCVal<InteriorWandData> INTERIOR_WAND_DATA = DC.reg("interior_wand",
			InteriorWandData.CODEC, ByteBufCodecs.fromCodecWithRegistries(InteriorWandData.CODEC), false);
	public static final DCVal<InteriorWandMode> INTERIOR_WAND_MODE =
			DC.enumVal("interior_wand_mode", EnumCodec.of(InteriorWandMode.class, InteriorWandMode.values()));


	static {
		var reg = GensokyoLegacy.REGISTRATE;

		// hidden
		{

			STAR = reg.item("star_danmaku", p -> new StarDanmakuItem(p.rarity(Rarity.RARE)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/hexbrew/star")))
					.tag(DanmakuItems.Bullet.STAR.tag)
					.register();

			PINK_BUTTERFLY = reg.item("pink_butterfly_danmaku", p -> new ButterflyDanmakuItem(p.rarity(Rarity.RARE),
							DyeColor.PINK, GensokyoLegacy.loc("textures/item/danmaku/pink_butterfly_danmaku.png")))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/danmaku/" + ctx.getName())))
					.tag(DanmakuItems.Bullet.BUTTERFLY.tag)
					.register();

			BLUE_BUTTERFLY = reg.item("blue_butterfly_danmaku", p -> new ButterflyDanmakuItem(p.rarity(Rarity.RARE),
							DyeColor.BLUE, GensokyoLegacy.loc("textures/item/danmaku/blue_butterfly_danmaku.png")))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/danmaku/" + ctx.getName())))
					.tag(DanmakuItems.Bullet.BUTTERFLY.tag)
					.register();

			// spell cards
			{
				REIMU_SPELL = reg
						.item("spell_reimu", p -> new SpellItem(
								p.stacksTo(1), ReimuItemSpell::new, true,
								() -> DanmakuItems.Bullet.CIRCLE.get(DyeColor.RED).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
						.lang("Reimu's Spellcard \"Innate Dream\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();

				MARISA_SPELL = reg
						.item("spell_marisa", p -> new SpellItem(
								p.stacksTo(1), MarisaItemSpell::new, false,
								() -> DanmakuItems.Laser.LASER.get(DyeColor.WHITE).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
						.lang("Marisa's Spellcard \"Master Spark\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();

				SANAE_SPELL = reg
						.item("spell_sanae", p -> new SpellItem(
								p.stacksTo(1), SanaeItemSpell::new, false,
								() -> DanmakuItems.Bullet.SPARK.get(DyeColor.GREEN).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
						.lang("Sanae's Spellcard \"Inherited Ritual\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();

				YUKARI_SPELL_BUTTERFLY = reg
						.item("spell_yukari_butterfly", p -> new SpellItem(
								p.stacksTo(1), YukariItemSpellButterfly::new, false,
								() -> DanmakuItems.Bullet.BUTTERFLY.get(DyeColor.MAGENTA).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/spell_yukari")))
						.lang("Barrier \"Double Black Death Butterfly\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();

				YUKARI_SPELL_LASER = reg
						.item("spell_yukari_laser", p -> new SpellItem(
								p.stacksTo(1), YukariItemSpellLaser::new, false,
								() -> DanmakuItems.Laser.LASER.get(DyeColor.RED).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/spell_yukari")))
						.lang("Barrier \"Mesh of Light & Darkness\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();

				MYSTIA_SPELL = reg
						.item("spell_mystia", p -> new SpellItem(
								p.stacksTo(1), MystiaItemSpell::new, false,
								() -> DanmakuItems.Bullet.MENTOS.get(DyeColor.GREEN).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
						.lang("Night Sparrow \"Midnight Chorus Master\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();

				SAKUYA_SPELL = reg
						.item("spell_sakuya", p -> new SpellItem(
								p.stacksTo(1), SakuyaItemSpell::new, true,
								() -> DanmakuItems.Bullet.DAGGER.get(DyeColor.LIGHT_BLUE).get()))
						.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/spell/" + ctx.getName())))
						.lang("Time Sign \"Infinity Blade\"")
						.tag(DanmakuTagGen.PRESET_SPELL).tag(GLTagGen.SPELL_CARD)
						.register();
			}

			// 博丽的御币：装饰物品，手持方式同原版剑
			HAKUREI_GOHEI = reg.item("hakurei_gohei", Item::new)
					.model((ctx, pvd) -> pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Hakurei Gohei").register();
		}

		GLEffects.register();
		GLParticles.register();
		GLDecoBlocks.register();
		GLNaturalBlocks.register();

		TAB = reg.buildModCreativeTab("ingredients", "Gensokyo Legacy - Ingredients",
				e -> e.icon(GLItems.DOLL_GLOVE::asStack));

		// currency
		{
			COIN = reg.item("coin", CoinItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/currency/" + ctx.getName())))
					.lang("Coin").register();
			// eight to a stack, unlike the nine-to-a-block metals: see GLRecipeGen for the two recipes
			COIN_STACK = reg.item("coin_stack", CoinStackItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/currency/" + ctx.getName())))
					.lang("Coin Stack").register();
			JOON_LOTTERY = reg.item("joon_lottery", JoonLotteryItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/currency/" + ctx.getName())))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(3, 3, 64, 64))
					.lang("Joon's Lottery Ticket").register();
		}

		// ingredients
		{

			MYSTICAL_STRAW = reg.item("mystical_straw", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.register();
			MYSTICAL_THREAD = reg.item("mystical_thread", MysticalThreadItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.lang("Mystical Thread")
					.register();
			FAIRY_DUST = reg.item("fairy_dust", FairyDustItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.lang("Fairy Dust").register();
			FAIRY_ICE_CRYSTAL = reg.item("fairy_ice_crystal", FairyIceItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.register();
			// the three variants share a line of gift data: FROG neutral is 0, so only a fairy
			// will take one, and she takes it at twice the worth
			FROZEN_FROG_COLD = reg.item("frozen_frog_cold",
							p -> new FrozenFrogItem(p.stacksTo(16), FrogVariant.COLD))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(3, 1000, GiftType.FROG))
					.register();
			FROZEN_FROG_WARM = reg.item("frozen_frog_warm",
							p -> new FrozenFrogItem(p.stacksTo(16), FrogVariant.WARM))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(3, 1000, GiftType.FROG))
					.register();
			FROZEN_FROG_TEMPERATE = reg.item("frozen_frog_temperate",
							p -> new FrozenFrogItem(p.stacksTo(16), FrogVariant.TEMPERATE))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/ingredient/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(3, 1000, GiftType.FROG))
					.register();

			INVITATION_LETTER = reg.item("invitation_letter", InvitationLetterItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/" + ctx.getName())))
					.properties(p -> p.stacksTo(16))
					.lang("Invitation Letter").register();

		}

		// fish
		{
			LAMPREY = reg.item("lamprey", p -> new Item(p.food(food(2, 0.3f))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/food/" + ctx.getName())))
					.lang("Lamprey").register();
		}

		// grilled foods
		{
			// Mystia's own menu: no recipe, she stocks them on a grill for coins.
			GRILLED_MUSHROOM = reg.item("grilled_mushroom", p -> new Item(p.food(
							new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).alwaysEdible().build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/food/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(3, 1000, GiftType.FOOD))
					.lang("Grilled Mushroom").register();
			GRILLED_SQUID = reg.item("grilled_squid", p -> new Item(p.food(
							new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).alwaysEdible()
									.effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 400), 1).build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/food/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(4, 1000, GiftType.FOOD))
					.lang("Grilled Squid").register();
			GRILLED_LAMPREY = reg.item("grilled_lamprey", p -> new Item(p.food(
							new FoodProperties.Builder().nutrition(8).saturationModifier(0.8f).alwaysEdible()
									.effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 1200), 1).build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/food/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(5, 1000, GiftType.FOOD))
					.lang("Grilled Lamprey").register();
			// The plain staple she hands back; not on the menu, so no grill price.
			RICE_BALL = reg.item("rice_ball", p -> new Item(p.food(food(6, 0.6f))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/food/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(2, 1000, GiftType.FOOD))
					.lang("Rice Ball").register();
		}

		// gifts
		{
			// A shelf offer is priced at the gift's own favor up to double, and stocked a few at a time. The
			// fan and the book are doubled again and stocked one.
			TENGU_SAKE = reg.item("tengu_sake", p -> new DrinkGiftItem(p.food(sake(
							new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1),
							new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0)))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(5, 1000, GiftType.ALCOHOL))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(GLTagGen.MORICHIKA_GIFTS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(5, 10, 3, 6))
					.lang("Tengu Sake").register();

			// amplifiers are 0-based, so strength III is 2 and resistance I is 0
			GHOST_SAKE = reg.item("ghost_sake", p -> new DrinkGiftItem(p.food(sake(
							new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1),
							new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0)))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(5, 1000, GiftType.ALCOHOL))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(GLTagGen.MORICHIKA_GIFTS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(5, 10, 3, 6))
					.lang("Ghost Sake").register();

			// Suika's gourd: the ghost sake poured into something with no bottom. Same drink and effects, and
			// nothing ever runs out — the stack goes back into the hand untouched (see GourdItem).
			IBUKI_GOURD = reg.item("ibuki_gourd", p -> new GourdItem(p.stacksTo(1).food(gourd(
							new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1),
							new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0)))))
					// Hand-authored Blockbench model in models/custom: the base for every display but the gui, which
					// takes the flat 16x16 icon — the same split as the doll lance (doc/design/doll/item.md §9).
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/" + ctx.getName())));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.lang("Ibuki Gourd").register();

			FAIRY_CAKE = reg.item("fairy_cake", p -> new Item(p
							.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3f)
									.effect(() -> new MobEffectInstance(GLEffects.FLOATING, 600), 1).build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(3, 1000, GiftType.FOOD))

					.lang("Fairy Cake").register();

			MAGIC_BOOK = reg.item("magic_book", MagicBookItem::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(6, 1000, GiftType.BOOK))
					.dataMap(NeoForgeDataMaps.FURNACE_FUELS, new FurnaceFuel(40000))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(GLTagGen.MORICHIKA_GIFTS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(12, 24, 1, 1))
					.lang("Obscure Magic Book").register();

			// Reimu's own lucky tea: the only DRINK gift, so a character who spurns spirits can still
			// be given something to drink. DIG_SPEED is the one effect that is haste on a mob and
			// looting on an item, so this reads as luck at digging rather than as speed.
			LUCKY_TEA = reg.item("lucky_tea", p -> new DrinkGiftItem(p.food(sake(
							new MobEffectInstance(GLEffects.LOOTING, 3600, 0),
							new MobEffectInstance(GLEffects.HAKUREI_BLESS, 3600, 0)))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(4, 1000, GiftType.DRINK))
					.lang("Hakurei's Lucky Tea").register();

			GOLDEN_LOTUS_TEA = reg.item("golden_lotus_tea", p -> new DrinkGiftItem(p.food(sake(
							new MobEffectInstance(MobEffects.REGENERATION, 600, 0),
							new MobEffectInstance(GLEffects.SPIRITUAL, 600, 0)))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(4, 1000, GiftType.DRINK))
					.lang("Golden Lotus Tea").register();

			// haste II: the same effect as the tea's, one potency up
			ZUN_BEER = reg.item("zun_beer", p -> new DrinkGiftItem(p.food(sake(
							new MobEffectInstance(MobEffects.DIG_SPEED, 600, 1)))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(5, 1000, GiftType.ALCOHOL))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(GLTagGen.MORICHIKA_GIFTS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(5, 10, 3, 6))
					.lang("Zun Beer").register();

			// The two food gifts are actual meals, so they carry nutrition and the player can eat them
			// too; the sakes above cannot, being drinks rather than food.
			MAGIC_CANDY = reg.item("magic_candy", p -> new Item(p
							.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).alwaysEdible()
									.effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 600, 0), 1).build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(2, 1000, GiftType.FOOD))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(GLTagGen.MORICHIKA_GIFTS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(2, 4, 3, 6))
					.lang("Magic Candy").register();

			KAPPA_BENTO = reg.item("kappa_bento", p -> new Item(p
							.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f)
									.effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 600, 0), 1).build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(4, 1000, GiftType.FOOD))
					.lang("Kappa Bento").register();

			// Yuyuko's ghost dango: a ghost-themed sweet that feeds the spiritual pool of every
			// carrier the eater has, not just the one in hand
			GHOST_DANGO = reg.item("ghost_dango", p -> new Item(p
							.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).alwaysEdible()
									.effect(() -> new MobEffectInstance(GLEffects.SPIRITUAL, 1200, 1), 1).build())))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(10, 1000, GiftType.FOOD))
					.lang("Ghost Dango").register();

			// a fan is for looking at, and for blowing
			FANCY_FAN = reg.item("fancy_fan", FancyFanItem::new)
					.model((ctx, pvd) -> pvd.handheld(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.dataMap(GLMeta.GIFT_DATA.reg(), new GiftItemData(5, 1000, GiftType.COLLECTION))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(GLTagGen.MORICHIKA_GIFTS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(10, 20, 1, 1))
					.lang("Fancy Fan").register();

			// the box rolls its loot table on opening; a zero seed means a fresh roll each time
			GIFT_BOX = reg.item("gift_box", p -> new GiftBoxItem(p.stacksTo(16).rarity(Rarity.UNCOMMON)
							.component(DataComponents.CONTAINER_LOOT, new SeededContainerLoot(GiftBoxLootGen.GIFT_BOX_LOOT, 0L))))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/gift/" + ctx.getName())))
					.lang("Gift Box").register();
		}

		// tools
		{
			var head = ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "head"));
			var back = ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "back"));
			MINI_HAKKERO_PROTOTYPE = reg.item("mini_hakkero_prototype", HakkeroPrototype::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(16, 24, 1, 1))
					.lang("Mini Hakkero [Prototype]").register();

			// Marisa's rebuild of the prototype: same shape, its own darker texture
			MINI_HAKKERO = reg.item("mini_hakkero", Hakkero::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Mini Hakkero").register();

			CENTIPICKAXE = reg.item("centipickaxe", CentiPickaxe::new)
					.model((ctx, pvd) -> pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.tab(TAB.key(), (a, b) -> b.accept(DefaultedItem.of(a.get(), b.getParameters().holders())))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(4, 6, 1, 1))
					.lang("Centipeck").register();

			DOWSER = reg.item("dowser", Dowser::new)
					.model((ctx, pvd) -> {
						var base = pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName()));
						// both halves are the same item: the component picks the model, emitted ascending for the bake
						for (var half : DowserHalf.values()) {
							String name = half.name().toLowerCase(Locale.ROOT);
							base.override()
									.predicate(GensokyoLegacy.loc("dowser_half"), half.ordinal() + 1)
									.model(pvd.withExistingParent("item/" + ctx.getName() + "_" + name, "item/handheld")
											.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_" + name)))
									.end();
						}
					})
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(12, 18, 1, 1))
					.lang("Nazrin's Dowser").register();

			MERMAID_PEARL = reg.item("mermaid_pearl", MermaidPearl::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(4, 6, 3, 5))
					.lang("Mermaid's Pearl").register();

			CAT_BELL = reg.item("cat_bell", CatBell::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(8, 12, 1, 1))
					.lang("Cat Bell").register();

			NITORI_WRENCH = reg.item("nitori_wrench", NitoriWrenchItem::new)
					.model((ctx, pvd) -> pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Nitori's Wrench").tab(TAB.key())
					.register();

			KAPPA_MAGNET = reg.item("kappa_magnet", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
					.lang("Kappa Magnet").tab(TAB.key())
					.register();

			IRON_DRAGONFLY = reg.item("iron_dragonfly", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
					.lang("Iron Dragonfly").tab(TAB.key())
					.register();

			// air tank and hose still borrow textures
			AIR_TANK = reg.item("air_tank", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/kappa_magnet")))
					.lang("Air Tank").tab(TAB.key())
					.register();

			FLUID_TANK = reg.item("fluid_tank", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/fluid_tank_upgrade")))
					.lang("Fluid Tank").tab(TAB.key())
					.register();

			STACKING_UPGRADE = reg.item("stacking_upgrade", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
					.lang("Stacking Upgrade").tab(TAB.key())
					.register();

			FLUID_STACKING_UPGRADE = reg.item("fluid_stacking_upgrade", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
					.lang("Fluid Stacking Upgrade").tab(TAB.key())
					.register();

			DOLL_UPGRADE = reg.item("doll_upgrade", Item::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/backpack/" + ctx.getName())))
					.lang("Doll Upgrade").tab(TAB.key())
					.register();

			BACKPACK_HOSE = reg.item("backpack_hose", BackpackHose::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/debug_wand")))
					.lang("Backpack Hose").tab(TAB.key())
					.register();

			MYSTIA_FISHING_ROD = reg.item("mystia_fishing_rod",
							p -> new MystiaFishingRodItem(p.durability(256)))
					.model((ctx, pvd) -> {
						var base = pvd.withExistingParent("item/" + ctx.getName(), "item/handheld_rod")
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName()));
						base.override()
								.predicate(GensokyoLegacy.loc("cast"), 1)
								.model(pvd.withExistingParent("item/" + ctx.getName() + "_cast", "item/handheld_rod")
										.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_cast")))
								.end();
					})
					.tag(GLTagGen.WRENCH_REPAIRABLE, ItemTags.FISHING_ENCHANTABLE, ItemTags.DURABILITY_ENCHANTABLE)
					.lang("Night Sparrow's Fishing Rod").tab(TAB.key())
					.register();

			TREASURE_TOWER = reg.item("treasure_tower", TreasureTower::new)
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Treasure Tower")
					.tab(TAB.key())
					.tag(L2ISTagGen.SELECTABLE, GLTagGen.SPIRITUAL_TOOLS)
					.register();

			BORDER_UMBRELLA = reg.item("border_umbrella", BorderUmbrellaItem::new)
					.model(BorderUmbrellaModel::model)
					.clientExtension(() -> () -> UmbrellaArmPose.INSTANCE)
					.lang("Border Umbrella").tab(TAB.key(), BorderUmbrellaItem::fillCreativeModeTab)
					.tag(L2ISTagGen.SELECTABLE)
					.register();

			BROOM = reg.item("broom", BroomItem::new)
					.model((ctx, pvd) -> pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Flying Broom").tab(TAB.key())
					.register();

			DOLL = reg.item("doll", p -> new DollItem(p.stacksTo(1)))
					.model((ctx, pvd) -> genLayeredItemModel(ctx.getName(), pvd))
					.color(() -> () -> DollItem::getColor)
					.lang("Doll")
					.tab(TAB.key(), (a, b) -> b.accept(DollItem.blank()))
					.register();


			// a gadget: a kind of its own, and a plain item since none of it survives the round trip (gadget.md §2)
			SEKIBANKI_HEAD = reg.item("sekibanki_head", p -> new SekibankiHeadItem(p.stacksTo(1), SekibankiHeadEntity.TYPE))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/doll/" + ctx.getName())))
					.lang("Sekibanki's Head")
					.tab(TAB.key())
					.register();

			BONE_FLUTE = reg.item("bone_flute", p -> new BoneFluteItem(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Bone Flute")
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(12, 18, 1, 1))
					.tab(TAB.key())
					.register();

			YUYUKO_FAN = reg.item("yuyuko_fan", p -> new YuyukoFanItem(p.stacksTo(1)))
					.model((ctx, pvd) -> {
						var base = pvd.handheld(ctx, pvd.modLoc("item/yuyuko_fan/" + ctx.getName()));
						var modes = YuyukoFanMode.values();
						for (int i = 0; i < modes.length; i++) {
							String name = modes[i].name().toLowerCase(Locale.ROOT);
							base.override()
									.predicate(GensokyoLegacy.loc("yuyuko_fan_mode"), i)
									.model(pvd.withExistingParent("item/yuyuko_fan_" + name, "item/handheld")
											.texture("layer0", pvd.modLoc("item/yuyuko_fan/" + modes[i].textureName())))
									.end();
						}
						// last in the file: vanilla bakes overrides in reverse, so icon stacks match these first
						for (int i = 0; i < modes.length; i++) {
							base.override()
									.predicate(GensokyoLegacy.loc("yuyuko_fan_display"), i + 1)
									.model(pvd.withExistingParent("item/yuyuko_fan_icon_" + modes[i].iconName(), "item/generated")
											.texture("layer0", pvd.modLoc("item/yuyuko_fan/" + modes[i].iconName() + "_icon")))
									.end();
						}
					})
					.lang("Yuyuko's Fan")
					.tab(TAB.key())
					.tag(L2ISTagGen.SELECTABLE, GLTagGen.SPIRITUAL_TOOLS)
					.register();

			DOLL_GLOVE = reg.item("doll_glove", DollGloveItem::new)
					.model(DollGloveModel::model)
					.lang("Seven-Colored Doll Glove").tab(TAB.key())
					.tag(L2ISTagGen.SELECTABLE)
					.register();

			// The lance is a hand-authored Blockbench model with real elements — a 28-unit polearm along +Z, which
			// neither `handheld` nor `generated` can express — so it is the base, GUI taking the 16x16 icon.
			DOLL_LANCE = reg.item("doll_lance", DollLanceItem::new)
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/doll_lance")));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.lang("Doll Lance").tab(TAB.key())
					.register();

			// The trumpet is another hand-authored Blockbench model with real elements, so the same split: the
			// model in the hand, the 16x16 icon in the gui.
			ZUN_TRUMPET = reg.item("zun_trumpet", p -> new ZunTrumpetItem(p.stacksTo(1)))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/" + ctx.getName())));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.lang("Zun Trumpet").tab(TAB.key())
					.register();

			// The mini shield is a Blockbench model too, and the same split: the modelled shield in the hand, the
			// flat icon in the gui. A player cannot raise it — only a doll can (item.md §10).
			MINI_SHIELD = reg.item("mini_shield", MiniShieldItem::new)
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/" + ctx.getName())));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.lang("Mini Shield").tab(TAB.key())
					.register();

			STRAW_HAT = reg
					.item("straw_hat", p -> new StrawHatItem(p.rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/curio/" + ctx.getName())))
					.clientExtension(() -> () -> new HatModel(SuwakoHatModel.STRAW))
					.tag(GLTagGen.MORICHIKA_OFFERS)
					.tag(head, GLTagGen.TOUHOU_HAT)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(3, 6, 4, 4))
					.register();

			SUWAKO_HAT = reg
					.item("suwako_hat", p -> new SuwakoHatItem(p.rarity(Rarity.EPIC)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/curio/" + ctx.getName())))
					.clientExtension(() -> () -> new HatModel(SuwakoHatModel.SUWAKO))
					.tag(head, GLTagGen.TOUHOU_HAT)
					.register();

			KOISHI_HAT = reg
					.item("koishi_hat", p -> new KoishiHatItem(p.rarity(Rarity.EPIC)))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/curio/" + ctx.getName()));
						var headModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/koishi_hat_head")));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.HEAD, headModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.tag(head, GLTagGen.TOUHOU_HAT)
					.register();

			FAIRY_GARLAND_HAT = reg
					.item("fairy_garland_hat", p -> new FairyGarlandItem(p.rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/curio/fairy_garland"));
						// the hat itself comes from the ModelPart layer: an empty head model keeps
						// CustomHeadLayer from drawing the flat icon through the hollow ring
						var garland = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("block/block"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.HEAD, garland)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.clientExtension(() -> () -> new HatModel(FairyGarlandHatModel.FAIRY_GARLAND))
					.tag(head, GLTagGen.TOUHOU_HAT)
					.register();

			STAR_WAND = reg.item("star_wand", p -> new StarWandItem(p.rarity(Rarity.RARE)))
					.model((ctx, pvd) -> pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Star Wand").tab(TAB.key())
					.register();

			// Nitori's pair: one flat icon for the gui and a pistol per hand, so the texture follows the arm
			// the renderer draws it in. separate_transforms picks a model by display context, which is the only
			// hook vanilla gives for a per-hand texture; the hand renderers only decide which arm is which.
			NITORI_WATER_PISTOL = reg.item("nitori_water_pistol", p -> new NitoriWaterPistolItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> {
						var icon = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName()));
						var right = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_right"));
						// Third person copies vanilla's item/bow display, so the pair is held where a drawn bow is.
						right.transforms()
								.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
								.rotation(-80, 270, -40)
								.translation(0, 2, -1)
								.scale(0.5F)
								.end().end();
						// The pair splits its sheet per hand: `_left` is the mirrored copy of `_right`, baked into
						// the texture, so the model needs no transform of its own.
						var left = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_left"));
						left.transforms()
								.transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
								.rotation(-80, 270, -40)
								.translation(0, 2, -1)
								.scale(0.5F)
								.end().end();
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(right)
								.perspective(ItemDisplayContext.GUI, icon)
								.perspective(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, right)
								.perspective(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, left)
								.perspective(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, right)
								.perspective(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, left)
								.end();
					})
					.lang("Nitori's Dual Water Pistols").tab(TAB.key())
					.clientExtension(() -> () -> WaterPistolArmPose.INSTANCE)
					.register();

			// 3D model hand-written in models/custom, so only wire up the parent here. SeparateTransformsModelBuilder
			// with gui_light: front is the modelled dagger (every display but the gui), the gui the flat 16x16 icon.
			// The melee bonus is one below the danmaku damage so that base 1 + bonus equals the thrown hit.
			IRON_DAGGER = reg.item("iron_dagger", p -> new IronDaggerItem(p
							.attributes(ItemAttributeModifiers.builder()
									.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
													DanmakuItems.Bullet.DAGGER.damage() - 1, AttributeModifier.Operation.ADD_VALUE),
											EquipmentSlotGroup.MAINHAND)
									.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
											-2.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
									.build())))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/" + ctx.getName())));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.lang("Iron Dagger").tab(TAB.key())
					.register();

			// The glove's held model carries a predicate override per mode rather than a flat layer0, so per-mode art
			// can be dropped in without touching the wheel; the held half is the mitten DaggerGloveModel shares.
			// Same melee profile as the dagger it launches: the throw copies the holder's attack damage.
			DAGGER_GLOVE = reg.item("dagger_glove", p -> new DaggerGloveItem(p.stacksTo(1)
							.attributes(ItemAttributeModifiers.builder()
									.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
													DanmakuItems.Bullet.DAGGER.damage() - 1, AttributeModifier.Operation.ADD_VALUE),
											EquipmentSlotGroup.MAINHAND)
									.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
											-2.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
									.build())))
					.model(DaggerGloveModel::model)
					.lang("Dagger Glove").tab(TAB.key())
					.tag(L2ISTagGen.SELECTABLE)
					.register();

			// A pickaxe that throws itself. TOOL gives it diamond harvesting without durability, and
			// the durability bar is free for the spiritual pool.
			MINAMITSU_ANCHOR = reg.item("minamitsu_anchor", p -> new AnchorItem(p.stacksTo(1)
							.attributes(ItemAttributeModifiers.builder()
									.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 14.0,
											AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
									.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -3.2,
											AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
									.build())
							.component(DataComponents.TOOL, Tiers.DIAMOND.createToolProperties(BlockTags.MINEABLE_WITH_PICKAXE))))
					.model(AnchorModel::model)
					.tag(ItemTags.PICKAXES, ItemTags.MINING_ENCHANTABLE, ItemTags.MINING_LOOT_ENCHANTABLE,
							ItemTags.WEAPON_ENCHANTABLE, ItemTags.SHARP_WEAPON_ENCHANTABLE)
					.lang("Minamitsu's Anchor").tab(TAB.key())
					.tag(L2ISTagGen.SELECTABLE, GLTagGen.SPIRITUAL_TOOLS)
					.register();

			DEVILS_SCROLL = reg.item("devils_scroll", DevilScrollItem::new)
					.model(DevilScrollModel::model)
					.tag(ItemTags.WEAPON_ENCHANTABLE, ItemTags.SHARP_WEAPON_ENCHANTABLE, GLTagGen.SPIRITUAL_TOOLS)
					.lang("Devil's Scroll").tab(TAB.key())
					.register();

			// the water twin: never held, only drawn by an unbound storm anchor, which must switch models
			// per item because ItemModelProjectileType bakes one model per item (minamitsu_anchor.md §5.1)
			ANCHOR_WET = reg.item("anchor_wet", p -> new DanmakuItem(p, DanmakuItems.Bullet.DAGGER, DyeColor.WHITE, 1.0F))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/minamitsu_anchor_wet")));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/anchor/anchor_voyage"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.removeTab(TAB.key())
					.tag(GLTagGen.WEBSITE_HIDDEN)
					.lang("Minamitsu's Anchor (Wet)").register();

			// the storm's droplet: hidden like the wet anchor, fired only by AnchorStorm (minamitsu_anchor.md §6.3)
			DROPLET = reg.item("droplet_danmaku", p -> new DropletDanmakuItem(p.rarity(Rarity.RARE),
							DyeColor.BLUE, GensokyoLegacy.loc("textures/item/danmaku/droplet_danmaku.png")))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/danmaku/" + ctx.getName())))
					.removeTab(TAB.key())
					.tag(GLTagGen.WEBSITE_HIDDEN)
					.lang("Droplet Danmaku").register();

			NUE_TRIDENT = reg.item("nue_trident", p -> new NueTridentItem(p.stacksTo(1).rarity(Rarity.RARE)
							.attributes(ItemAttributeModifiers.builder()
									.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 10.0,
											AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
									.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.8,
											AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
									.build())))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/" + ctx.getName())));
						var guiModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.GUI, guiModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.tag(ItemTags.WEAPON_ENCHANTABLE, ItemTags.SHARP_WEAPON_ENCHANTABLE)
					.lang("Nue's Trident").tab(TAB.key())
					.register();

			// the three colours are cosmetic: one wrapper class, one set of components, one tooltip
			BLUE_UFO = reg.item("blue_ufo", p -> new UfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Blue UFO").tab(TAB.key())
					.tag(GLTagGen.UFO)
					.register();
			RED_UFO = reg.item("red_ufo", p -> new UfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Red UFO").tab(TAB.key())
					.tag(GLTagGen.UFO)
					.register();
			GREEN_UFO = reg.item("green_ufo", p -> new UfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/tool/" + ctx.getName())))
					.lang("Green UFO").tab(TAB.key())
					.tag(GLTagGen.UFO)
					.register();

			STRANGE_GLASSES = reg.item("strange_glasses", p -> new StrangeGlassesItem(p.rarity(Rarity.UNCOMMON)))
					.model((ctx, pvd) -> {
						var base = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile("item/generated"))
								.texture("layer0", pvd.modLoc("item/curio/" + ctx.getName()));
						var headModel = pvd.nested()
								.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/strange_glasses_head")));
						pvd.getBuilder(ctx.getName())
								.customLoader(SeparateTransformsModelBuilder::begin)
								.base(base)
								.perspective(ItemDisplayContext.HEAD, headModel)
								.end().guiLight(BlockModel.GuiLight.FRONT);
					})
					.tag(head, GLTagGen.MORICHIKA_OFFERS)
					.dataMap(GLMeta.MORICHIKA_OFFER.reg(), new MorichikaOfferData(6, 10, 1, 1))
					.lang("Strange Glasses").tab(TAB.key())
					.register();

			// Worn in the chest armor slot, not the curios back slot alone, so it still works with curios
			// absent. Both are alternatives; which is in use is answered at draw time by CuriosManager#getWings,
			// and that answer is also what tells the two apart on screen, as they share one rig.
			ICE_WINGS = reg.item("ice_wings", p -> new IceWingsItem(p.rarity(Rarity.EPIC)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/curio/" + ctx.getName())))
					.tag(back)
					.lang("Ice Wings").tab(TAB.key())
					.register();

			FAIRY_WINGS = reg.item("fairy_wings", p -> new FairyWingsItem(p.rarity(Rarity.RARE)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/curio/" + ctx.getName())))
					.tag(back)
					.lang("Fairy Wings").tab(TAB.key())
					.register();
		}

		GLTalismans.register();

		GLFluids.register();

		GLBlocks.register();

		reg.defaultCreativeTab(TAB.key());

		// mecha boss pickup: one item is one mine
		{
			MECHA_LANDMINE_ITEM = reg.item("mecha_landmine", p -> new MechaLandmineItem(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.withExistingParent(ctx.getName(), pvd.modLoc("block/mecha_landmine"))
							.override().predicate(ResourceLocation.withDefaultNamespace("custom_model_data"), 1)
							.model(new ModelFile.UncheckedModelFile(pvd.modLoc("block/mecha_landmine_player")))
							.end())
					.defaultLang().register();
		}

		// debug
		{

			DEBUG_GLASSES = reg.item("debug_glasses", p -> new DebugGlasses(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/" + ctx.getName())))
					.tag(GLTagGen.DEBUG_ITEMS)
					.defaultLang().register();

			DEBUG_WAND = reg.item("debug_wand", p -> new DebugWand(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/" + ctx.getName())))
					.tag(GLTagGen.DEBUG_ITEMS)
					.defaultLang().register();

			STRUCTURE_WAND = reg.item("structure_wand", p -> new StructureWand(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/" + ctx.getName())))
					.tag(GLTagGen.DEBUG_ITEMS)
					.defaultLang().register();

			STRUCTURE_MIRROR_STICK = reg.item("structure_mirror_stick", p -> new StructureMirrorStick(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/debug_wand")))
					.tag(GLTagGen.DEBUG_ITEMS)
					.defaultLang().register();

			INTERIOR_WAND = reg.item("interior_wand", p -> new InteriorWandItem(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/debug_wand")))
					.tag(GLTagGen.DEBUG_ITEMS)
					.tag(L2ISTagGen.SELECTABLE)
					.defaultLang().register();

			DOOR_DEBUG_WAND = reg.item("door_debug_wand", p -> new DoorDebugItem(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/" + ctx.getName())))
					.tag(GLTagGen.DEBUG_ITEMS)
					.defaultLang().register();

			// borrows the existing debug wand texture until it gets its own art, the
			// same way the invitation letter borrows vanilla paper
			PARTY_WAND = reg.item("party_wand", p -> new PartyWand(p.stacksTo(1)))
					.model((ctx, pvd) -> pvd.generated(ctx, pvd.modLoc("item/debug/debug_wand")))
					.tag(GLTagGen.DEBUG_ITEMS)
					.defaultLang().register();

		}

	}

	/**
	 * Two-layer doll item: layer0 is the base doll, layer1 is the tint overlay colored by the
	 * item's {@code DyeColor} (via {@link DollItem#getColor}).
	 */
	private static void genLayeredItemModel(String name, RegistrateItemModelProvider pvd) {
		pvd.getBuilder(name)
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/doll/doll0"))
				.texture("layer1", pvd.modLoc("item/doll/doll1"));
	}

	/**
	 * The food properties of a bottle of sake. It feeds nothing (no nutrition, so the party food system never
	 * mistakes it for a meal), is drinkable on a full stomach, leaves an empty glass bottle behind, and rolls
	 * every effect on the last gulp.
	 */
	private static FoodProperties sake(MobEffectInstance... effects) {
		return sake(false, effects);
	}

	/**
	 * The same drink poured into something with no bottom to it. Still always drinkable and still no nutrition,
	 * but nothing is left behind: {@link GourdItem} puts the gourd back where it was. Without this the player
	 * would get a glass bottle per sip, and the "infinite" would read as a bottling machine.
	 */
	private static FoodProperties gourd(MobEffectInstance... effects) {
		return sake(false, effects);
	}

	private static FoodProperties food(int nutrition, float saturation) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
	}

	private static FoodProperties sake(boolean leavesBottle, MobEffectInstance... effects) {
		FoodProperties.Builder builder = new FoodProperties.Builder().alwaysEdible();
		if (leavesBottle) builder.usingConvertsTo(Items.GLASS_BOTTLE);
		for (MobEffectInstance effect : effects)
			builder.effect(() -> new MobEffectInstance(effect), 1.0F);
		return builder.build();
	}

	public static void register() {

	}

}
