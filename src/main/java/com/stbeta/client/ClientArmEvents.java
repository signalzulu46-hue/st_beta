package com.stbeta.client;

import com.stbeta.item.LaserGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class ClientArmEvents {

    // Mod acilirken cagrilir. Bu cagri sinifi (ve asagidaki ozel kol pozunu) oyun
    // oyuncu modelini cizmeye baslamadan ONCE olusturur. Gec olusturulursa
    // Minecraft'in kol pozu tablosu eski boyutta kalir ve oyun coker.
    public static void init() {
    }

    // Zombi gibi duz ileri uzanan, sabit kollar. Sadece bakilan yone gore doner.
    // Ates ederken Minecraft sadece kullanilan elin kolunu hareket ettirir,
    // o yuzden silah tutan HER iki kolu da burada ayarliyoruz.
    public static final HumanoidModel.ArmPose ZOMBIE_GUN_POSE = HumanoidModel.ArmPose.create(
            "ST_BETA_ZOMBIE_GUN",
            false,
            (model, entity, arm) -> {
                boolean rightIsMain = entity.getMainArm() == HumanoidArm.RIGHT;
                ItemStack rightStack = rightIsMain ? entity.getMainHandItem() : entity.getOffhandItem();
                ItemStack leftStack = rightIsMain ? entity.getOffhandItem() : entity.getMainHandItem();
                if (rightStack.getItem() instanceof LaserGunItem) {
                    raise(model.rightArm, model, entity, 1.0F);
                }
                if (leftStack.getItem() instanceof LaserGunItem) {
                    raise(model.leftArm, model, entity, -1.0F);
                }
            }
    );

    // Minecraft kollara pose'dan SONRA hafif bir "nefes alma" sallanmasi ekler.
    // Burada ayni miktari onceden cikarip sallanmayi sifirliyoruz (kollar kilitli kalir).
    private static void raise(ModelPart part, HumanoidModel<?> model, LivingEntity entity, float dir) {
        float age = entity.tickCount + Minecraft.getInstance().getFrameTime();
        float bobZ = dir * (Mth.cos(age * 0.09F) * 0.05F + 0.05F);
        float bobX = dir * Mth.sin(age * 0.067F) * 0.05F;
        part.xRot = -1.5708F + model.head.xRot - bobX;
        part.yRot = model.head.yRot;
        part.zRot = -bobZ;
    }
}
