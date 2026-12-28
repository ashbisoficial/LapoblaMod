package com.voranix.lapobla.tattoo.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TattooClientSetup {
    private TattooClientSetup() {
    }

    @SubscribeEvent
    public static void defs(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(TattooLayer.NORMAL, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.05F), false), 64, 64));
        e.registerLayerDefinition(TattooLayer.SLIM, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.05F), true), 64, 64));
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer pr) pr.addLayer(new TattooLayer(pr, e.getEntityModels(), skin.equals("slim")));
        }
    }
}
