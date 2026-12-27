package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.l2library.base.menu.base.SpriteManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * One GUI page: the sections it shows, its layout comps and its sprite.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public enum BackpackPage {

	OPEN(BackpackSection.OPEN, null, "open", "open", null),
	SECURED(BackpackSection.SECURED, null, "secured", "open", null);

	private final BackpackSection first;
	private final @Nullable BackpackSection second;
	private final String id;
	private final String comp1;
	private final @Nullable String comp2;
	private final SpriteManager nitoriSprite;
	private final SpriteManager kappaSprite;

	BackpackPage(BackpackSection first, @Nullable BackpackSection second, String id,
				 String comp1, @Nullable String comp2) {
		this.first = first;
		this.second = second;
		this.id = id;
		this.comp1 = comp1;
		this.comp2 = comp2;
		this.nitoriSprite = new SpriteManager(GensokyoLegacy.MODID, "nitori_backpack");
		this.kappaSprite = new SpriteManager(GensokyoLegacy.MODID, "kappa_backpack");
	}

	public BackpackSection first() {
		return first;
	}

	@Nullable
	public BackpackSection second() {
		return second;
	}

	public String comp(BackpackSection section) {
		return section == first ? comp1 : comp2;
	}

	public SpriteManager sprite(BackpackKind kind) {
		return kind == BackpackKind.KAPPA ? kappaSprite : nitoriSprite;
	}

	public String id() {
		return id;
	}

	public Component title() {
		return switch (this) {
			case OPEN -> GLLang.Backpack.PAGE_OPEN.get();
			case SECURED -> GLLang.Backpack.PAGE_SECURED.get();
		};
	}

	/**
	 * Kappa has no secured page: only open storage.
	 */
	public boolean allowed(BackpackKind kind) {
		return kind == BackpackKind.NITORI || this == OPEN;
	}

	public static BackpackPage byNetwork(int ordinal) {
		BackpackPage[] values = values();
		return ordinal >= 0 && ordinal < values.length ? values[ordinal] : OPEN;
	}

}
