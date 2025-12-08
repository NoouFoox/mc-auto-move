package fun.cyclesn.automove.client.commands;

import fun.cyclesn.automove.client.config.AutoMoveConfig;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;

public class QuickReconnect {

    private static boolean pending = false;
    private static int delay = 0;
    private static ServerInfo lastServer = null;

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(
                    ClientCommandManager.literal("reconnect")
                            .executes(context -> {
                                QuickReconnect.quickReconnect();
                                return 1;
                            })
            );
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!pending) return;

            if (delay > 0) {
                delay--;
                return;
            }

            pending = false;
            reconnectNow(client);
        });
    }

    /**
     * 主入口：断开并延迟重连
     */
    public static void quickReconnect() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getCurrentServerEntry() == null) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("§c你不在任何服务器内。"), false);
            }
            return;
        }
        lastServer = client.getCurrentServerEntry();
        client.disconnect(new TitleScreen(), true);
        delay = AutoMoveConfig.INSTANCE.reconnectDelay * 20;
        if (delay <= 0) {
            delay = 80;
        }
        pending = true;
    }

    private static void reconnectNow(MinecraftClient client) {
        if (lastServer == null) return;
        ConnectScreen.connect(
                new TitleScreen(),
                client,
                ServerAddress.parse(lastServer.address),
                lastServer,
                false,
                null
        );
    }
}
