package com.stbeta.client;

import com.stbeta.item.LaserGunItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public class ClientArmEvents {

    // Zombi gibi duz ileri uzanan kollar. Bakilan yone gore serbestce doner.
    // Ates ederken Minecraft sadece kullanilan elin kolunu hareket ettirir,
    // o yuzden burada silah tutan HER iki kolu da kaldiriyoruz.
    public static final HumanoidModel.ArmPose ZOMBIE_GUN_POSE = HumanoidModel.ArmPose.create(
            "ST_BETA_ZOMBIE_GUN",
            false,
            (model, entity, arm) -> {
                boolean rightIsMain = entity.getMainArm() == HumanoidArm.RIGHT;
                ItemStack rightStack = rightIsMain ? entity.getMainHandItem() : entity.getOffhandItem();
                ItemStack leftStack = rightIsMain ? entity.getOffhandItem() : entity.getMainHandItem();
                if (rightStack.getItem() instanceof LaserGunItem) {
                    raise(model.rightArm, model);
                }
                if (leftStack.getItem() instanceof LaserGunItem) {
                    raise(model.leftArm, model);
                }
            }
    );

    private static void raise(ModelPart part, HumanoidModel<?> model) {
        part.xRot = -1.5708F + model.head.xRot;
        part.yRot = model.head.yRot;
        part.zRot = 0.0F;
    }
}
