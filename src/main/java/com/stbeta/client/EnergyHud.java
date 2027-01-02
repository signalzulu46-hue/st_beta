package com.stbeta.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.stbeta.StBetaMod;
import com.stbeta.item.JetpackItem;
import com.stbeta.item.LaserGunItem;
import com.stbeta.jetpack.JetpackData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

// Ekranin iki kosesinde enerji cubuklari.
// Sol: takili sol lazer, sol eldeki silah.  Sag: jetpack yakiti (uzun), takili sag lazer, sag eldeki silah.
@Mod.EventBusSubscriber(modid = StBetaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class EnergyHud {

    private static final ResourceLocation BAR_EMPTY =
            new ResourceLocation(StBetaMod.MOD_ID, "textures/gui/enerji_cubuk_bos.png");
    private static final ResourceLocation BAR_FULL =
            new ResourceLocation(StBetaMod.MOD_ID, "textures/gui/enerji_cubuk_dolu.png");
    private static final ResourceLocation MESSAGE =
            new ResourceLocation(StBetaMod.MOD_ID, "textures/gui/enerji_mesaj.png");

    private static final int BAR_TEX_W = 12;
    private static final int BAR_TEX_H = 25;
    private static final int BAR_W = 32;
    private static final int BAR_H = 67;        // silah cubugu
    private static final int BAR_H_JET = 92;    // jetpack cubugu biraz daha uzun
    private static final int GAP = 6;
    private static final int MSG_TEX_W = 136;
    private static final int MSG_TEX_H = 9;
    private static final int MSG_SCALE = 2;

    private static class Bar {
        final float value;
        final int height;
        final boolean fuel;

        Bar(float value, int height, boolean fuel) {
            this.value = value;
            this.height = height;
            this.fuel = fuel;
        }
    }

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("enerji", (gui, g, partialTick, screenWidth, screenHeight) -> render(g, screenWidth, screenHeight));
    }

    private static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) {
            return;
        }
        boolean rightMain = p.getMainArm() == HumanoidArm.RIGHT;
        ItemStack rightHeld = rightMain ? p.getMainHandItem() : p.getOffhandItem();
        ItemStack leftHeld = rightMain ? p.getOffhandItem() : p.getMainHandItem();

        List<Bar> left = new ArrayList<>();
        List<Bar> right = new ArrayList<>();
        boolean gunEmpty = false;
        boolean noFuel = false;

        ItemStack jet = JetpackData.getWorn(p);
        if (jet.getItem() instanceof JetpackItem) {
            float fuel = JetpackItem.getFuel(jet);
            right.add(new Bar(fuel, BAR_H_JET, true));
            noFuel = fuel <= 0.0F;
            ItemStack lm = JetpackItem.getMounted(jet, false);
            ItemStack rm = JetpackItem.getMounted(jet, true);
            if (!lm.isEmpty()) {
                left.add(new Bar(LaserGunItem.getEnergy(lm), BAR_H, false));
            }
            if (!rm.isEmpty()) {
                right.add(new Bar(LaserGunItem.getEnergy(rm), BAR_H, false));
            }
        }
        if (leftHeld.getItem() instanceof LaserGunItem) {
            float e = LaserGunItem.getEnergy(leftHeld);
            left.add(new Bar(e, BAR_H, false));
            gunEmpty |= e <= 0.0F;
        }
        if (rightHeld.getItem() instanceof LaserGunItem) {
            float e = LaserGunItem.getEnergy(rightHeld);
            right.add(new Bar(e, BAR_H, false));
            gunEmpty |= e <= 0.0F;
        }
        if (left.isEmpty() && right.isEmpty()) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        int baseY = h - 12;
        for (int i = 0; i < left.size(); i++) {
            drawBar(g, mc.font, 4 + i * (BAR_W + GAP), baseY, left.get(i), false);
        }
        for (int i = 0; i < right.size(); i++) {
            drawBar(g, mc.font, w - 4 - BAR_W - i * (BAR_W + GAP), baseY, right.get(i), true);
        }

        if (!p.getAbilities().instabuild) {
            if (gunEmpty) {
                int mw = MSG_TEX_W * MSG_SCALE;
                int mh = MSG_TEX_H * MSG_SCALE;
                g.blit(MESSAGE, (w - mw) / 2, (int) (h * 0.72F) - mh / 2, mw, mh,
                        0, 0, MSG_TEX_W, MSG_TEX_H, MSG_TEX_W, MSG_TEX_H);
            }
            if (noFuel) {
                g.drawCenteredString(mc.font, Component.translatable("msg.st_beta.no_fuel"),
                        w / 2, (int) (h * 0.72F) - 26, 0xFFFF5555);
            }
        }
        RenderSystem.disableBlend();
    }

    // baseY: cubugun alt cizgisi
    private static void drawBar(GuiGraphics g, Font font, int x, int baseY, Bar bar, boolean rightSide) {
        int y = baseY - bar.height;
        g.blit(BAR_EMPTY, x, y, BAR_W, bar.height, 0, 0, BAR_TEX_W, BAR_TEX_H, BAR_TEX_W, BAR_TEX_H);

        int rows = Math.round(BAR_TEX_H * Mth.clamp(bar.value, 0.0F, 100.0F) / 100.0F);
        if (rows > 0) {
            int destH = Math.round(bar.height * rows / (float) BAR_TEX_H);
            if (bar.fuel) {
                g.setColor(0.35F, 0.85F, 1.0F, 1.0F); // yakit cubugu acik mavi
            }
            g.blit(BAR_FULL, x, y + bar.height - destH, BAR_W, destH,
                    0, BAR_TEX_H - rows, BAR_TEX_W, rows, BAR_TEX_W, BAR_TEX_H);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        String text = "%" + (int) Math.ceil(bar.value);
        int color = bar.value <= 0.0F ? 0xFFFF5555 : (bar.fuel ? 0xFF55DDFF : 0xFFFFFF55);
        int textW = font.width(text) * 2;
        int tx = rightSide ? x + BAR_W - textW : x;
        g.pose().pushPose();
        g.pose().translate(tx, y - 18, 0);
        g.pose().scale(2.0F, 2.0F, 1.0F);
        g.drawString(font, text, 0, 0, color, true);
        g.pose().popPose();
    }
}
