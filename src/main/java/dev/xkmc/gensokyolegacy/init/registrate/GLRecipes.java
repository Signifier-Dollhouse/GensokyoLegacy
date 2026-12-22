package dev.xkmc.gensokyolegacy.init.registrate;

import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.AlchemyInv;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.AlchemyRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.UnorderedAlchemyRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.WitchEnhanceRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.WitchMergeRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.stage.AlchemyStageRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.stage.PotionStageRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.stage.SimpleAlchemyStageRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.AbstractSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.BackpackCopyRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.DollRepairRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.DollSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.SimpleShapedSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.SimpleShapelessSewingRecipe;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.ComponentUpgradeRecipe;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2library.serial.recipe.BaseRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class GLRecipes {

	public static final RegistryEntry<RecipeType<AlchemyRecipe<?>>> ALCHEMY_RT =
			GensokyoLegacy.REGISTRATE.<RecipeType<?>, RecipeType<AlchemyRecipe<?>>>simple(
					"alchemy", Registries.RECIPE_TYPE,
					() -> RecipeType.simple(GensokyoLegacy.loc("alchemy")));
	public static final RegistryEntry<BaseRecipe.RecType<UnorderedAlchemyRecipe, AlchemyRecipe<?>, AlchemyInv>> ALCHEMY_UNORDERED =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<UnorderedAlchemyRecipe, AlchemyRecipe<?>, AlchemyInv>>simple(
					"unordered_alchemy", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(UnorderedAlchemyRecipe.class, ALCHEMY_RT));

	public static final RegistryEntry<RecipeType<AlchemyStageRecipe<?>>> ALCHEMY_STAGE_RT =
			GensokyoLegacy.REGISTRATE.<RecipeType<?>, RecipeType<AlchemyStageRecipe<?>>>simple(
					"alchemy_stage", Registries.RECIPE_TYPE,
					() -> RecipeType.simple(GensokyoLegacy.loc("alchemy_stage")));
	public static final RegistryEntry<BaseRecipe.RecType<SimpleAlchemyStageRecipe, AlchemyStageRecipe<?>, AlchemyInv>> ALCHEMY_STAGE_SIMPLE =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<SimpleAlchemyStageRecipe, AlchemyStageRecipe<?>, AlchemyInv>>simple(
					"simple_alchemy_stage", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(SimpleAlchemyStageRecipe.class, ALCHEMY_STAGE_RT));
	public static final RegistryEntry<BaseRecipe.RecType<PotionStageRecipe, AlchemyStageRecipe<?>, AlchemyInv>> ALCHEMY_STAGE_POTION =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<PotionStageRecipe, AlchemyStageRecipe<?>, AlchemyInv>>simple(
					"potion_alchemy_stage", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(PotionStageRecipe.class, ALCHEMY_STAGE_RT));

	public static final RegistryEntry<BaseRecipe.RecType<WitchMergeRecipe, AlchemyRecipe<?>, AlchemyInv>> ALCHEMY_WITCH_MERGE =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<WitchMergeRecipe, AlchemyRecipe<?>, AlchemyInv>>simple(
					"witch_merge", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(WitchMergeRecipe.class, ALCHEMY_RT));
	public static final RegistryEntry<BaseRecipe.RecType<WitchEnhanceRecipe, AlchemyRecipe<?>, AlchemyInv>> ALCHEMY_WITCH_ENHANCE =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<WitchEnhanceRecipe, AlchemyRecipe<?>, AlchemyInv>>simple(
					"witch_enhance", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(WitchEnhanceRecipe.class, ALCHEMY_RT));

	public static final RegistryEntry<RecipeType<AbstractSewingRecipe<?>>> SEWING_RT =
			GensokyoLegacy.REGISTRATE.<RecipeType<?>, RecipeType<AbstractSewingRecipe<?>>>simple(
					"sewing", Registries.RECIPE_TYPE,
					() -> RecipeType.simple(GensokyoLegacy.loc("sewing")));
	public static final RegistryEntry<BaseRecipe.RecType<SimpleShapedSewingRecipe, AbstractSewingRecipe<?>, SewingInv>> SEWING_SHAPED =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<SimpleShapedSewingRecipe, AbstractSewingRecipe<?>, SewingInv>>simple(
					"sewing_shaped", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(SimpleShapedSewingRecipe.class, SEWING_RT));
	public static final RegistryEntry<BaseRecipe.RecType<SimpleShapelessSewingRecipe, AbstractSewingRecipe<?>, SewingInv>> SEWING_SHAPELESS =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<SimpleShapelessSewingRecipe, AbstractSewingRecipe<?>, SewingInv>>simple(
					"sewing_shapeless", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(SimpleShapelessSewingRecipe.class, SEWING_RT));
	public static final RegistryEntry<BaseRecipe.RecType<DollRepairRecipe, AbstractSewingRecipe<?>, SewingInv>> DOLL_REPAIR =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<DollRepairRecipe, AbstractSewingRecipe<?>, SewingInv>>simple(
					"doll_repair", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(DollRepairRecipe.class, SEWING_RT));
	public static final RegistryEntry<BaseRecipe.RecType<DollSewingRecipe, AbstractSewingRecipe<?>, SewingInv>> DOLL_SEWING =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<DollSewingRecipe, AbstractSewingRecipe<?>, SewingInv>>simple(
					"doll_sewing", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(DollSewingRecipe.class, SEWING_RT));
	public static final RegistryEntry<BaseRecipe.RecType<BackpackCopyRecipe, AbstractSewingRecipe<?>, SewingInv>> BACKPACK_COPY =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<BackpackCopyRecipe, AbstractSewingRecipe<?>, SewingInv>>simple(
					"backpack_copy", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(BackpackCopyRecipe.class, SEWING_RT));
	public static final RegistryEntry<BaseRecipe.RecType<ComponentUpgradeRecipe, AbstractSewingRecipe<?>, SewingInv>> COMPONENT_UPGRADE =
			GensokyoLegacy.REGISTRATE.<RecipeSerializer<?>, BaseRecipe.RecType<ComponentUpgradeRecipe, AbstractSewingRecipe<?>, SewingInv>>simple(
					"component_upgrade", Registries.RECIPE_SERIALIZER,
					() -> new BaseRecipe.RecType<>(ComponentUpgradeRecipe.class, SEWING_RT));

	public static void register() {

	}

}
