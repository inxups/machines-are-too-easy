package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.machine.OilIntake;
import com.pixulse.machines.machine.energy.PowerUnit;
import com.pixulse.machines.machine.energy.VoltageInput;
import moddedmite.rustedironcore.api.multiblock.BlockView;
import com.pixulse.machines.register.IndustrialMachine;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.pipe.PipeFluidProvider;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import com.pixulse.machines.register.MATEAdvancements;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import com.pixulse.machines.register.IndustrialPart;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.ResourceLocation;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class AssemblerTile extends TileEntity implements MultiblockListener, ISidedInventory, RustedEnergyProvider, PipeFluidProvider {
    public static final int INPUT_SLOT_COUNT = 9;
    public static final int SLOT_INPUT_0 = 0;
    public static final int SLOT_INPUT_1 = 1;
    public static final int SLOT_INPUT_2 = 2;
    public static final int SLOT_INPUT_3 = 3;
    public static final int SLOT_INPUT_4 = 4;
    public static final int SLOT_INPUT_5 = 5;
    public static final int SLOT_INPUT_6 = 6;
    public static final int SLOT_INPUT_7 = 7;
    public static final int SLOT_INPUT_8 = 8;
    public static final int SLOT_INPUT_LAST = SLOT_INPUT_0 + INPUT_SLOT_COUNT - 1;
    public static final int SLOT_FLUID_IN = 9;
    public static final int SLOT_FLUID_OUT = 10;
    public static final int SLOT_OUTPUT = 11;
    public static final int INVENTORY_SIZE = 12;

    public static final int FLUID_CAPACITY = 4000;
    public static final int ENERGY_CAPACITY = 40_000;
    public static final int MAX_ENERGY_INPUT = 128;
    private static final int DEFAULT_PROGRESS_TOTAL = 200;
    private static final int SLOT_LAYOUT_3X3 = 2;
    private static final String INJECTING_SYNC_KEY = "InjectingFluidVisual";

    private static final int[] SLOTS_TOP = {
            SLOT_INPUT_0, SLOT_INPUT_1, SLOT_INPUT_2,
            SLOT_INPUT_3, SLOT_INPUT_4, SLOT_INPUT_5,
            SLOT_INPUT_6, SLOT_INPUT_7, SLOT_INPUT_8
    };
    private static final int[] SLOTS_SIDES = {
            SLOT_INPUT_0, SLOT_INPUT_1, SLOT_INPUT_2,
            SLOT_INPUT_3, SLOT_INPUT_4, SLOT_INPUT_5,
            SLOT_INPUT_6, SLOT_INPUT_7, SLOT_INPUT_8,
            SLOT_FLUID_IN
    };
    private static final int[] INDUSTRIAL_BOTTOM = {SLOT_FLUID_OUT, SLOT_OUTPUT, SLOT_OUTPUT + 1, SLOT_OUTPUT + 2};
    private static final int[] SLOTS_BOTTOM = {SLOT_FLUID_OUT, SLOT_OUTPUT};

    private ItemStack[] items = new ItemStack[INVENTORY_SIZE + 2];
    private FluidTank fluidTank;
    private ResourceLocation structureId;
    private Supplier<MultiblockPattern> pattern;
    private Supplier<Block> controller;
    private String machineName;
    private List<AssemblerRecipe> recipes;
    private SimpleRustedEnergyStorage energyBuffer =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_ENERGY_INPUT, 0, 0, this::markDirty);
    private final RustedEnergyStorage energyInput = new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_ENERGY_INPUT, 0) {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
                return 0;
            }
            int accepted = energyBuffer.receiveEnergy(maxReceive, simulate);
            if (!simulate && control != null) received += accepted;
            return accepted;
        }

        @Override
        public int getEnergyStored() {
            return formed ? energyBuffer.getEnergyStored() : 0;
        }
    };

    private MultiblockHandle<AssemblerTile> handle;
    private boolean requestedFormation;
    private boolean formed;
    private boolean running;
    private boolean injectingFluid;
    private boolean insufficientEnergy;
    private boolean blocked;

    private int progress;
    private int progressTotal = DEFAULT_PROGRESS_TOTAL;
    private int activeEnergyPerTick;
    private int retryTicks;
    private int clientShape;

    private IndustrialMachine machine;
    private InductionHeat furnace;
    ProcessControl control;
    private int received, sampleTicks;
    int inputRate;
    private int lastVisualHeat = -1;
    private MATEFluid lastVisualMelt;
    private static final int[] FURNACE_INPUT = {0, 1, 2};
    private static final int[] SMELTER_INPUT = {0, 1, 2, 3, 4, 5};
    private static final int[] SMELTER_SIDE = {0, 1, 2, 3, 4, 5, SLOT_FLUID_IN};
    private static final int[] FURNACE_OUTPUT = {SLOT_OUTPUT};

    public int inputCount() {
        if (induction()) return FURNACE_INPUT.length;
        return machine == IndustrialMachine.ALLOY_SMELTER ? SMELTER_INPUT.length : INPUT_SLOT_COUNT;
    }

    public boolean induction() { return furnace != null; }
    public InductionHeat furnace() { return furnace; }

    private String progressRecipe = "";

    public AssemblerTile(IndustrialMachine machine) {
        this();
        configure(machine);
    }

    private static final int[] NO_POWER_SLOTS = {};
    private static final int[] FREIGHT = java.util.stream.IntStream.range(0, 54).toArray();
    private FactoryControl factory;
    private Warehouse warehouse;
    StockLink order;
    int dockMode;
    private boolean coldOnline;
    public Warehouse warehouse() { return warehouse; }
    AssemblerRecipe selectedRecipe() { return locked.isEmpty() ? null : locked.get(0); }
    boolean pay(int cost) {
        if (cost == 0) return true;
        if (energyBuffer.extractEnergyInternal(cost,true) < cost) return false;
        return energyBuffer.extractEnergyInternal(cost,false) == cost;
    }
    public boolean hasStoredGoods() {
        return warehouse != null && warehouse.stock.total > 0
                || machine != null && machine.vessel() && !fluidTank.isEmpty();
    }
    private boolean overflowFeed;

    public void receivedOverflow() {
        if (machine == IndustrialMachine.FLARE_STACK) overflowFeed = true;
    }

    private long completed;
    private final ProductionLog production = new ProductionLog();
    private final ActivityLog activities = new ActivityLog(this);

    public void recordActivity(String event) { activities.record(event); }

    void inspectProduction(ServerPlayer viewer) {
        if (canUseGui(viewer)) MATEAdvancements.inspectProduction(viewer, structureId, production::matches);
    }

    private final int[] recent = new int[60];
    private int minuteCount, secondIndex;

    private void nextSecond() {
        secondIndex = (secondIndex + 1) % recent.length;
        minuteCount -= recent[secondIndex];
        recent[secondIndex] = 0;
    }

    long completed() { return completed; }
    String fault() {
        if (!formed) return "structure";
        if (cooling != null && cooling.alarm != 0) return "alarm" + cooling.alarm;
        if (blocked) return control != null && control.blockedPort != 0 ? "tank" : "blocked";
        if (insufficientEnergy) return "power";
        return !running && !locked.isEmpty() ? "feed" : null;
    }

    public int comparator() {
        if (!gridOnline()) return 0;
        return warehouse != null ? warehouse.signal : factory != null ? factory.signal() : grid != null ? grid.comparator() : 0;
    }

    private PowerUnit grid;
    CoolingLoop cooling;
    private RustedEnergyStorage supply = energyInput;
    private int turbineMode;

    public PowerUnit powerUnit() { return grid; }
    public boolean gridOnline() { return hasFormedPorts() && worldObj != null && !worldObj.isRemote; }
    /** A frame port only lives for the current multiblock registration. */
    public boolean ownsProcessFrame(BlockPos pos) {
        return machine != null && (grid == null || warehouse != null && warehouse.stock.capacity > 0) && gridOnline() && handle != null
                && handle.isRegistered() && handle.positions().contains(pos);
    }

    public RustedEnergyStorage partPower(int x, int y, int z, EnumFace side) {
        if (factory != null) return null;
        return grid == null || warehouse != null || machine == IndustrialMachine.CRYO_TANK ? getEnergyStorage(side) : gridOnline() ? grid.endpoint(x, y, z) : null;
    }

    private PowerUnit resistor() {
        if (worldObj == null) return null;
        for (var face : EnumFace.values()) {
            int x = face.getNeighborX(xCoord), y = face.getNeighborY(yCoord), z = face.getNeighborZ(zCoord);
            if (worldObj.blockExists(x, y, z) && worldObj.getBlockTileEntity(x, y, z) instanceof AssemblerTile other
                    && other.machine == IndustrialMachine.BRAKE_BOX && other.gridOnline()) return other.grid;
        }
        return null;
    }

    int turbineSetting() { return turbineMode + (resistor() != null ? 4 : 0); }

    private void configure(IndustrialMachine type) {
        matchCache = null;
        grid = type.electrical() ? new PowerUnit(this, type) : null;
        machine = type;
        warehouse = type.warehouse() ? new Warehouse(this,type) : null;
        if (type == IndustrialMachine.FREIGHT_SILO) items = new ItemStack[FREIGHT.length];
        factory = type == IndustrialMachine.FREIGHT_SILO || type == IndustrialMachine.DISPATCH_PANEL
                ? new FactoryControl(this, type == IndustrialMachine.FREIGHT_SILO) : null;
        cooling = type.waterCooled() ? new CoolingLoop(this, this::markDirty) : null;
        if (type == IndustrialMachine.GAS_TURBINE)
            energyBuffer = new SimpleRustedEnergyStorage(128000, 0, 1280, 0, this::markDirty);
        if (type == IndustrialMachine.HP_TURBINE || type == IndustrialMachine.DIESEL_ENGINE)
            energyBuffer = new SimpleRustedEnergyStorage(256000, 0, 1600, 0, this::markDirty);
        if (type.vessel()) fluidTank = new FluidTank(grid.capacity, this::markDirty);
        supply = type.supplyVoltage() > 32 ? new VoltageInput(energyInput, type.supplyVoltage()) : energyInput;
        energyBuffer.setMaxReceive(type.inputLimit());
        control = new ProcessControl(type);
        furnace = type == IndustrialMachine.INDUCTION_FURNACE ? new InductionHeat() : null;
        structureId = type.id;
        pattern = () -> type.pattern;
        controller = () -> type.controller;
        machineName = "industrial";
        recipes = type.recipes;
        if (type.generator()) {
            energyBuffer.setMaxReceive(0);
            energyBuffer.setMaxExtract(switch (type) {
                case GAS_TURBINE -> 1280;
                case HP_TURBINE, DIESEL_ENGINE -> 1600;
                default -> 512;
            });
        }
    }

    public boolean blocked() {
        return blocked;
    }

    public IndustrialMachine industrialMachine() { return machine; }

    public boolean industrial() {
        return machine != null;
    }

    public AssemblerTile() {
        this(AssemblerStructure.ID, AssemblerStructure::pattern, () -> MATEBlocks.assemblerController,
                "assembler", AssemblerRecipeRegistry.recipes(), null);
    }

    protected AssemblerTile(ResourceLocation structureId, Supplier<MultiblockPattern> pattern,
                             Supplier<Block> controller, String machineName, List<AssemblerRecipe> recipes,
                             MATEFluid acceptedFluid) {
        this.structureId = structureId;
        this.pattern = pattern;
        this.controller = controller;
        this.machineName = machineName;
        this.recipes = recipes;
        this.fluidTank = new FluidTank(FLUID_CAPACITY, this::markDirty, acceptedFluid);
    }

    protected boolean isKnownIngredient(ItemStack stack) {
        return AssemblerRecipeRegistry.isKnownIngredient(activeRecipes(), stack);
    }

    protected final boolean hasFormedPorts() {
        return formed && !isInvalid();
    }

    public void interact(EntityPlayer player) {
        if (!formed) {
            checkStructure(player);
        }
        if (formed && player instanceof ServerPlayer server && canUseGui(server)) {
            activities.inspect(server);
            if (cooling != null && cooling.connected()) MATEAdvancements.activity(server, "cooling");
            if (machine == IndustrialMachine.BULK_BIN && warehouse.stock.total > 0)
                MATEAdvancements.activity(server, "bulk_bin");
            var held = player.getHeldItemStack();
            if (held != null && held.getItem() == IndustrialPart.LINK_CARD.item) {
                StockLink.click(this,server,held);
                return;
            }
            if (warehouse != null && warehouse.install(server,held)) {
                MATEAdvancements.activity(server, "rack");
                return;
            }
            if (machine == IndustrialMachine.STOCK_SENSOR) {
                warehouse.link.monitor(held);
                StockLink.message(server,held == null ? "fill" : "monitor");
                return;
            }
            if ((machine == IndustrialMachine.FLUID_STATION || warehouse != null && warehouse.station())
                    && held != null && held.getItem() == MATEItems.pipeWrench) {
                int mode = warehouse == null ? (dockMode = (dockMode+1)%3) : (warehouse.mode = (warehouse.mode+1)%3);
                markDirty();
                server.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("mate.factory.rail."+mode));
                return;
            }
        }
        if (formed && player instanceof ServerPlayer server && factory != null) {
            factory.interact(server, player.getHeldItemStack() != null && player.getHeldItemStack().getItem() == MATEItems.pipeWrench);
            return;
        }
        if (formed && player instanceof ServerPlayer server && player.getHeldItemStack() != null
                && player.getHeldItemStack().getItem() == IndustrialPart.GRID_PROBE.item && grid == null) {
            if (completed > 0 && canUseGui(server)) MATEAdvancements.activity(server, "batch_probe");
            String state = fault();
            server.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate.factory." + (state == null ? running ? "running" : "idle" : state),
                    xCoord, yCoord, zCoord, completed, control == null ? 0 : control.blockedPort));
            server.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions("mate.factory.minute", minuteCount));
            return;
        }
        if (formed && control != null && control.adjustable() && player instanceof ServerPlayer server
                && player.getHeldItemStack() != null && player.getHeldItemStack().getItem() == MATEItems.pipeWrench) {
            if (!control.ventControl()) {
                progress = 0;
                progressRecipe = "";
                locked = List.of();
            }
            server.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(control.cycle()));
            markDirty();
            return;
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        if (grid != null) {
            MATENetwork.openPower(serverPlayer, this);
        } else {
            MATENetwork.openAssembler(serverPlayer, this);
            MATEAdvancements.onMachineOpened(serverPlayer, structureId, running || energyBuffer.getEnergyStored() > 0);
        }
        return true;
    }

    public boolean canUseGui(EntityPlayer player) {
        return formed && !isInvalid() && worldObj != null && player.worldObj == worldObj
                && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && getDistanceFrom(player.posX, player.posY, player.posZ) <= 64.0D
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    public RustedEnergyStorage energyBuffer() {
        return energyBuffer;
    }

    @Override
    public FluidTank getPipeTank(EnumFace side, boolean extract) {
        if (machine == IndustrialMachine.CRYO_TANK && !coldOnline) return null;
        return (grid != null && !machine.vessel()) || side == null || !hasFormedPorts() ? null : fluidTank;
    }

    public FluidTank fluidTank() {
        return fluidTank;
    }

    public int progress() {
        return progress;
    }

    public int progressTotal() {
        return progressTotal;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isInjectingFluid() {
        return injectingFluid;
    }

    public boolean isInsufficientEnergy() {
        return insufficientEnergy;
    }

    public int activeEnergyPerTick() {
        return activeEnergyPerTick;
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        if (face == null || !hasFormedPorts()) return null;
        if (factory != null) return null;
        if (warehouse != null) return warehouse.power > 0 || machine == IndustrialMachine.STOCK_CENTER ? supply : null;
        if (machine == IndustrialMachine.CRYO_TANK) return supply;
        if (grid != null) return grid.face(face);
        if (machine == IndustrialMachine.GAS_TURBINE
                && face == AssemblerStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)))
            return cooling.starter;
        return industrial() && machine.generator() ? energyBuffer : supply;
    }

    public static RustedEnergyStorage findFrameEnergyStorage(World world, int x, int y, int z, Block block,
                                                              int metadata, TileEntity tile, EnumFace side) {
        if (world.isRemote || side == null) {
            return null;
        }
        BlockPos controllerPos = AssemblerStructure.findFormedController(world, x, y, z);
        if (controllerPos == null) {
            return null;
        }
        if (world.getBlockTileEntity(controllerPos.x(), controllerPos.y(), controllerPos.z()) instanceof AssemblerTile owner
                && owner.formed && !owner.isInvalid()) {
            return owner.supply;
        }
        return null;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            int shape = metadata & (AssemblerStructure.FORMED | 3);
            if (clientShape != shape) {
                clientShape = shape;
                refreshClientModel();
            }
            return;
        }

        if (++sampleTicks == 20) {
            nextSecond();
            inputRate = received / 20;
            received = sampleTicks = 0;
        }
        if (!formed && (requestedFormation || grid != null && machine.compact()) && retryTicks-- <= 0) {
            retryTicks = 20;
            checkStructure(null);
        }

        if (!formed) {
            if (control != null && control.idle()) markDirty();
            if (induction()) {
                furnace.select(null);
                if (furnace.cool()) markDirty();
            }
            running = false;
            insufficientEnergy = false;
            activeEnergyPerTick = 0;
            if (!requestedFormation && progress != 0) {
                progress = 0;
                markDirty();
            }
            setVisualState(false, false);
            return;
        }

        if (grid != null) {
            if (factory != null) factory.tick();
            if (machine == IndustrialMachine.FLUID_STATION && dockMode != 0 && worldObj.getTotalWorldTime()%10 == 0)
                Freight.transfer(this,dockMode);
            if (machine == IndustrialMachine.CRYO_TANK) coldOnline = fluidTank.isEmpty() ? energyBuffer.getEnergyStored() >= 16 : pay(16);
            boolean active = warehouse != null ? warehouse.tick() : factory == null ? grid.tick() : factory.signal() > 0;
            if (running != active || (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & AssemblerStructure.FORMED) == 0) {
                running = active;
                setVisualState(active, false);
            }
            return;
        }
        processBatch();
    }

    // Stable recipe IDs are saved in chunks. Indices only travel inside a live menu.
    private List<AssemblerRecipe> locked = List.of();
    private int batches = 1;

    List<AssemblerRecipe> programs() { return recipes; }
    int program() { return locked.isEmpty() ? 0 : recipes.indexOf(locked.get(0)) + 1; }
    int batches() { return batches; }

    boolean configureFeed(int button) {
        if (button == AssemblerContainer.TURBINE && machine == IndustrialMachine.STEAM_TURBINE) {
            turbineMode = (turbineMode + 1) % 3;
            markDirty();
            return true;
        }
        if (button >= AssemblerContainer.STOCK && button < AssemblerContainer.STOCK + 3) {
            batches = 1 << (2 * (button - AssemblerContainer.STOCK));
        } else if (button >= 0 && button <= recipes.size()) {
            if (control != null) control.resetRecipeMode();
            locked = button == 0 ? List.of() : List.of(recipes.get(button - 1));
            if (!progressRecipe.isEmpty() && activeRecipes().stream().noneMatch(r -> r.id().equals(progressRecipe))) {
                progress = 0;
                progressRecipe = "";
            }
        } else return false;
        markDirty();
        return true;
    }

    // One stack per ingredient, regardless of arrival order. Reusable tooling only needs one set.
    public int pipeItemRoom(int slot, ItemStack stack) {
        if (locked.isEmpty()) return order==null ? Integer.MAX_VALUE : 0;
        if (slot < 0 || slot >= inputCount() || stack == null) return 0;
        var recipe = locked.get(0);
        for (var ingredient : recipe.itemInputs()) {
            if (!ingredient.matchesItem(stack)) continue;
            if (order!=null && !order.permit(selectedRecipe())) return 0;
            for (int i = 0; i < inputCount(); i++) {
                if (i != slot && ingredient.matchesItem(items[i])) return 0;
            }
            boolean tooling = recipe.conditions().volts() == 2048 &&
                    (stack.getItem() == IndustrialPart.POWER_MODULE.item || stack.getItem() == IndustrialPart.PRESSURE_DIE.item);
            return Math.max(0, ingredient.count() * (tooling ? 1 : batches)
                    - (items[slot] == null ? 0 : items[slot].stackSize));
        }
        return 0;
    }

    @Override
    public int pipeFluidRoom(MATEFluid fluid) {
        if (locked.isEmpty()) return PipeFluidProvider.super.pipeFluidRoom(fluid);
        var r = locked.get(0);
        return r.fluidInput() == fluid ? Math.max(0, r.fluidAmount() * batches - fluidTank.getAmount()) : 0;
    }

    public int secondaryRoom(FluidTank tank, MATEFluid fluid) {
        if (tank != port('S')) return Integer.MAX_VALUE;
        if (control != null && control.acceptsCoolant()) {
            return fluid == MATEFluid.LIQUID_NITROGEN ? Integer.MAX_VALUE : 0;
        }
        if (locked.isEmpty()) return acceptsFeed(tank, fluid) ? Integer.MAX_VALUE : 0;
        var feed = locked.get(0).secondary();
        return feed != null && feed.fluid() == fluid ? Math.max(0, feed.amount() * batches - tank.getAmount()) : 0;
    }

    private List<AssemblerRecipe> activeRecipes() {
        if (!locked.isEmpty()) return locked;
        return control == null ? recipes : control.recipes();
    }

    // Only the ingredient identity, subtype, count and the two feeds enter recipe matching.
    // Output space, source blocks, power and cooling are still checked on every tick.
    private MatchCache matchCache;

    private void processBatch() {
        boolean inventoryChanged = !induction() && processFluidSlots();
        boolean dirty = false;

        FluidTank second = port('S');
        if (matchCache == null) matchCache = new MatchCache(inputCount());
        var match = matchCache.find(activeRecipes(), items, fluidTank, second);

        if (induction()) furnace.select(match == null ? null : match.recipe().induction());
        boolean usesFluid = false;
        if (match != null && !match.recipe().id().equals(progressRecipe)) {
            progressRecipe = match.recipe().id();
            progress = 0;
        }
        if (control != null) {
            control.target = match == null ? AssemblerRecipe.Conditions.NONE : match.recipe().conditions();
            control.blockedPort = 0;
        }
        blocked = match != null && (!hasCapacity(match.recipe())
                || order != null && !order.permit(selectedRecipe()));
        if (cooling != null) {
            cooling.select(progressRecipe);
            int before = cooling.heat;
            if (!cooling.ready(match != null && !blocked)) blocked = true;
            if (before != cooling.heat) dirty = true;
        }
        if (match != null && !blocked) {
            AssemblerRecipe recipe = match.recipe();
            int nextTotal = recipe.durationTicks() * (induction() ? 4 : 1);
            if (progressTotal != nextTotal) {
                progressTotal = nextTotal;
                if (progress > progressTotal) {
                    progress = 0;
                }
                dirty = true;
            }
            boolean starting = control != null && control.starting();
            int cost = starting ? AssemblerRecipe.Conditions.STARTUP_RE_PER_TICK : recipe.energyPerTick();
            activeEnergyPerTick = cost;
            if (cost == 0 || energyBuffer.extractEnergyInternal(cost, true) >= cost) {
                if (cost > 0) {
                    energyBuffer.extractEnergyInternal(cost, false);
                }
                running = true;
                usesFluid = recipe.fluidAmount() > 0;
                insufficientEnergy = false;
                if (starting) {
                    if (control.advance(second)) activities.record("precool");
                }
                else progress += induction() ? furnace.advance() : 1;
                dirty = true;
                if (!starting && progress >= progressTotal) {
                    progress = 0;
                    if (recipe.sourceBelow() == null || pump(recipe.sourceBelow())) {
                        assemble(match);
                        if (order!=null) order.dispatched(recipe);
                        inventoryChanged = true;
                        completed++;
                        production.record(recipe.id());
                        if (cooling != null) cooling.completed();
                        if (machine == IndustrialMachine.FLARE_STACK && overflowFeed) {
                            activities.record("overflow");
                            overflowFeed = false;
                        }
                        recent[secondIndex]++;
                        minuteCount++;
                    }
                }
            } else {
                running = false;
                insufficientEnergy = true;
            }
        } else {
            running = false;
            insufficientEnergy = false;
            activeEnergyPerTick = 0;
            if (match == null && progress != 0) {
                progress = 0;
                dirty = true;
            }
        }

        if (cooling != null) {
            int idle = cooling.idle;
            cooling.advance(running);
            if (idle != cooling.idle) dirty = true;
        }
        if (induction() && !running && furnace.cool()) dirty = true;
        // Preserve conditions while a slow line is actively charging for the next work tick.
        if (control != null && !running && (!insufficientEnergy || inputRate == 0 && received == 0)
                && control.idle()) dirty = true;
        setVisualState(running, usesFluid);
        // Progress changes must survive saves but need no comparator or inventory notification.
        if (inventoryChanged) onInventoryChanged();
        else if (dirty) markDirty();
    }

    private boolean processFluidSlots() {
        ItemStack in = items[SLOT_FLUID_IN];
        if (in == null || in.stackSize <= 0) {
            return false;
        }
        MATEFluid bucketFluid = FluidBuckets.getFluid(in);
        if (bucketFluid != null) {
            if (!locked.isEmpty() && !acceptsPipeFluid(bucketFluid)) return false;
            if (fluidTank.fill(bucketFluid, FluidBuckets.BUCKET_VOLUME, true) < FluidBuckets.BUCKET_VOLUME) {
                return false;
            }
            ItemStack empty = FluidBuckets.drainBucket(in);
            if (empty == null || !canInsertIntoSlot(SLOT_FLUID_OUT, empty)) {
                return false;
            }
            fluidTank.fill(bucketFluid, FluidBuckets.BUCKET_VOLUME, false);
            consumeFluidInput(1);
            insertIntoSlot(SLOT_FLUID_OUT, empty);
            return true;
        }

        if (FluidBuckets.isEmptyBucket(in) && !fluidTank.isEmpty()
                && fluidTank.getAmount() >= FluidBuckets.BUCKET_VOLUME) {
            ItemStack filled = FluidBuckets.fillBucket(in, fluidTank.getFluid());
            if (filled == null || !canInsertIntoSlot(SLOT_FLUID_OUT, filled)) {
                return false;
            }
            fluidTank.drain(FluidBuckets.BUCKET_VOLUME, false);
            consumeFluidInput(1);
            insertIntoSlot(SLOT_FLUID_OUT, filled);
            return true;
        }
        return false;
    }

    private void consumeFluidInput(int amount) {
        if (items[SLOT_FLUID_IN] == null) {
            return;
        }
        items[SLOT_FLUID_IN].stackSize -= amount;
        if (items[SLOT_FLUID_IN].stackSize <= 0) {
            items[SLOT_FLUID_IN] = null;
        }
    }

    private void assemble(AssemblerRecipeRegistry.MatchResult match) {
        int[] consumeCounts = match.consumeCounts();
        for (int slot = SLOT_INPUT_0; slot < consumeCounts.length; slot++) {
            int consume = consumeCounts[slot];
            if (consume <= 0 || items[slot] == null) {
                continue;
            }
            if (match.recipe().conditions().volts() == 2048 && (items[slot].getItem() == IndustrialPart.POWER_MODULE.item
                    || items[slot].getItem() == IndustrialPart.PRESSURE_DIE.item)) continue;
            items[slot].stackSize -= consume;
            if (items[slot].stackSize <= 0) {
                items[slot] = null;
            }
        }
        AssemblerRecipe recipe = match.recipe();
        if (recipe.fluidInput() != null && recipe.fluidAmount() > 0) {
            fluidTank.drain(recipe.fluidInput(), recipe.fluidAmount(), false);
        }
        if (recipe.secondary() != null) port('S').drain(recipe.secondary().amount(), false);
        for (int i = 0; i < recipe.products().size(); i++) {
            insertIntoSlot(SLOT_OUTPUT + i, recipe.products().get(i).copy());
        }
        for (int i = 0; i < recipe.fluids().size(); i++) {
            var volume = recipe.fluids().get(i);
            port((char) ('1' + i)).fill(volume.fluid(), volume.amount(), false);
        }
        if (recipe.generatedEnergy() > 0) {
            int excess = recipe.generatedEnergy() - energyBuffer.receiveEnergyInternal(recipe.generatedEnergy(), false);
            if (excess > 0 && machine == IndustrialMachine.STEAM_TURBINE) {
                var brake = resistor();
                if (brake != null) {
                    brake.dissipate(excess);
                    activities.record("brake");
                }
            }
        }
    }

    private boolean pump(Block source) {
        var pos = OilIntake.find(BlockView.of(worldObj), new BlockPos(xCoord, yCoord - 1, zCoord), source.blockID);
        return pos != null && worldObj.setBlockToAir(pos.x(), pos.y(), pos.z());
    }

    // Check every coproduct again on the final tick, before consuming any inputs.
    private boolean hasCapacity(AssemblerRecipe recipe) {
        if (recipe.sourceBelow() != null && (yCoord < 1
                || worldObj.getBlock(xCoord, yCoord - 1, zCoord) != recipe.sourceBelow()
                || worldObj.getBlockMetadata(xCoord, yCoord - 1, zCoord) != 0)) return false;
        if (machine == IndustrialMachine.STEAM_TURBINE) {
            if (turbineMode == 2 && (worldObj == null || !worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord))) return false;
            // Keep steam in the inlet until both coproducts can be committed on the final tick.
            if (progress + 1 >= recipe.durationTicks()
                    && recipe.generatedEnergy() > energyBuffer.getMaxEnergyStored() - energyBuffer.getEnergyStored()
                    && (turbineMode != 1 || resistor() == null)) return false;
        } else if ((machine != IndustrialMachine.GAS_TURBINE || progress + 1 >= recipe.durationTicks())
                && recipe.generatedEnergy() > energyBuffer.getMaxEnergyStored() - energyBuffer.getEnergyStored()) return false;
        for (int i = 0; i < recipe.products().size(); i++) {
            if (!canInsertIntoSlot(SLOT_OUTPUT + i, recipe.products().get(i))) return false;
        }
        for (int i = 0; i < recipe.fluids().size(); i++) {
            FluidTank tank = port((char) ('1' + i));
            var volume = recipe.fluids().get(i);
            if (tank != null && tank.fill(volume.fluid(), volume.amount(), true) == volume.amount()) continue;
            if (tank != null && control != null && control.canVent(i + 1, recipe)
                    && (tank.isEmpty() || tank.getFluid() == volume.fluid())) continue;
            if (control != null) control.blockedPort = i + 1;
            return false;
        }
        return true;
    }

    private FluidTank port(char symbol) {
        if (machine == null || machine.port(symbol) == null || !hasFormedPorts()) return null;
        var rotation = AssemblerStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        var delta = rotation.rotate(machine.port(symbol));
        int x = xCoord + delta.x(), y = yCoord + delta.y(), z = zCoord + delta.z();
        if (!worldObj.blockExists(x, y, z) || !(worldObj.getBlockTileEntity(x, y, z) instanceof FluidTankTile tank)
                || tank.isInvalid()) return null;
        return tank.tank();
    }

    public boolean productTank(FluidTank tank) {
        if (machine == null) return false;
        for (char c = '1'; c <= '5'; c++) if (port(c) == tank) return true;
        return false;
    }

    public boolean acceptsFeed(FluidTank tank, MATEFluid fluid) {
        if (tank != port('S')) return true;
        if (control != null && control.acceptsCoolant()) return fluid == MATEFluid.LIQUID_NITROGEN;
        return activeRecipes().stream().anyMatch(r -> r.secondary() != null && r.secondary().fluid() == fluid);
    }

    @Override
    public boolean acceptsPipeFluid(MATEFluid fluid) {
        if (machine != null && machine.vessel()) {
            if (fluid == null) return false;
            boolean gas = switch (fluid) {
                case COKE_GAS, BLAST_GAS, LPG, BIOGAS, HYDROGEN, TAIL_GAS, NITROGEN, OXYGEN, COMPRESSED_AIR,
                        FLUE_GAS, CARBON_DIOXIDE, ARGON, CHLORINE, SYNGAS, CRACKED_GAS, STEAM, HP_STEAM,
                        EXHAUST_STEAM, ETHYLENE, PROPYLENE, BUTADIENE, SULFUR_DIOXIDE -> true;
                default -> false;
            };
            if (machine == IndustrialMachine.FLUID_STATION) return true;
            if (machine == IndustrialMachine.CRYO_TANK) return fluid == MATEFluid.LIQUID_AIR || fluid == MATEFluid.LIQUID_NITROGEN;
            return gas == (machine == IndustrialMachine.GAS_HOLDER || machine == IndustrialMachine.GAS_SPHERE);
        }
        return activeRecipes().stream().anyMatch(r -> r.fluidInput() == fluid);
    }

    private boolean canInsertIntoSlot(int slot, ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return false;
        }
        ItemStack existing = items[slot];
        if (existing == null) {
            return stack.stackSize <= getInventoryStackLimit() && stack.stackSize <= stack.getMaxStackSize();
        }
        if (existing.itemID != stack.itemID || existing.getItemSubtype() != stack.getItemSubtype()
                || !ItemStack.areItemStackTagsEqual(existing, stack)) {
            return false;
        }
        int combined = existing.stackSize + stack.stackSize;
        return combined <= getInventoryStackLimit() && combined <= existing.getMaxStackSize();
    }

    private void insertIntoSlot(int slot, ItemStack stack) {
        if (items[slot] == null) {
            items[slot] = stack;
        } else {
            items[slot].stackSize += stack.stackSize;
        }
    }

    private void checkStructure(EntityPlayer player) {
        var match = pattern.get().match(worldObj, xCoord, yCoord, zCoord,
                AssemblerStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)));
        if (!match.isSuccess()) {
            var failure = match.failure();
            if (!failure.unloadedChunk() || failure.worldPos().y() >= 256 || failure.worldPos().y() < 0) {
                disassemble();
            }
            if (player != null) {
                var pos = failure.worldPos();
                if (pos.y() < 0 || pos.y() >= 256) {
                    tell(player, "height_limit", pos.y());
                } else if (failure.unloadedChunk()) {
                    tell(player, "unloaded", pos.x(), pos.y(), pos.z());
                } else {
                    var message = ChatMessageComponent.createFromTranslationWithSubstitutions(
                            "mate." + machineName + ".mismatch", pos.x(), pos.y(), pos.z());
                    message.addKey("mate." + machineName + ".part." + failure.expected());
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendChatToPlayer(message);
                    }
                }
            }
            return;
        }

        for (BlockPos pos : match.positions()) {
            for (var other : MultiblockTracker.findAt(worldObj, pos)) {
                if (other.owner() != this) {
                    disassemble();
                    if (player != null) {
                        tell(player, "overlap");
                    }
                    return;
                }
            }
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, structureId, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        boolean newlyFormed = !formed;
        requestedFormation = true;
        formed = true;
        markDirty();
        setVisualState(running, injectingFluid);
        if (newlyFormed) {
            notifyNeighborCables(match.positions());
        }
        if (player != null) {
            tell(player, "formed");
        }
    }

    private void notifyNeighborCables(Set<BlockPos> positions) {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (BlockPos pos : positions) {
            worldObj.notifyBlocksOfNeighborChange(pos.x(), pos.y(), pos.z(),
                    worldObj.getBlockId(pos.x(), pos.y(), pos.z()));
        }
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldBlockId, int oldMeta, int newBlockId, int newMeta) {
        if (oldBlockId != newBlockId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & 3) != (newMeta & 3))) {
            formed = false;
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changedPositions) {
        if (requestedFormation && !formed && !isInvalid()) {
            checkStructure(null);
        }
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        formed = false;
        if (chunkX == xCoord >> 4 && chunkZ == zCoord >> 4) {
            untrack();
        } else {
            setVisualState(false, false);
        }
    }

    @Override
    public void invalidate() {
        if (worldObj != null && worldObj.isRemote) {
            refreshClientModel();
        }
        untrack();
        super.invalidate();
    }

    private void disassemble() {
        boolean wasFormed = formed;
        Set<BlockPos> oldPositions = handle != null ? handle.positions() : Set.of();
        requestedFormation = false;
        formed = false;
        running = false;
        insufficientEnergy = false;
        activeEnergyPerTick = 0;
        untrack();
        markDirty();
        setVisualState(false, false);
        if (wasFormed && !oldPositions.isEmpty()) {
            notifyNeighborCables(oldPositions);
        }
    }

    private void untrack() {
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void setVisualState(boolean isRunning, boolean isInjectingFluid) {
        if (worldObj == null || worldObj.getBlock(xCoord, yCoord, zCoord) != controller.get()) {
            return;
        }
        boolean injectionChanged = injectingFluid != isInjectingFluid;
        injectingFluid = isInjectingFluid;
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & 3) | (formed ? AssemblerStructure.FORMED : 0)
                | (isRunning ? AssemblerStructure.RUNNING : 0);
        boolean heatChanged = false;
        if (induction()) {
            int heat = furnace.percent();
            heatChanged = lastVisualHeat != heat || lastVisualMelt != furnace.melt();
            lastVisualHeat = heat;
            lastVisualMelt = furnace.melt();
        }
        if (old != next) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 2);
        } else if (injectionChanged || heatChanged) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    private void refreshClientModel() {
        int top = industrial() ? machine.height() : 2;
        int reach = industrial() ? machine.reach() : 2;
        worldObj.markBlockRangeForRenderUpdate(xCoord - reach, yCoord - 1, zCoord - reach,
                xCoord + reach, yCoord + top, zCoord + reach);
    }

    void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    private void tell(EntityPlayer player, String key, Object... args) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate." + machineName + "." + key, args));
        }
    }

    public void dropInventory() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        if (warehouse!=null) warehouse.dropModules();
        for (int i = 0; i < items.length; i++) {
            ItemStack stack = items[i];
            if (stack != null && stack.stackSize > 0) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D,
                        stack.copy()));
            }
            items[i] = null;
        }
    }

    @Override
    public int getSizeInventory() {
        return industrial() ? items.length : INVENTORY_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < getSizeInventory() ? items[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = getStackInSlot(slot);
        if (stack == null || amount <= 0) {
            return null;
        }
        if (stack.stackSize <= amount) {
            items[slot] = null;
            onInventoryChanged();
            return stack;
        }
        ItemStack split = stack.splitStack(amount);
        if (stack.stackSize <= 0) {
            items[slot] = null;
        }
        onInventoryChanged();
        return split;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = getStackInSlot(slot);
        items[slot] = null;
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getSizeInventory()) {
            return;
        }
        items[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
        onInventoryChanged();
    }

    @Override
    public String getUnlocalizedInvName() {
        return "container." + (industrial() ? machine.key : machineName);
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return canUseGui(player);
    }

    @Override
    public void openChest() {
    }

    @Override
    public void closeChest() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (warehouse != null) return false;
        if (machine == IndustrialMachine.FREIGHT_SILO) return formed && slot >= 0 && slot < items.length;
        if (induction()) return slot >= 0 && slot < 3 && isKnownIngredient(stack);
        if (slot == SLOT_OUTPUT || slot == SLOT_FLUID_OUT) {
            return false;
        }
        if (slot == SLOT_FLUID_IN) {
            return FluidBuckets.isEmptyBucket(stack) || (FluidBuckets.getFluid(stack) != null
                    && acceptsPipeFluid(FluidBuckets.getFluid(stack)));
        }
        return slot >= SLOT_INPUT_0 && slot < inputCount() && (!industrial() || isKnownIngredient(stack));
    }

    @Override
    public void destroyInventory() {
        Arrays.fill(items, null);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        if (machine == IndustrialMachine.FREIGHT_SILO && formed) return FREIGHT;
        if (grid != null) return NO_POWER_SLOTS;
        if (induction()) return side == 0 ? FURNACE_OUTPUT : FURNACE_INPUT;
        if (side == 0) return industrial() ? INDUSTRIAL_BOTTOM : SLOTS_BOTTOM;
        if (machine == IndustrialMachine.ALLOY_SMELTER) return side == 1 ? SMELTER_INPUT : SMELTER_SIDE;
        return side == 1 ? SLOTS_TOP : SLOTS_SIDES;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        if (!locked.isEmpty()) return pipeItemRoom(slot, stack) > 0 && isItemValidForSlot(slot, stack);
        // Keep one slot per metal so a continuous feed cannot crowd out the other ingredients.
        if (induction() && stack != null) {
            for (int other : FURNACE_INPUT) {
                if (other != slot && items[other] != null && items[other].getItem() == stack.getItem()) return false;
            }
        }
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        if (machine == IndustrialMachine.FREIGHT_SILO) return formed;
        return (slot >= SLOT_OUTPUT && slot < getSizeInventory()) || slot == SLOT_FLUID_OUT;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (industrial()) tag.setString("ProcessMachine", machine.name());
        if (control != null) control.save(tag);
        if (grid != null) grid.save(tag);
        if (factory != null) factory.save(tag);
        if (warehouse != null) warehouse.save(tag);
        if (order != null) order.save(tag);
        if (machine == IndustrialMachine.FLUID_STATION) tag.setInteger("DockMode",dockMode);
        tag.setLong("CompletedBatches", completed);
        production.save(tag);
        activities.save(tag);
        if (cooling != null) cooling.save(tag);
        if (machine == IndustrialMachine.STEAM_TURBINE) tag.setInteger("TurbineMode", turbineMode);
        if (!locked.isEmpty()) tag.setString("FeedRecipe", locked.get(0).id());
        tag.setInteger("FeedBatches", batches);
        if (induction()) furnace.save(tag);
        tag.setString("ProcessRecipe", progressRecipe);
        tag.setByte("SlotLayout", (byte) SLOT_LAYOUT_3X3);
        tag.setBoolean("FormationRequested", requestedFormation);
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) slot);
            items[slot].writeToNBT(entry);
            list.appendTag(entry);
        }
        tag.setTag("Items", list);
        tag.setInteger("Progress", progress);
        tag.setInteger("ProgressTotal", progressTotal);
        fluidTank.writeToNBT(tag);
        energyBuffer.writeToNBT(tag);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean(INJECTING_SYNC_KEY, injectingFluid);
        if (induction()) furnace.writeVisual(tag);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        if (tag.hasKey(INJECTING_SYNC_KEY)) {
            injectingFluid = tag.getBoolean(INJECTING_SYNC_KEY);
            if (induction()) furnace.readVisual(tag);
            return;
        }
        super.readFromNBT(tag);
        if (tag.hasKey("ProcessMachine")) {
            configure(IndustrialMachine.valueOf(tag.getString("ProcessMachine")));
        }
        if (control != null) control.load(tag);
        if (grid != null) grid.load(tag);
        if (factory != null) factory.load(tag);
        if (warehouse != null) warehouse.load(tag);
        else if (tag.hasKey("StockLink")) {
            order = new StockLink(this);
            order.load(tag);
        }
        if (machine == IndustrialMachine.FLUID_STATION) dockMode = Math.floorMod(tag.getInteger("DockMode"),3);
        completed = tag.getLong("CompletedBatches");
        production.load(tag, recipes);
        activities.load(tag);
        if (cooling != null) cooling.load(tag);
        turbineMode = Math.max(0, Math.min(2, tag.getInteger("TurbineMode")));
        String id = tag.getString("FeedRecipe");
        locked = id.isEmpty() ? List.of() : recipes.stream().filter(r -> r.id().equals(id)).limit(1).toList();
        batches = switch (tag.getInteger("FeedBatches")) { case 4 -> 4; case 16 -> 16; default -> 1; };
        if (induction()) furnace.load(tag);
        progressRecipe = tag.getString("ProcessRecipe");
        requestedFormation = tag.getBoolean("FormationRequested");
        Arrays.fill(items, null);
        boolean legacyLayout = tag.getByte("SlotLayout") < SLOT_LAYOUT_3X3;
        NBTTagList list = tag.getTagList("Items");
        for (int i = 0; i < list.tagCount(); i++) {
            if (!(list.tagAt(i) instanceof NBTTagCompound entry)) {
                continue;
            }
            int slot = entry.getByte("Slot") & 255;
            ItemStack loaded = ItemStack.loadItemStackFromNBT(entry);
            if (legacyLayout) {
                switch (slot) {
                    case 0, 1, 2, 3 -> items[slot] = loaded;
                    case 4 -> items[SLOT_FLUID_IN] = loaded;
                    case 5 -> items[SLOT_FLUID_OUT] = loaded;
                    case 6 -> items[SLOT_OUTPUT] = loaded;
                    default -> {
                    }
                }
            } else if (slot >= 0 && slot < getSizeInventory()) {
                items[slot] = loaded;
            }
        }
        progress = Math.max(0, tag.getInteger("Progress"));
        int loadedTotal = tag.getInteger("ProgressTotal");
        progressTotal = loadedTotal > 0 ? loadedTotal : DEFAULT_PROGRESS_TOTAL;
        fluidTank.readFromNBT(tag);
        energyBuffer.readFromNBT(tag);
    }
}
