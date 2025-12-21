package fun.cyclesn.automove.client.entity;

import fun.cyclesn.automove.client.config.AutoMoveConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Objects;

import static fun.cyclesn.automove.client.AutomoveClient.LOGGER;

public class FindEntity {
    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null
                    || !AutoMoveConfig.INSTANCE.findEntity
                    || AutoMoveConfig.INSTANCE.findEntityName.isEmpty()) return;

            String[] names = AutoMoveConfig.INSTANCE.findEntityName.split("\\s*,\\s*");

            // 每次 tick 清理高亮，重新添加
            EntityHighlighter.clear();

            for (Entity entity : client.world.getEntities()) {
                if ("*".equals(AutoMoveConfig.INSTANCE.findEntityName)) {
                    EntityHighlighter.highlight(entity);
                    continue;
                }

                String displayName = entity.getDisplayName() != null ? entity.getDisplayName().getString() : "";
                Identifier typeId = Registries.ENTITY_TYPE.getId(entity.getType());
                String typeIdStr = typeId.toString();
                for (String name : names) {
                    if (name.isEmpty()) continue;

                    if ("*".equals(name)) {
                        EntityHighlighter.highlight(entity);
                        break;
                    }
                    if (name.startsWith("type:")) {
                        String typeKey = name.substring("type:".length());
                        if (typeIdStr.contains(typeKey)) {
                            EntityHighlighter.highlight(entity);
                            break;
                        }
                    }
                    if (displayName.contains(name)) {
                        EntityHighlighter.highlight(entity);
                        break;
                    }
                }
            }
        });
    }

}
