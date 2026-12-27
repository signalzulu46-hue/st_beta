package com.stbeta.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.stbeta.StBetaMod;
import com.stbeta.item.LaserGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// Ekranin iki kosesinde silah basina enerji cubugu. Sol cubuk sol eldeki, sag cubuk sag eldeki silah.
@Mod.EventBusSubscriber(modid = StBetaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class EnergyHud {

    private static final ResourceLocation BAR_EMPTY =
            new ResourceLocation(StBetaMod.MOD_ID, "textures/gui/enerji_cubuk_bos.png");
    private static final ResourceLocation BAR_FULL =
            new ResourceLocation(StBetaMod.MOD_ID, "textures/gui/enerji_cubuk_dolu.png");
    private static final ResourceLocation MESSAGE =
            new ResourceLocation(StBetaMod.MOD_ID, "textures/gui/enerji_mesaj.png");

    // Doku boyutlari (piksel) ve ekranda cizilecek boyutlar
    private static final int BAR_TEX_W = 12;
    private static final int BAR_TEX_H = 25;
    private static final int BAR_W = 32;
    private static final int BAR_H = 67;
    private static final int MSG_TEX_W = 136;
    private static final int MSG_TEX_H = 9;
    private static final int MSG_SCALE = 2;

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
        ItemStack rightStack = rightMain ? p.getMainHandItem() : p.getOffhandItem();
        ItemStack leftStack = rightMain ? p.getOffhandItem() : p.getMainHandItem();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        boolean anyEmpty = false;
        int barY = h - BAR_H - 12;
        if (leftStack.getItem() instanceof LaserGunItem) {
            float e = LaserGunItem.getEnergy(leftStack);
            drawBar(g, mc.font, 4, barY, e, false);
            anyEmpty |= e <= 0.0F;
        }
        if (rightStack.getItem() instanceof LaserGunItem) {
            float e = LaserGunItem.getEnergy(rightStack);
            drawBar(g, mc.font, w - 4 - BAR_W, barY, e, true);
            anyEmpty |= e <= 0.0F;
        }

        if (anyEmpty && !p.getAbilities().instabuild) {
            int mw = MSG_TEX_W * MSG_SCALE;
            int mh = MSG_TEX_H * MSG_SCALE;
            g.blit(MESSAGE, (w - mw) / 2, (int) (h * 0.72F) - mh / 2, mw, mh,
                    0, 0, MSG_TEX_W, MSG_TEX_H, MSG_TEX_W, MSG_TEX_H);
        }
        RenderSystem.disableBlend();
    }

    private static void drawBar(GuiGraphics g, Font font, int x, int y, float energy, boolean rightSide) {
        g.blit(BAR_EMPTY, x, y, BAR_W, BAR_H, 0, 0, BAR_TEX_W, BAR_TEX_H, BAR_TEX_W, BAR_TEX_H);

        int rows = Math.round(BAR_TEX_H * Mth.clamp(energy, 0.0F, 100.0F) / 100.0F);
        if (rows > 0) {
            int destH = Math.round(BAR_H * rows / (float) BAR_TEX_H);
            g.blit(BAR_FULL, x, y + BAR_H - destH, BAR_W, destH,
                    0, BAR_TEX_H - rows, BAR_TEX_W, rows, BAR_TEX_W, BAR_TEX_H);
        }

        String text = "%" + (int) Math.ceil(energy);
        int color = energy <= 0.0F ? 0xFFFF5555 : 0xFFFFFF55;
        int textW = font.width(text) * 2;
        int tx = rightSide ? x + BAR_W - textW : x;
        g.pose().pushPose();
        g.pose().translate(tx, y - 18, 0);
        g.pose().scale(2.0F, 2.0F, 1.0F);
        g.drawString(font, text, 0, 0, color, true);
        g.pose().popPose();
    }
}
