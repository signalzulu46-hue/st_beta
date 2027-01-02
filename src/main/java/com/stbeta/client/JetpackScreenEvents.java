package com.stbeta.client;

import com.stbeta.StBetaMod;
import com.stbeta.jetpack.JetpackData;
import com.stbeta.network.ModNetwork;
import com.stbeta.network.SlotClickPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// Envanter ekraninda zirh yuvalarinin yanina jetpack yuvasi ekler
@Mod.EventBusSubscriber(modid = StBetaMod.MOD_ID, value = Dist.CLIENT)
public class JetpackScreenEvents {

    // Yuvanin envanter penceresine gore konumu (botlarin hemen sagi)
    private static final int SLOT_X = 26;
    private static final int SLOT_Y = 62;

    private static int slotLeft(InventoryScreen screen) {
        int left = screen.getRecipeBookComponent().updateScreenPosition(screen.width, 176);
        return left + SLOT_X;
    }

    private static int slotTop(InventoryScreen screen) {
        return (screen.height - 166) / 2 + SLOT_Y;
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int x = slotLeft(screen);
        int y = slotTop(screen);

        // vanilla yuva gorunumu
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);

        ItemStack worn = JetpackData.getWorn(mc.player);
        if (!worn.isEmpty()) {
            g.renderItem(worn, x + 1, y + 1);
            g.renderItemDecorations(mc.font, worn, x + 1, y + 1);
        }

        int mx = event.getMouseX();
        int my = event.getMouseY();
        boolean hover = mx >= x + 1 && mx < x + 17 && my >= y + 1 && my < y + 17;
        if (hover) {
            g.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
            if (!worn.isEmpty()) {
                g.renderTooltip(mc.font, worn, mx, my);
            }
        }
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) {
            return;
        }
        int x = slotLeft(screen);
        int y = slotTop(screen);
        double mx = event.getMouseX();
        double my = event.getMouseY();
        if (mx >= x + 1 && mx < x + 17 && my >= y + 1 && my < y + 17) {
            ModNetwork.CHANNEL.sendToServer(new SlotClickPacket(Screen.hasShiftDown()));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        JetpackData.CLIENT.clear();
    }
}
