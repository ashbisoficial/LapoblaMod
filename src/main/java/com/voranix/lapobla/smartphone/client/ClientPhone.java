package com.voranix.lapobla.smartphone.client;

import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.ModItems;
import com.voranix.lapobla.smartphone.PhoneCase;
import com.voranix.lapobla.smartphone.PhoneNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Estado del telefono en el cliente y utilidades para abrir la pantalla / hablar con el servidor. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientPhone {
    public static CompoundTag state = new CompoundTag();

    private ClientPhone() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> ItemProperties.register(ModItems.PHONE.get(), new ResourceLocation(LaPobla.MODID, "case"),
                (stack, level, entity, seed) -> PhoneCase.of(stack).ordinal()));
        e.enqueueWork(() -> ItemProperties.register(ModItems.CASE.get(), new ResourceLocation(LaPobla.MODID, "case"),
                (stack, level, entity, seed) -> PhoneCase.of(stack).ordinal()));
        e.enqueueWork(() -> ItemProperties.register(ModItems.PHONE.get(), new ResourceLocation(LaPobla.MODID, "model"),
                (stack, level, entity, seed) -> com.voranix.lapobla.smartphone.PhoneModel.of(stack).ordinal()));
    }

    public static void open() {
        state = new CompoundTag();
        Minecraft.getInstance().setScreen(new PhoneScreen());
        send("sync", new CompoundTag());
    }

    public static void send(String action, CompoundTag args) {
        PhoneNet.sendAction(action, args);
    }

    public static void receive(CompoundTag tag) {
        if (tag.getBoolean("_atm")) {
            if (Minecraft.getInstance().screen instanceof com.voranix.lapobla.atm.client.AtmScreen as) as.onState(tag);
            return;
        }
        if (tag.getBoolean("_photo")) { PhotoCache.put(tag.getString("id"), tag.getByteArray("data")); return; }
        if (tag.getBoolean("_frame")) {
            if (tag.getBoolean("off")) { PhoneCamera.callLive = false; PhotoCache.clearFrame(); }
            else PhotoCache.setFrame(tag.getByteArray("data"));
            return;
        }
        state = tag;
        CompoundTag call = tag.getCompound("call");
        PhoneCamera.callLive = tag.contains("call") && call.getString("status").equals("active") && call.getBoolean("video");
        if (!PhoneCamera.callLive) PhotoCache.clearFrame();
        if (Minecraft.getInstance().screen instanceof PhoneScreen ps) ps.onState();
    }
}
