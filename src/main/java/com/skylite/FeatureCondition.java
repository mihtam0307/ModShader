package com.skylite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;

/**
 * [v0.10] Điều kiện nạp file dữ liệu theo config SkyLite.
 * Dùng trong JSON: "fabric:load_conditions": [{"condition": "skylite:feature", "feature": "night_sky"}]
 * Tắt mod hoặc tắt tính năng => file (timeline) không được nạp khi vào thế giới.
 */
public record FeatureCondition(String feature) implements ResourceCondition {
    public static final MapCodec<FeatureCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("feature").forGetter(FeatureCondition::feature)
    ).apply(instance, FeatureCondition::new));

    public static final ResourceConditionType<FeatureCondition> TYPE =
            ResourceConditionType.create(Identifier.fromNamespaceAndPath(SkyLite.MOD_ID, "feature"), CODEC);

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(RegistryOps.RegistryInfoLookup registryInfo) {
        return SkyLite.config().isFeatureEnabled(feature);
    }
}
