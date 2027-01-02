package com.stbeta.item;

import com.stbeta.jetpack.JetpackAnimContext;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class JetpackRenderer extends GeoItemRenderer<JetpackItem> {

    public JetpackRenderer() {
        super(new JetpackModel());
    }

    // Her gorunum (el, envanter, yer) ve her oyuncu icin ayri animasyon sayaci
    @Override
    public long getInstanceId(JetpackItem animatable) {
        long base = super.getInstanceId(animatable);
        int ctx = this.renderPerspective != null ? this.renderPerspective.ordinal() : 0;
        long id = base * 64L + ctx;
        if (JetpackAnimContext.playerId >= 0) {
            id += (JetpackAnimContext.playerId + 1L) * 1_000_000L;
        }
        return id;
    }
}
