package com.voranix.lapobla.shop.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.shop.PriceSignBlock;
import com.voranix.lapobla.shop.ShelfBE;
import com.voranix.lapobla.shop.ShelfBlock;
import com.voranix.lapobla.shop.ShelfType;
import com.voranix.lapobla.shop.ShopRegistry;
import com.voranix.lapobla.shop.SignBE;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Dibuja los items y los precios de los estantes, y el texto de los carteles. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ShopRenderers {
    private ShopRenderers() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ShopRegistry.SHELF_BE.get(), ShelfRenderer::new);
        e.registerBlockEntityRenderer(ShopRegistry.SIGN_BE.get(), SignRenderer::new);
        e.registerBlockEntityRenderer(ShopRegistry.REGISTER_BE.get(), RegRenderer::new);
    }

    /** Sistema de coordenadas del bloque con el frente-norte girado hacia el frente real. */
    private static void frame(PoseStack ps, Direction facing) {
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        ps.translate(-0.5, -0.5, -0.5);
    }

    private static void text(Font font, PoseStack ps, MultiBufferSource buf, int light, String s, float x, float y, float z, float base, float maxW, int color) {
        if (s == null || s.isEmpty()) return;
        float w = font.width(s);
        float sc = Math.min(base, maxW / Math.max(1F, w));
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F));
        ps.scale(sc, -sc, sc);
        font.drawInBatch(s, -w / 2F, -4F, color, false, ps.last().pose(), buf, Font.DisplayMode.NORMAL, 0, light);
        ps.popPose();
    }

    static class ShelfRenderer implements BlockEntityRenderer<ShelfBE> {
        private final BlockEntityRendererProvider.Context ctx;

        ShelfRenderer(BlockEntityRendererProvider.Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public void render(ShelfBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            BlockState st = be.getBlockState();
            if (!(st.getBlock() instanceof ShelfBlock sb) || be.getLevel() == null) return;
            ShelfType t = sb.type;
            Direction f = st.getValue(ShelfBlock.FACING);
            for (int i = 0; i < t.count(); i++) {
                ItemStack s = be.items[i];
                if (s.isEmpty()) continue;
                ps.pushPose();
                frame(ps, f);
                ps.pushPose();
                ps.translate(t.itemX(i), t.itemY(i), t.itemZ(i));
                ps.scale(t.scale, t.scale, t.scale);
                ctx.getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, be.getLevel(), i);
                ps.popPose();
                if (be.prices[i] > 0) text(ctx.getFont(), ps, buf, light, Money.pesos(be.prices[i]), t.itemX(i), t.textY(i), t.textZ(i), 0.0075F, t.textMaxW, 0xFF1A1A1A);
                ps.popPose();
            }
        }
    }

    static class RegRenderer implements BlockEntityRenderer<com.voranix.lapobla.shop.CashRegisterBE> {
        private final BlockEntityRendererProvider.Context ctx;

        RegRenderer(BlockEntityRendererProvider.Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public void render(com.voranix.lapobla.shop.CashRegisterBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            if (be.pending <= 0) return;
            BlockState st = be.getBlockState();
            if (!(st.getBlock() instanceof com.voranix.lapobla.shop.CashRegisterBlock)) return;
            ps.pushPose();
            frame(ps, st.getValue(com.voranix.lapobla.shop.CashRegisterBlock.FACING));
            text(ctx.getFont(), ps, buf, 0xF000F0, Money.pesos(be.pending), 0.5F, 0.62F, 0.2F, 0.02F, 0.9F, 0xFF55FF55);
            ps.popPose();
        }
    }

    static class SignRenderer implements BlockEntityRenderer<SignBE> {
        private final BlockEntityRendererProvider.Context ctx;

        SignRenderer(BlockEntityRendererProvider.Context ctx) {
            this.ctx = ctx;
        }

        @Override
        public void render(SignBE be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            BlockState st = be.getBlockState();
            if (!(st.getBlock() instanceof PriceSignBlock sb)) return;
            ps.pushPose();
            frame(ps, st.getValue(PriceSignBlock.FACING));
            if (sb.board) {
                float[] ys = {0.81F, 0.62F, 0.42F};
                for (int i = 0; i < 3; i++) text(ctx.getFont(), ps, buf, light, be.lines[i], 0.5F, ys[i], 0.381F, i == 0 ? 0.017F : 0.014F, 0.82F, 0xFFF4F1E8);
            } else {
                float[] ys = {0.34F, 0.20F};
                for (int i = 0; i < 2; i++) text(ctx.getFont(), ps, buf, light, be.lines[i], 0.5F, ys[i], 0.4625F, i == 0 ? 0.012F : 0.010F, 0.56F, 0xFF111111);
            }
            ps.popPose();
        }
    }
}
