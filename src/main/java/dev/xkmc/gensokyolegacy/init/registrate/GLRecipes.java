package dev.xkmc.gensokyolegacy.init.registrate;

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
import dev.xkmc.l2core.init.reg.simple.SR;
import dev.xkmc.l2core.init.reg.simple.Val;
import dev.xkmc.l2core.serial.recipe.BaseRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class GLRecipes {

	private static final SR<RecipeType<?>> RT = SR.of(GensokyoLegacy.REG, Registries.RECIPE_TYPE);

	private static final SR<RecipeSerializer<?>> RS = SR.of(GensokyoLegacy.REG, Registries.RECIPE_SERIALIZER);

	public static final Val<RecipeType<AlchemyRecipe<?>>> ALCHEMY_RT =
			RT.reg("alchemy", RecipeType::simple);
	public static final Val<BaseRecipe.RecType<UnorderedAlchemyRecipe, AlchemyRecipe<?>, AlchemyInv>> ALCHEMY_UNORDERED =
			RS.reg("unordered_alchemy", () -> new BaseRecipe.RecType<>(UnorderedAlchemyRecipe.class, ALCHEMY_RT));

	public static final Val<RecipeType<AlchemyStageRecipe<?>>> ALCHEMY_STAGE_RT =
			RT.reg("alchemy_stage", RecipeType::simple);
	public static final Val<BaseRecipe.RecType<SimpleAlchemyStageRecipe, AlchemyStageRecipe<?>, AlchemyInv>> ALCHEMY_STAGE_SIMPLE =
			RS.reg("simple_alchemy_stage", () -> new BaseRecipe.RecType<>(SimpleAlchemyStageRecipe.class, ALCHEMY_STAGE_RT));
	public static final Val<BaseRecipe.RecType<PotionStageRecipe, AlchemyStageRecipe<?>, AlchemyInv>> ALCHEMY_STAGE_POTION =
			RS.reg("potion_alchemy_stage", () -> new BaseRecipe.RecType<>(PotionStageRecipe.class, ALCHEMY_STAGE_RT));

	public static final Val<BaseRecipe.RecType<WitchMergeRecipe, AlchemyRecipe<?>, AlchemyInv>> ALCHEMY_WITCH_MERGE =
			RS.reg("witch_merge", () -> new BaseRecipe.RecType<>(WitchMergeRecipe.class, ALCHEMY_RT));
	public static final Val<BaseRecipe.RecType<WitchEnhanceRecipe, AlchemyRecipe<?>, AlchemyInv>> ALCHEMY_WITCH_ENHANCE =
			RS.reg("witch_enhance", () -> new BaseRecipe.RecType<>(WitchEnhanceRecipe.class, ALCHEMY_RT));

	public static final Val<RecipeType<AbstractSewingRecipe<?>>> SEWING_RT =
			RT.reg("sewing", RecipeType::simple);
	public static final Val<BaseRecipe.RecType<SimpleShapedSewingRecipe, AbstractSewingRecipe<?>, SewingInv>> SEWING_SHAPED =
			RS.reg("sewing_shaped", () -> new BaseRecipe.RecType<>(SimpleShapedSewingRecipe.class, SEWING_RT));
	public static final Val<BaseRecipe.RecType<SimpleShapelessSewingRecipe, AbstractSewingRecipe<?>, SewingInv>> SEWING_SHAPELESS =
			RS.reg("sewing_shapeless", () -> new BaseRecipe.RecType<>(SimpleShapelessSewingRecipe.class, SEWING_RT));
	public static final Val<BaseRecipe.RecType<DollRepairRecipe, AbstractSewingRecipe<?>, SewingInv>> DOLL_REPAIR =
			RS.reg("doll_repair", () -> new BaseRecipe.RecType<>(DollRepairRecipe.class, SEWING_RT));
	public static final Val<BaseRecipe.RecType<DollSewingRecipe, AbstractSewingRecipe<?>, SewingInv>> DOLL_SEWING =
			RS.reg("doll_sewing", () -> new BaseRecipe.RecType<>(DollSewingRecipe.class, SEWING_RT));
	public static final Val<BaseRecipe.RecType<BackpackCopyRecipe, AbstractSewingRecipe<?>, SewingInv>> BACKPACK_COPY =
			RS.reg("backpack_copy", () -> new BaseRecipe.RecType<>(BackpackCopyRecipe.class, SEWING_RT));
	public static final Val<BaseRecipe.RecType<ComponentUpgradeRecipe, AbstractSewingRecipe<?>, SewingInv>> COMPONENT_UPGRADE =
			RS.reg("component_upgrade", () -> new BaseRecipe.RecType<>(ComponentUpgradeRecipe.class, SEWING_RT));

	public static void register() {

	}

}
