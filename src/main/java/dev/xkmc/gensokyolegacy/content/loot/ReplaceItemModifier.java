package dev.xkmc.gensokyolegacy.content.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/**
 * Replaces the rolled loot with a fixed stack at the given chance.
 *
 * @see "doc/design/item/lamprey.md"
 */
public class ReplaceItemModifier extends LootModifier {

	public static final Codec<ReplaceItemModifier> CODEC = RecordCodecBuilder.create(i -> codecStart(i).and(i.group(
					Codec.DOUBLE.fieldOf("chance").forGetter(e -> e.chance),
					ItemStack.CODEC.fieldOf("result").forGetter(e -> e.result)))
			.apply(i, ReplaceItemModifier::new));

	public final double chance;
	public final ItemStack result;

	public ReplaceItemModifier(double chance, ItemStack result, LootItemCondition... conditions) {
		super(conditions);
		this.chance = chance;
		this.result = result;
	}

	private ReplaceItemModifier(LootItemCondition[] conditions, double chance, ItemStack result) {
		super(conditions);
		this.chance = chance;
		this.result = result;
	}

	@Override
	protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> list, LootContext context) {
		if (context.getRandom().nextDouble() < chance) {
			list.clear();
			list.add(result.copy());
		}
		return list;
	}

	@Override
	public Codec<? extends IGlobalLootModifier> codec() {
		return CODEC;
	}

}
