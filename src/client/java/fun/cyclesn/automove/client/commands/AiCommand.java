package fun.cyclesn.automove.client.commands;

import static fun.cyclesn.automove.client.AutomoveClient.LOGGER;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import com.mojang.brigadier.arguments.StringArgumentType;
import fun.cyclesn.automove.client.ai.AiService;
import fun.cyclesn.automove.client.rag.EmbeddingClient;

import static fun.cyclesn.automove.client.AutomoveClient.kb;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.text.RawFilteredPair;
import net.minecraft.text.Text;

import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;


public class AiCommand {
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(
                    literal("ai")
                            .then(argument("question", StringArgumentType.greedyString())
                                    .executes(context -> {
                                        FabricClientCommandSource source = context.getSource();
                                        String question = StringArgumentType.getString(context, "question");
                                        source.sendFeedback(Text.literal("§7[AI] §f你的问题：§e" + question));
                                        AiService.ask(question, source);
                                        return 1;
                                    }))
            );
            dispatcher.register(literal("ai")
                    .then(ClientCommandManager.literal("read")
                            .then(ClientCommandManager.literal("clear")
                                    .executes(context -> {
                                        FabricClientCommandSource src = context.getSource();

                                        try {
                                            kb.clear();
                                            src.sendFeedback(Text.literal("§a知识库已清空！"));
                                        } catch (Exception e) {
                                            src.sendFeedback(Text.literal("§c清空知识库失败: " + e.getMessage()));
                                            LOGGER.error(e.getMessage());
                                        }

                                        return 1;
                                    })
                            )
                    )
            );
            dispatcher.register(
                    ClientCommandManager.literal("ai")
                            .then(ClientCommandManager.literal("read")
                                    .executes(context -> {
                                        MinecraftClient client = MinecraftClient.getInstance();
                                        if (client.player == null) return 0;

                                        ItemStack stack = client.player.getMainHandStack();
                                        FabricClientCommandSource source = context.getSource();

                                        // 新 API
                                        var writable = stack.get(DataComponentTypes.WRITABLE_BOOK_CONTENT);
                                        var written = stack.get(DataComponentTypes.WRITTEN_BOOK_CONTENT);

                                        // 页数据容器
                                        List<RawFilteredPair<String>> stringPages = null;
                                        List<RawFilteredPair<Text>> textPages = null;

                                        if (writable != null) {
                                            stringPages = writable.pages(); // List<String>
                                        } else if (written != null) {
                                            textPages = written.pages();    // List<Text>
                                        } else {
                                            client.inGameHud.getChatHud().addMessage(Text.literal("§c你手上没有书或者书没有内容！"));
                                            return 1;
                                        }

                                        int index = 1;

                                        if (stringPages != null) {
                                            if (stringPages.isEmpty()) {
                                                client.inGameHud.getChatHud().addMessage(Text.literal("§c书没有内容！"));
                                                return 1;
                                            }

                                            for (RawFilteredPair<String> page : stringPages) {
                                                client.inGameHud.getChatHud().addMessage(Text.literal("§a读取第 §e" + index + " §a页"));
                                                EmbeddingClient.embed(String.valueOf(page), source);
                                                index++;
                                            }

                                        } else if (textPages != null) {
                                            if (textPages.isEmpty()) {
                                                client.inGameHud.getChatHud().addMessage(Text.literal("§c书没有内容！"));
                                                return 1;
                                            }

                                            for (RawFilteredPair<Text> page : textPages) {
                                                client.inGameHud.getChatHud().addMessage(Text.literal("§a读取第 §e" + index + " §a页"));
                                                EmbeddingClient.embed(page.toString(), source);
                                                LOGGER.info(page.toString());
                                                index++;
                                            }
                                        }

                                        client.inGameHud.getChatHud().addMessage(Text.literal("§a已完成读取，共 " + (index - 1) + " 页。"));
                                        return 1;
                                    })
                            )
            );
        });
    }
}
