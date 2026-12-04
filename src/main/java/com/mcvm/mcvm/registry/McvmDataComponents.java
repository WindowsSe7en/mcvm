package com.mcvm.mcvm.registry;

import com.mcvm.mcvm.McvmMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class McvmDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, McvmMod.MOD_ID);

    public record DiskData(String diskId, int sizeGb, String format) {
        public static final Codec<DiskData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("disk_id").forGetter(DiskData::diskId),
                Codec.INT.fieldOf("size_gb").forGetter(DiskData::sizeGb),
                Codec.STRING.optionalFieldOf("format", "AUTO").forGetter(DiskData::format)
        ).apply(instance, DiskData::new));

        public static final StreamCodec<ByteBuf, DiskData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, DiskData::diskId,
                ByteBufCodecs.VAR_INT, DiskData::sizeGb,
                ByteBufCodecs.STRING_UTF8, DiskData::format,
                DiskData::new
        );

        public DiskData(String diskId, int sizeGb) {
            this(diskId, sizeGb, "AUTO");
        }
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DiskData>> DISK_DATA =
            DATA_COMPONENTS.registerComponentType("disk_data", builder -> builder
                    .persistent(DiskData.CODEC)
                    .networkSynchronized(DiskData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ISO_NAME =
            DATA_COMPONENTS.registerComponentType("iso_name", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private McvmDataComponents() {
    }
}
