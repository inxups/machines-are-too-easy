package com.pixulse.machines.register;

import com.google.gson.JsonObject;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.assembler.AssemblerStructure;
import moddedmite.rustedironcore.api.advancement.Advancements;
import moddedmite.rustedironcore.api.advancement.CriterionCodec;
import moddedmite.rustedironcore.api.advancement.SimpleCriterionTrigger;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.events.PlayerLoggedInEvent;
import moddedmite.rustedironcore.api.event.listener.IPlayerEventListener;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.ResourceLocation;
import net.minecraft.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

public final class MATEAdvancements {
    private static final Map<String, Item> ITEMS = new HashMap<>();
    private static final ResourceLocation ASSEMBLER = industry("assembler");
    private static final ResourceLocation POWERED = industry("powered");
    private static final ResourceLocation OIL_PRESS = industry("oil_press");

    private static final SimpleCriterionTrigger<JsonObject> PRODUCTION =
            new SimpleCriterionTrigger<>(CriterionCodec.JSON);

    private static final SimpleCriterionTrigger<JsonObject> ACTIVITY =
            new SimpleCriterionTrigger<>(CriterionCodec.JSON);

    private static final SimpleCriterionTrigger<JsonObject> COMPLETED =
            new SimpleCriterionTrigger<>(CriterionCodec.JSON);

    private MATEAdvancements() {}

    private static ResourceLocation industry(String path) {
        return new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "industry/" + path);
    }

    // Glacier's legacy MinecraftRegistry does not populate the ID lookup used by RIC advancements.
    static <T extends Item> T index(String name, T item) {
        ITEMS.put(MachinesAreTooEasy.NAMESPACE + ":" + name, item);
        return item;
    }

    static void register() {
        Advancements.registerTrigger(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "production"), PRODUCTION);
        Advancements.registerTrigger(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "activity"), ACTIVITY);
        Advancements.registerTrigger(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "completed"), COMPLETED);
        Advancements.onCompleted((player, advancement) -> {
            if (MachinesAreTooEasy.NAMESPACE.equals(advancement.id().getResourceDomain())) {
                String path = advancement.id().getResourcePath();
                COMPLETED.trigger(player, condition -> path.equals(condition.get("source").getAsString()));
            }
        });
        Handlers.PlayerEvent.register(new IPlayerEventListener() {
            @Override
            public void onPlayerLoggedIn(PlayerLoggedInEvent event) {
                // Existing saves have source criteria but never received the new milestone events.
                var progress = Advancements.getProgress(event.player()).progress();
                COMPLETED.trigger(event.player(), condition -> {
                    var id = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, condition.get("source").getAsString());
                    var saved = progress.get(id.toString());
                    var source = Advancements.get(id);
                    return saved != null && source != null && saved.isDone(source);
                });
            }
        });
        Advancements.registerItemResolver(MachinesAreTooEasy.NAMESPACE, id -> {
            Item item = ITEMS.get(id);
            return item == null ? null : new ItemStack(item);
        });
    }

    public static void inspectProduction(ServerPlayer player, ResourceLocation structure,
                                         BiPredicate<String, Integer> completed) {
        PRODUCTION.trigger(player, condition -> condition.has("machine")
                && structure.getResourcePath().equals(condition.get("machine").getAsString())
                && completed.test(condition.has("recipe") ? condition.get("recipe").getAsString() : "*",
                                  condition.has("batches") ? condition.get("batches").getAsInt() : 1));
    }

    public static void activity(ServerPlayer player, String event) {
        inspectActivities(player, event::equals);
    }

    public static void inspectActivities(ServerPlayer player, Predicate<String> recorded) {
        ACTIVITY.trigger(player, condition -> condition.has("event") && recorded.test(condition.get("event").getAsString()));
    }

    public static void logistics(ServerPlayer player, String action) {
        Advancements.award(player, new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "logistics/" + action), "action");
    }

    public static void onMachineOpened(ServerPlayer player, ResourceLocation structure, boolean powered) {
        if (AssemblerStructure.ID.equals(structure)) {
            Advancements.award(player, ASSEMBLER, "open");
            if (powered) Advancements.award(player, POWERED, "open");
        } else if (IndustrialMachine.OIL_PRESS.id.equals(structure)) {
            Advancements.award(player, OIL_PRESS, "open");
        }
    }
}
