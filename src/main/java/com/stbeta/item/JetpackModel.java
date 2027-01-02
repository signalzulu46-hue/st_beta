package com.stbeta.item;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class JetpackModel extends GeoModel<JetpackItem> {

    @Override
    public ResourceLocation getModelResource(JetpackItem animatable) {
        return new ResourceLocation("st_beta", "geo/item/jetpack.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(JetpackItem animatable) {
        return new ResourceLocation("st_beta", "textures/item/jetpack.png");
    }

    @Override
    public ResourceLocation getAnimationResource(JetpackItem animatable) {
        return new ResourceLocation("st_beta", "animations/item/jetpack.animation.json");
    }
}
