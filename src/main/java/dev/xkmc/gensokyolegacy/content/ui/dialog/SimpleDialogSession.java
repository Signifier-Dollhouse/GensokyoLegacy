package dev.xkmc.gensokyolegacy.content.ui.dialog;

import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.GeoYoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.action.ActionContext;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.Dialog;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.DialogOption;
import dev.xkmc.gensokyolegacy.content.rpg.handle.ClientHandle;
import dev.xkmc.gensokyolegacy.content.rpg.handle.IDialogHandle;
import dev.xkmc.gensokyolegacy.content.rpg.network.SimpleDialogToClient;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * A single line of a conversation: one dialog, and the options it offers. The server resolves every click, so a
 * random option needs no client guesswork - the roll's result is simply the next state pushed back here.
 */
public class SimpleDialogSession extends DialogSession {

	public static void open(ServerPlayer sp, YoukaiEntity ch, IDialogHandle handle, Holder<Dialog> dialog) {
		if (ch instanceof GeoYoukaiAnim anim) {
			anim.broadcastDialogAnim(dialog.value().animations(), sp.getRandom());
		}
		new SimpleDialogSession(sp, ch, handle, dialog).activate();
	}

	/**
	 * The quest this conversation is about, which every action it runs is
	 * scoped to.
	 */
	public final IDialogHandle handle;

	private Holder<Dialog> dialog;

	private List<DialogOption<?>> visible = List.of();

	private SimpleDialogSession(ServerPlayer sp, YoukaiEntity ch, IDialogHandle handle, Holder<Dialog> dialog) {
		super(sp, ch);
		this.handle = handle;
		this.dialog = dialog;
	}

	@Override
	protected void sync() {
		visible = visibleOptions();
		GensokyoLegacy.HANDLER.toClientPlayer(new SimpleDialogToClient(id, character.getId(),
				dialog.value().text(), ClientHandle.questId(handle.getQuest()),
				new ArrayList<>(visible.stream().map(DialogOption::text).toList())), player);
	}

	/**
	 * The options this player passes the conditions of, in display order. The client draws its list
	 * from exactly this, so a click index names the same option on both sides.
	 */
	private List<DialogOption<?>> visibleOptions() {
		var options = dialog.value().options();
		List<DialogOption<?>> ans = new ArrayList<>(options.size());
		for (var e : options) {
			if (e.match(player, character)) ans.add(e);
		}
		return ans;
	}

	@Override
	public void click(int index) {
		if (index < 0 || index >= visible.size()) return;
		var option = visible.get(index);
		// the client only ever shows what was unlocked when this state was
		// sent, but conditions can lapse before the click gets here
		if (!option.match(player, character)) return;
		var result = option.resolve(player, character, player.getRandom());
		if (result == null) return;
		var context = new ActionContext(player, character, handle.getQuest());
		for (var e : result.actions()) {
			e.execute(context);
		}
		var next = result.next();
		if (next.isEmpty()) {
			end();
			return;
		}
		dialog = next.get();
		sync();
	}

}
