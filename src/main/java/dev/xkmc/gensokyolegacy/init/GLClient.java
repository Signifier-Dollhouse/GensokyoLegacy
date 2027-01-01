package dev.xkmc.gensokyolegacy.init;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.xkmc.fastprojectileapi.render.ProjectileRenderHelper;
import dev.xkmc.gensokyolegacy.compat.iris.IrisClientEvents;
import dev.xkmc.gensokyolegacy.compat.iris.IrisCompat;
import dev.xkmc.gensokyolegacy.compat.touhoulittlemaid.TLMRenderHandler;
import dev.xkmc.gensokyolegacy.content.block.deco.misc.PlaqueItem;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay.AlchemyHintOverlay;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay.TileClientTooltip;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.overlay.TileTooltip;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.overlay.GrillOfferOverlay;
import dev.xkmc.gensokyolegacy.content.block.functional.portal.GapPortalShaders;
import dev.xkmc.gensokyolegacy.content.client.debug.DebugOverlay;
import dev.xkmc.gensokyolegacy.content.client.model.*;
import dev.xkmc.gensokyolegacy.content.entity.characters.rumia.BlackBallModel;
import dev.xkmc.gensokyolegacy.content.entity.characters.rumia.RumiaModel;
import dev.xkmc.gensokyolegacy.content.entity.dolls.client.HeadPossession;
import dev.xkmc.gensokyolegacy.content.fluid.ClientGLFluid;
import dev.xkmc.gensokyolegacy.content.fluid.GLFluidType;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorItem;
import dev.xkmc.gensokyolegacy.content.item.common.ClientInvTooltip;
import dev.xkmc.gensokyolegacy.content.item.common.InvTooltip;
import dev.xkmc.gensokyolegacy.content.item.common.client.GloveTargetCache;
import dev.xkmc.gensokyolegacy.content.item.dagger.DaggerGloveItem;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollItem;
import dev.xkmc.gensokyolegacy.content.item.devil.client.DevilScrollAim;
import dev.xkmc.gensokyolegacy.content.item.ghost.YuyukoFanItem;
import dev.xkmc.gensokyolegacy.content.item.glove.DollGloveItem;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollAttackStatusOverlay;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollClientLoadoutTooltip;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollGloveOverlay;
import dev.xkmc.gensokyolegacy.content.item.glove.client.DollLoadoutTooltip;
import dev.xkmc.gensokyolegacy.content.item.hakkero.ClientHakkeroTooltip;
import dev.xkmc.gensokyolegacy.content.item.hakkero.HakkeroTooltip;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrew;
import dev.xkmc.gensokyolegacy.content.item.tool.Dowser;
import dev.xkmc.gensokyolegacy.content.item.tool.NitoriWaterPistolItem;
import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaItem;
import dev.xkmc.gensokyolegacy.content.ui.quest.QuestOverlay;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.FrogRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

import java.io.IOException;

@EventBusSubscriber(value = Dist.CLIENT, modid = GensokyoLegacy.MODID)
public class GLClient {

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event) {
		if (ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			NeoForge.EVENT_BUS.register(TLMRenderHandler.class);
		}
		if (ModList.get().isLoaded(IrisCompat.MOD_ID)) {
			NeoForge.EVENT_BUS.register(IrisClientEvents.class);
		}

		event.enqueueWork(() -> {
			ItemProperties.register(GLItems.BORDER_UMBRELLA.get(), GensokyoLegacy.loc("umbrella_open"), BorderUmbrellaItem::isOpen);
			ItemProperties.register(GLItems.BORDER_UMBRELLA.get(), GensokyoLegacy.loc("umbrella_upgraded"), BorderUmbrellaItem::upgradedPredicate);
			ItemProperties.register(GLItems.BORDER_UMBRELLA.get(), GensokyoLegacy.loc("umbrella_display"), BorderUmbrellaItem::displayPredicate);
			ItemProperties.register(GLItems.DOLL_GLOVE.get(), GensokyoLegacy.loc("glove_display"), DollGloveItem::displayPredicate);
			ItemProperties.register(GLItems.DAGGER_GLOVE.get(), GensokyoLegacy.loc("dagger_glove_display"), DaggerGloveItem::displayPredicate);
			ItemProperties.register(GLItems.MINAMITSU_ANCHOR.get(), GensokyoLegacy.loc("anchor_display"), AnchorItem::displayPredicate);
			ItemProperties.register(GLItems.DEVILS_SCROLL.get(), GensokyoLegacy.loc("devils_scroll_enabled"), DevilScrollItem::displayPredicate);
			ItemProperties.register(GLItems.DOWSER.get(), GensokyoLegacy.loc("dowser_half"), Dowser::halfPredicate);
			ItemProperties.register(GLItems.NITORI_WATER_PISTOL.get(), GensokyoLegacy.loc("nitori_water_pistol_hand"),
					NitoriWaterPistolItem::handPredicate);
			ItemProperties.register(GLItems.MYSTIA_FISHING_ROD.get(), GensokyoLegacy.loc("cast"),
					(stack, level, entity, seed) -> {
						if (entity == null) return 0;
						boolean main = entity.getMainHandItem() == stack;
						boolean off = entity.getOffhandItem() == stack;
						if (entity.getMainHandItem().getItem() instanceof FishingRodItem) off = false;
						return (main || off) && entity instanceof Player player && player.fishing != null ? 1 : 0;
					});
			ItemProperties.register(GLItems.YUYUKO_FAN.get(), GensokyoLegacy.loc("yuyuko_fan_mode"), YuyukoFanItem::modePredicate);
			ItemProperties.register(GLItems.YUYUKO_FAN.get(), GensokyoLegacy.loc("yuyuko_fan_display"), YuyukoFanItem::displayPredicate);
			ItemProperties.register(GLDecoBlocks.LOCUST_PLAQUE.asItem(), PlaqueItem.ALTERNATE_MODEL,
					(stack, level, entity, seed) -> PlaqueItem.isAlternate(stack) ? 1 : 0);

			CuriosRendererRegistry.register(GLItems.STRAW_HAT.get(), TouhouHatRenderer::new);
			CuriosRendererRegistry.register(GLItems.SUWAKO_HAT.get(), TouhouHatRenderer::new);
			CuriosRendererRegistry.register(GLItems.KOISHI_HAT.get(), TouhouHatRenderer::new);
			CuriosRendererRegistry.register(GLItems.FAIRY_GARLAND_HAT.get(), TouhouHatRenderer::new);
			CuriosRendererRegistry.register(GLItems.STRANGE_GLASSES.get(), StrangeGlassesRenderer::new);

			GLItems.STAR.get().getTypeForRender();
			GLItems.PINK_BUTTERFLY.get().getTypeForRender();
			GLItems.BLUE_BUTTERFLY.get().getTypeForRender();
			GLItems.IRON_DAGGER.get().getTypeForRender();
			GLItems.NUE_TRIDENT.get().getTypeForRender();
			GLItems.MINAMITSU_ANCHOR.get().getTypeForRender();
			GLItems.ANCHOR_WET.get().getTypeForRender();
			GLItems.DROPLET.get().getTypeForRender();
			GLItems.COIN.get().getTypeForRender();
			GLItems.MECHA_BULLET.get().getTypeForRender();
			ProjectileRenderHelper.setup();
		});
	}

	@SubscribeEvent
	public static void registerShaders(RegisterShadersEvent event) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), GensokyoLegacy.loc("gap_portal"),
				DefaultVertexFormat.POSITION_TEX_COLOR), GapPortalShaders::setPortal);
		event.registerShader(new ShaderInstance(event.getResourceProvider(), GensokyoLegacy.loc("gap_field"),
				DefaultVertexFormat.POSITION_TEX_COLOR), GapPortalShaders::setSky);
		event.registerShader(new ShaderInstance(event.getResourceProvider(), GensokyoLegacy.loc("gap_bake"),
				DefaultVertexFormat.POSITION), GapPortalShaders::setBake);
	}

	@SubscribeEvent
	public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
		for (HexBrew brew : HexBrew.values()) {
			GLFluidType type = (GLFluidType) brew.fluid.getType();
			event.registerFluidType(new ClientGLFluid(type), type);
		}
	}

	@SubscribeEvent
	public static void clientTick(ClientTickEvent.Post event) {
		// the shared target cache (glove.md §2) traces for whichever targeting items are held,
		// so it is driven from one place rather than from every item's inventoryTick
		GloveTargetCache.tick();
		// while sneaking with an enabled scroll in the main hand, the view stays locked to the target
		DevilScrollAim.lock(1.0F);
		// after the level tick, so the head under a possessed camera reports the frame it
		// just flew rather than the keys it has not pressed yet
		HeadPossession.tick();
	}

	@SubscribeEvent
	public static void renderFrame(RenderFrameEvent.Pre event) {
		// the mouse turn is applied after the client tick, so the sneak lock is reapplied here,
		// with the frame's partial tick so the camera follows the target as it is drawn, not
		// as it stood on the last tick
		DevilScrollAim.lock(event.getPartialTick().getGameTimeDeltaPartialTick(true));
		MechanicalArmFirstPersonRenderer.beginFrame();
	}

	@SubscribeEvent
	public static void clientTickPre(ClientTickEvent.Pre event) {
		// before the level tick, so the head flies on this frame's keys rather than last frame's
		HeadPossession.readInput();
	}

	@SubscribeEvent
	public static void addGuiLayer(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, GensokyoLegacy.loc("debug"), new DebugOverlay());
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, GensokyoLegacy.loc("quest"), new QuestOverlay());
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, GensokyoLegacy.loc("alchemy_hint"), new AlchemyHintOverlay());
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, GensokyoLegacy.loc("grill_offer"), new GrillOfferOverlay());
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, GensokyoLegacy.loc("doll_glove"), new DollGloveOverlay());
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, GensokyoLegacy.loc("doll_attack_status"), new DollAttackStatusOverlay());
	}

	@SubscribeEvent
	public static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
		event.register(TileTooltip.class, TileClientTooltip::new);
		event.register(InvTooltip.class, ClientInvTooltip::new);
		event.register(DollLoadoutTooltip.class, DollClientLoadoutTooltip::new);
		event.register(HakkeroTooltip.class, ClientHakkeroTooltip::new);
	}

	@SubscribeEvent
	public static void addDeco(RegisterItemDecorationsEvent event) {
		//event.register(GLItems.MINI_HAKKERO_PROTOTYPE.get(), new HakkeroPrototypeDeco());
	}

	@SubscribeEvent
	public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
		event.registerLayerDefinition(RumiaModel.LAYER_LOCATION, RumiaModel::createBodyLayer);
		event.registerLayerDefinition(BlackBallModel.LAYER_LOCATION, BlackBallModel::createBodyLayer);
		event.registerLayerDefinition(SuwakoHatModel.SUWAKO, SuwakoHatModel::createSuwakoHat);
		event.registerLayerDefinition(SuwakoHatModel.STRAW, SuwakoHatModel::createStrawHat);
		event.registerLayerDefinition(FairyGarlandHatModel.FAIRY_GARLAND, FairyGarlandHatModel::createHat);
		event.registerLayerDefinition(FrogStrawHatModel.STRAW, FrogStrawHatModel::createHat);
	}

	@SubscribeEvent
	public static void addLayer(EntityRenderersEvent.AddLayers event) {
		if (ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			TLMRenderHandler.addLayers(event);
		}
		if (event.getRenderer(EntityType.FROG) instanceof FrogRenderer r) {
			r.addLayer(new FrogHatLayer<>(r, event.getEntityModels()));
		}
		for (var skin : event.getSkins()) {
			var renderer = event.getSkin(skin);
			addCharacterLayers(renderer);
		}
		for (var type : event.getEntityTypes()) {
			var renderer = event.getRenderer(type);
			addCharacterLayers(renderer);
		}
	}

	/**
	 * The non-vanilla things a humanoid wears that vanilla has no slot renderer for. Swept over every entity
	 * type and every player skin, so a player picks them up without a hook of its own - the wings and backpack
	 * in particular have to be entity layers rather than curios ones, since the back slot has no renderer to
	 * register.
	 */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void addCharacterLayers(EntityRenderer<?> renderer) {
		if (renderer instanceof LivingEntityRenderer ler && ler.getModel() instanceof HumanoidModel) {
			ler.addLayer(new TouhouHatLayer<>(ler));
			ler.addLayer(new IceWingsLayer<>(ler));
			ler.addLayer(new DevilScrollLayer<>(ler));
			ler.addLayer(new BackpackLayer<>(ler));
			ler.addLayer(new IronDragonflyLayer<>(ler));
			ler.addLayer(new MechanicalArmLayer<>(ler));
		}
	}

}
