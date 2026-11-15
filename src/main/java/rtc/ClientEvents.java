package rtc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;

@EventBusSubscriber(modid = WebRTCMod.MODID, value = Dist.CLIENT)
public class ClientEvents {

    public static boolean mouseInside = false;
    public static boolean superdupershit = false;
    public static boolean reallyActive = false;

    private static long videoframett = 0;

    @SubscribeEvent
    public static void onRender(RenderFrameEvent.Post event) {
        if (Config.VIDEOGET.get()) {

            long now = System.nanoTime();

            if (Config.FPS.get() != 0 && now - videoframett < 1_000_000_000L / Config.FPS.get()) {
                return;
            }

            videoframett = now;

            if (!(Minecraft.getInstance().screen instanceof AdminPanel)) {
                NativeImage image = Screenshot.takeScreenshot(
                        Minecraft.getInstance().getMainRenderTarget());

                VideoStreamer.submit(image, now);

                image.close();
            }
        }
    }

    private static boolean ingamett = false;
    private static int mausmstt = -1;
    public static String title = "";
    private static String titlett = "";

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        InputSimulator.tick();
        JsonObject json = new JsonObject();

        if (Config.MAUSMS.get() != mausmstt) {
            mausmstt = Config.MAUSMS.get();
            json.addProperty("mausms", Config.MAUSMS.get());
        }

        Minecraft mc = Minecraft.getInstance();
        boolean ingame = mc.screen == null;
        if (ingame != ingamett) {
            ingamett = ingame;
            json.addProperty("ingame", ingame);
        }

        if (!title.equals(titlett)) {
            titlett = title;
            json.addProperty("title", title);
        }

        if (!json.isEmpty()) {
            WebRTCServer.sendToAllClients(json.toString());
        }
    }

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (Config.QUIT_GAME_PAGE.get() != null && !Config.QUIT_GAME_PAGE.get().isEmpty())
                WebRTCServer.sendToAllClients("{\"to\":\"" + Config.QUIT_GAME_PAGE.get() + "\"}");
            IPHandler.save();
        }, "WebRTC-Shutdown"));
    }
}