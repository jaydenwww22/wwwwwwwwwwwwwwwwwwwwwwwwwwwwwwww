package dev.killsound;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class KillSoundMod implements ClientModInitializer {
    public static Config config;

    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(
            Identifier.fromNamespaceAndPath("killsound", "haircut"));
    // So lange nach deinem letzten Schlag zählt ein Tod als dein Kill
    private static final int HIT_WINDOW = 100; // Ticks = 5 Sekunden

    private final Map<UUID, Integer> hits = new HashMap<>();
    // Schon behandelte Tode, damit kein Sound doppelt kommt
    private final Map<UUID, Integer> done = new HashMap<>();
    private int tick;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.killsound.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("killsound", "main"))));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof Player target && target != player) {
                hits.put(target.getUUID(), tick);
            }
            return InteractionResult.PASS;
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) onChat(message);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) client.setScreen(new MenuScreen(null));
            onTick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            hits.clear();
            done.clear();
        });
    }

    /** Vanilla-Todesmeldung: erstes Argument = Opfer, zweites = Killer. */
    private void onChat(Component message) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getConnection() == null) return;
        if (!(message.getContents() instanceof TranslatableContents text)) return;
        if (!text.getKey().startsWith("death.")) return;
        Object[] args = text.getArgs();
        if (args.length < 2) return;

        String victim = name(args[0]);
        String killer = name(args[1]);
        var info = client.getConnection().getPlayerInfo(victim);
        if (info == null) return; // Opfer ist kein Spieler

        UUID id = info.getProfile().id();
        if (done.containsKey(id)) return;
        done.put(id, tick);
        hits.remove(id);

        String me = client.player.getName().getString();
        if (!victim.equals(me) && killer.equals(client.player.getDisplayName().getString())
                || !victim.equals(me) && killer.equals(me)) {
            playKill();
        }
    }

    private static String name(Object arg) {
        return arg instanceof Component c ? c.getString() : String.valueOf(arg);
    }

    /** Ersatz für Server mit eigenen Todesmeldungen: Du hast ihn geschlagen und er stirbt kurz darauf. */
    private void onTick(Minecraft client) {
        tick++;
        done.values().removeIf(t -> tick - t > 60);
        hits.values().removeIf(t -> tick - t > HIT_WINDOW);
        if (client.level == null || client.player == null) return;

        for (Player p : client.level.players()) {
            UUID id = p.getUUID();
            if (p != client.player && hits.containsKey(id) && p.isDeadOrDying()) {
                hits.remove(id);
                if (!done.containsKey(id)) {
                    done.put(id, tick);
                    playKill();
                }
            }
        }
    }

    private void playKill() {
        if (config.enabled) play();
    }

    public static void play() {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SOUND, 1.0f, config.volume));
    }
}
