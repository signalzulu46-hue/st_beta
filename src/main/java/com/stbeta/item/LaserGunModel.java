package com.stbeta.item;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class LaserGunModel extends GeoModel<LaserGunItem> {

    @Override
    public ResourceLocation getModelResource(LaserGunItem animatable) {
        // geo/item klasöründeki .geo.json dosyasının adı
        return new ResourceLocation("st_beta", "geo/item/astro_k9_lazer.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(LaserGunItem animatable) {
        // textures/item klasöründeki .png dokusunun adı
        return new ResourceLocation("st_beta", "textures/item/astro_k9_lazer.png");
    }

    @Override
    public ResourceLocation getAnimationResource(LaserGunItem animatable) {
        // animations/item klasöründeki animasyon dosyasının adı
        return new ResourceLocation("st_beta", "animations/item/astro_k9_lazer.animation.json");
    }
}

