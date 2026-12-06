package com.stbeta.client;

import com.stbeta.item.LaserGunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "st_beta", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientArmEvents {

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        PlayerModel<?> model = event.getRenderer().getModel();

        boolean mainHandGun = player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof LaserGunItem;
        boolean offHandGun = player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof LaserGunItem;

        if (mainHandGun) {
            model.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
        }
        if (offHandGun) {
            model.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
        }
    }
}
