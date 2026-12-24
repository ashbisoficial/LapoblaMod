package com.voranix.lapobla.phone.client;

import com.voranix.lapobla.LaPobla;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Path;

/** Activa las texturas pixeladas del telefono por encima de las de MRPhone. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PhonePixelPack {
    private PhonePixelPack() {
    }

    @SubscribeEvent
    public static void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES || !ModList.get().isLoaded("newphone")) {
            return;
        }
        Path root = ModList.get().getModFileById(LaPobla.MODID).getFile().findResource("phone_pack");
        Pack pack = Pack.readMetaAndCreate("lapobla:phone_pack", Component.literal("Telefono La Pobla"), true,
                id -> new PathPackResources(id, root, false), PackType.CLIENT_RESOURCES,
                Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }
}
