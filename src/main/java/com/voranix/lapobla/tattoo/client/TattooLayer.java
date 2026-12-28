package com.voranix.lapobla.tattoo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.voranix.lapobla.LaPobla;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Dibuja los tatuajes del jugador como una capa de piel un poco mas grande que el cuerpo. */
public class TattooLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation NORMAL = new ModelLayerLocation(new ResourceLocation(LaPobla.MODID, "tattoo"), "main");
    public static final ModelLayerLocation SLIM = new ModelLayerLocation(new ResourceLocation(LaPobla.MODID, "tattoo_slim"), "main");

    private final PlayerModel<AbstractClientPlayer> model;

    public TattooLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models, boolean slim) {
        super(parent);
        this.model = new PlayerModel<>(models.bakeLayer(slim ? SLIM : NORMAL), slim);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        List<String> list = ClientTattoos.get(p.getUUID());
        if (list.isEmpty() || p.isInvisible()) return;
        getParentModel().copyPropertiesTo(model);
        model.setupAnim(p, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        int overlay = LivingEntityRenderer.getOverlayCoords(p, 0.0F);
        for (String id : list) {
            VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(new ResourceLocation(LaPobla.MODID, "textures/tattoo/" + id + ".png")));
            model.renderToBuffer(ps, vc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
