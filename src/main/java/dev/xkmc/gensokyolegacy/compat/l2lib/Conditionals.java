package dev.xkmc.gensokyolegacy.compat.l2lib;

import dev.xkmc.l2library.capability.conditionals.ConditionalData;
import dev.xkmc.l2library.capability.conditionals.ConditionalToken;
import dev.xkmc.l2library.capability.conditionals.Context;
import dev.xkmc.l2library.capability.conditionals.TokenKey;
import dev.xkmc.l2library.capability.conditionals.TokenProvider;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * 1.21's {@code L2LibReg.CONDITIONAL} accessor over l2library's player capability. l2library
 * registers and ticks the capability itself; only the keyed accessors are missing.
 */
public final class Conditionals {

	private static final Context CONTEXT = new Context() {
	};

	private Conditionals() {
	}

	public static <T extends ConditionalToken> T getOrCreate(Player player, TokenKey<T> key, Supplier<T> fallback) {
		return ConditionalData.HOLDER.get(player).getOrCreateData(new TokenProvider<T, Context>() {
			@Override
			public T getData(Context ent) {
				return fallback.get();
			}

			@Override
			public TokenKey<T> getKey() {
				return key;
			}
		}, CONTEXT);
	}

	@Nullable
	public static <T extends ConditionalToken> T getExisting(Player player, TokenKey<T> key) {
		return ConditionalData.HOLDER.get(player).getData(key);
	}

	public static boolean hasData(Player player, TokenKey<?> key) {
		return ConditionalData.HOLDER.get(player).hasData(key);
	}

}
