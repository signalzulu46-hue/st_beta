package com.stbeta.item;

import software.bernie.geckolib.renderer.GeoItemRenderer;

public class LaserGunRenderer extends GeoItemRenderer<LaserGunItem> {

    public LaserGunRenderer() {
        super(new LaserGunModel());
    }

    // GeckoLib varsayilan olarak tum silahlar ve tum gorunumler (el, bar, yer) icin TEK bir
    // animasyon sayaci kullanir; bu yuzden biri ates ederken digerleri de etkilenir.
    // Her gorunume (sag el, sol el, 3. bakis, envanter, yer...) ayri sayac veriyoruz.
    @Override
    public long getInstanceId(LaserGunItem animatable) {
        long base = super.getInstanceId(animatable);
        int ctx = this.renderPerspective != null ? this.renderPerspective.ordinal() : 0;
        return base * 64L + ctx;
    }
}
