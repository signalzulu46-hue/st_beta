package com.stbeta.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stbeta.item.JetpackItem;
import com.stbeta.jetpack.JetpackAnimContext;
import com.stbeta.jetpack.JetpackData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

// Oyuncunun sirtinda jetpack'i ve boruya takili lazerleri cizer
public class JetpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public JetpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack jet = JetpackData.getWorn(player);
        if (jet.isEmpty() || !(jet.getItem() instanceof JetpackItem) || player.isInvisible()) {
            return;
        }
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();

        pose.pushPose();
        // govdenin (egilme dahil) hareketini takip et
        getParentModel().body.translateAndRotate(pose);
        // GeckoLib modelleri y-yukari eksenli; govde merkezine (omuz hizasi = model y 24) oturt
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0D, -24.0D / 16.0D, 0.0D);

        JetpackAnimContext.playerId = player.getId();
        JetpackAnimContext.flying = JetpackItem.getFuel(jet) > 0.0F && !player.onGround()
                && !player.isInWater() && !player.isFallFlying();
        itemRenderer.renderStatic(jet, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffer, player.level(), player.getId());
        JetpackAnimContext.reset();

        renderMounted(pose, buffer, light, player, jet, false);
        renderMounted(pose, buffer, light, player, jet, true);
        pose.popPose();
    }

    private void renderMounted(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                               ItemStack jet, boolean right) {
        ItemStack gun = JetpackItem.getMounted(jet, right);
        if (gun.isEmpty()) {
            return;
        }
        pose.pushPose();
        // boru ustunde omuz hizasinin biraz ustu; oyuncunun sagi +x
        pose.translate((right ? 1.0D : -1.0D) * 5.0D / 16.0D, 29.0D / 16.0D, 5.6D / 16.0D);
        pose.scale(0.22F, 0.22F, 0.22F);
        Minecraft.getInstance().getItemRenderer().renderStatic(gun, ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffer, player.level(), player.getId() + (right ? 1 : 2));
        pose.popPose();
    }
}
