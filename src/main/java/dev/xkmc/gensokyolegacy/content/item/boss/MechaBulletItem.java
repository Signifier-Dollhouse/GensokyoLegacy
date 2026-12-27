package dev.xkmc.gensokyolegacy.content.item.boss;

import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.content.render.ItemModelProjectileType;
import dev.xkmc.danmakuapi.content.render.RenderableDanmakuType;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import net.minecraft.world.item.DyeColor;

/**
 * Hidden bullet item carried by the mecha's straight shots; its item model is the projectile model.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public class MechaBulletItem extends DanmakuItem {

	public MechaBulletItem(Properties properties) {
		super(properties, DanmakuItems.Bullet.CIRCLE, DyeColor.WHITE, DanmakuItems.Bullet.CIRCLE.size);
	}

	@Override
	protected RenderableDanmakuType<?, ?> buildRenderer() {
		return new ItemModelProjectileType(this, type.display(), 0);
	}

}
