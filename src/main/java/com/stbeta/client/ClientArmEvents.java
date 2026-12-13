package com.stbeta.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;

public class ClientArmEvents {

    // Zombi gibi duz ileri uzanan kollar. Yukari/asagi ve saga/sola bakisi takip eder.
    public static final HumanoidModel.ArmPose ZOMBIE_GUN_POSE = HumanoidModel.ArmPose.create(
            "ST_BETA_ZOMBIE_GUN",
            false,
            (model, entity, arm) -> {
                ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                part.xRot = -1.5708F + model.head.xRot;
                part.yRot = model.head.yRot;
                part.zRot = 0.0F;
            }
    );
}
