package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import moddedmite.rustedironcore.api.chat.ChatClickAction;
import moddedmite.rustedironcore.api.chat.ChatClickEvent;
import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextColor;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextComponentSerializer;
import moddedmite.rustedironcore.api.chat.TextHoverEvent;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IConnectionListener;
import moddedmite.rustedironcore.api.event.listener.ITickListener;
import net.minecraft.EntityClientPlayerMP;
import net.minecraft.EntityPlayer;
import net.minecraft.Minecraft;
import net.minecraft.NetClientHandler;
import net.minecraft.Packet1Login;
import net.minecraft.Packet255KickDisconnect;

import java.net.URI;
import java.util.Locale;

public final class WelcomeNotice {
    public static final String QQ_GROUP_NUMBER = "974848810";
    public static final String QQ_GROUP_URL = "https://qm.qq.com/q/cGNVKfxP0I";

    public static final String DISMISS_COMMAND = "/mate_welcome_dismiss";
    public static final String RESTORE_COMMAND = "/mate_welcome_restore";

    private static final int JOIN_DELAY_TICKS = 20;

    private static final TextColor COLOR_GOLD = TextColor.parse("gold");
    private static final TextColor COLOR_WHITE = TextColor.parse("white");
    private static final TextColor COLOR_AQUA = TextColor.parse("aqua");
    private static final TextColor COLOR_BLUE = TextColor.parse("blue");
    private static final TextColor COLOR_GRAY = TextColor.parse("gray");
    private static final TextColor COLOR_RED = TextColor.parse("red");
    private static final TextColor COLOR_GREEN = TextColor.parse("green");

    private static boolean registered;
    private static NetClientHandler pendingHandler;
    private static int pendingTicks = -1;

    private WelcomeNotice() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        MATEClientConfig.init();

        Handlers.Connection.register(new IConnectionListener() {
            @Override
            public void onClientLoggedIn(NetClientHandler clientHandler, Packet1Login login) {
                if (!MATEClientConfig.shouldShowJoinHint() || !hasConfiguredTarget()) {
                    clearPending();
                    return;
                }
                pendingHandler = clientHandler;
                pendingTicks = JOIN_DELAY_TICKS;
            }

            @Override
            public void onClientQuit(NetClientHandler clientHandler, Packet255KickDisconnect disconnect) {
                clearPending();
            }
        });

        Handlers.Tick.register(new ITickListener() {
            @Override
            public void onClientTick(Minecraft client) {
                if (pendingTicks < 0) {
                    return;
                }
                if (client == null || client.theWorld == null || client.thePlayer == null
                        || client.getNetHandler() != pendingHandler) {
                    if (client == null || client.getNetHandler() != pendingHandler) {
                        clearPending();
                    }
                    return;
                }
                if (pendingTicks > 0) {
                    pendingTicks--;
                    return;
                }
                clearPending();
                if (MATEClientConfig.shouldShowJoinHint() && hasConfiguredTarget()) {
                    sendNotice(client.thePlayer);
                }
            }
        });
    }

    public static boolean handleClientCommand(EntityClientPlayerMP player, String message) {
        if (player == null || message == null) {
            return false;
        }
        String trimmed = message.trim();
        if (DISMISS_COMMAND.equalsIgnoreCase(trimmed)) {
            if (!MATEClientConfig.shouldShowJoinHint()) {
                sendFeedback(player, TextComponent.translatable("mate.welcome.already_dismissed")
                        .withStyle(style -> style.withColor(COLOR_GRAY)));
            } else {
                MATEClientConfig.setShowJoinHint(false);
                sendFeedback(player, TextComponent.translatable("mate.welcome.dismissed",
                                RESTORE_COMMAND, "config/" + MATEClientConfig.FILE_NAME)
                        .withStyle(style -> style.withColor(COLOR_GREEN)));
            }
            return true;
        }
        if (RESTORE_COMMAND.equalsIgnoreCase(trimmed)) {
            MATEClientConfig.setShowJoinHint(true);
            sendFeedback(player, TextComponent.translatable("mate.welcome.restored")
                    .withStyle(style -> style.withColor(COLOR_GREEN)));
            return true;
        }
        return false;
    }

    public static void sendNotice(EntityPlayer player) {
        String number = QQ_GROUP_NUMBER == null ? "" : QQ_GROUP_NUMBER.trim();
        String url = normalizeHttpUrl(QQ_GROUP_URL);
        if (number.isEmpty() && url == null) {
            return;
        }

        TextComponent line1 = TextComponent.literal("").append(prefix());
        if (!number.isEmpty() && url != null) {
            line1.append(TextComponent.translatable("mate.welcome.join_qq",
                            buildCopyNumberComponent(number),
                            buildOpenUrlComponent(url))
                    .withStyle(style -> style.withColor(COLOR_WHITE)));
        } else if (!number.isEmpty()) {
            line1.append(TextComponent.translatable("mate.welcome.join_qq_number_only",
                            buildCopyNumberComponent(number))
                    .withStyle(style -> style.withColor(COLOR_WHITE)));
        } else {
            line1.append(TextComponent.translatable("mate.welcome.join_qq_url_only",
                            buildOpenUrlComponent(url))
                    .withStyle(style -> style.withColor(COLOR_WHITE)));
        }

        TextComponent dismissButton = TextComponent.translatable("mate.welcome.dismiss_button")
                .withStyle(style -> style
                        .withColor(COLOR_RED)
                        .withUnderlined(true)
                        .withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, DISMISS_COMMAND))
                        .withHoverEvent(hoverText(TextComponent.translatable("mate.welcome.dismiss_button.hover")
                                .withStyle(hover -> hover.withColor(COLOR_GRAY)))));

        TextComponent line2 = TextComponent.translatable("mate.welcome.dismiss_line", dismissButton)
                .withStyle(style -> style.withColor(COLOR_GRAY));

        player.sendChatToPlayer(ChatComponents.create(line1));
        player.sendChatToPlayer(ChatComponents.create(line2));
    }

    private static TextComponent buildCopyNumberComponent(String number) {
        return TextComponent.literal("[" + number + "]")
                .withStyle(style -> style
                        .withColor(COLOR_AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ChatClickEvent(ChatClickAction.COPY_TO_CLIPBOARD, number))
                        .withHoverEvent(hoverText(TextComponent.translatable("mate.welcome.copy_qq.hover", number)
                                .withStyle(hover -> hover.withColor(COLOR_AQUA)))));
    }

    private static TextComponent buildOpenUrlComponent(String url) {
        TextComponent tooltip = TextComponent.translatable("mate.welcome.open_url.hover")
                .withStyle(style -> style.withColor(COLOR_WHITE))
                .append(TextComponent.literal("\n"))
                .append(TextComponent.literal(url).withStyle(style -> style.withColor(COLOR_GRAY)));

        return TextComponent.translatable("mate.welcome.open_url")
                .withStyle(style -> style
                        .withColor(COLOR_BLUE)
                        .withUnderlined(true)
                        .withClickEvent(new ChatClickEvent(ChatClickAction.OPEN_URL, url))
                        .withHoverEvent(hoverText(tooltip)));
    }

    private static TextComponent prefix() {
        return TextComponent.literal("[" + MachinesAreTooEasy.DISPLAY_NAME + "] ")
                .withStyle(style -> style.withColor(COLOR_GOLD).withBold(true));
    }

    private static void sendFeedback(EntityPlayer player, TextComponent body) {
        TextComponent line = TextComponent.literal("").append(prefix()).append(body);
        player.sendChatToPlayer(ChatComponents.create(line));
    }

    private static TextHoverEvent hoverText(TextComponent component) {
        return new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT, TextComponentSerializer.toJsonElement(component));
    }

    private static boolean hasConfiguredTarget() {
        return (QQ_GROUP_NUMBER != null && !QQ_GROUP_NUMBER.isBlank()) || normalizeHttpUrl(QQ_GROUP_URL) != null;
    }

    private static String normalizeHttpUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(raw.trim());
            String scheme = uri.getScheme();
            if (scheme == null || uri.getHost() == null) {
                return null;
            }
            String lower = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(lower) && !"https".equals(lower)) {
                return null;
            }
            return uri.toASCIIString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void clearPending() {
        pendingHandler = null;
        pendingTicks = -1;
    }
}
