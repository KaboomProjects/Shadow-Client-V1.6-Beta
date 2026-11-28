package dev.shadowclient;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.shadowclient.ui.ShadowScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.regex.Pattern;

public class ShadowClient implements ClientModInitializer {
    public static KeyBinding menuKey;
    private static final Pattern IPV4 = Pattern.compile("\\b\\d{1,3}(?:\\.\\d{1,3}){3}(?::\\d{1,5})?\\b");
    private static int errors = 0;

    @Override
    public void onInitializeClient() {
        Config.load();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.shadowclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.shadowclient"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                while (menuKey.wasPressed()) {
                    if (mc.currentScreen == null) mc.setScreen(new ShadowScreen());
                }
                Anticheat.tick(mc);
                VanishDetector.tick(mc);
                EntityHider.tick(mc);
            } catch (Throwable t) {
                if (errors++ < 3) System.err.println("[ShadowClient] Tick-Fehler: " + t);
            }
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            try {
                Hud.render(ctx);
            } catch (Throwable t) {
                if (errors++ < 3) System.err.println("[ShadowClient] HUD-Fehler: " + t);
            }
        });

        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (!Config.I.ipHider || overlay) return message;
            try {
                String s = message.getString();
                if (!IPV4.matcher(s).find()) return message;
                return Text.literal(IPV4.matcher(s).replaceAll("***.***.***.***")).setStyle(message.getStyle());
            } catch (Throwable t) {
                return message;
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Anticheat.clear();
            VanishDetector.clear();
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("shadow")
                        .executes(ctx -> {
                            MinecraftClient mc = MinecraftClient.getInstance();
                            mc.send(() -> mc.setScreen(new ShadowScreen()));
                            return 1;
                        })
                        .then(ClientCommandManager.literal("alts").executes(ctx -> {
                            AltCheck.run();
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("lyrics")
                                .then(ClientCommandManager.literal("start").executes(ctx -> {
                                    Lyrics.start();
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("stop").executes(ctx -> {
                                    Lyrics.stop();
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("offset")
                                        .then(ClientCommandManager.argument("ms", StringArgumentType.word()).executes(ctx -> {
                                            try {
                                                Config.I.lyricsOffset = Integer.parseInt(StringArgumentType.getString(ctx, "ms"));
                                                Config.save();
                                                chat("Lyrics-Offset: " + Config.I.lyricsOffset + " ms", Formatting.GREEN);
                                            } catch (NumberFormatException e) {
                                                chat("Bitte eine Zahl in Millisekunden angeben.", Formatting.RED);
                                            }
                                            return 1;
                                        }))))));

        System.out.println("[ShadowClient] geladen.");
    }

    public static void chat(String msg) {
        chat(msg, Formatting.GRAY);
    }

    public static void chat(String msg, Formatting color) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        mc.player.sendMessage(Text.literal("[Shadow] ").formatted(Formatting.LIGHT_PURPLE)
                .append(Text.literal(msg).formatted(color)), false);
    }
}
