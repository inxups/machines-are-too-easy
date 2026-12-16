"""Run against the MITE registry in a disposable build. Requires the project's Gradle/JDK and a display."""
from pathlib import Path
import tempfile
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[3]
TEST = Path(__file__).resolve().parent


def patch(path, before, after):
    source = path.read_text()
    if source.count(before) != 1:
        raise RuntimeError(f"Update test insertion point in {path.name}: {before}")
    path.write_text(source.replace(before, after))


def exercise(temp):
    for name in ['gradle', 'src/main', '.gradle/loom-cache']:
        if (ROOT / name).is_dir():
            shutil.copytree(ROOT / name, temp / name)
    for name in ['gradlew', 'build.gradle', 'settings.gradle', 'gradle.properties']:
        shutil.copy2(ROOT / name, temp)
    java = temp / 'src/main/java/com/pixulse/machines'
    tile = java / 'machine/assembler/AssemblerTile.java'
    cooling = tile.with_name('CoolingLoop.java')
    registry = java / 'register/IndustrialRecipes.java'
    networks = java / 'pipe/PipeNetworks.java'
    warehouse = tile.with_name("Warehouse.java")
    patch(warehouse, 'if (!tile.gridOnline() || stock.capacity', 'if (tile.getWorldObj()!=null && !tile.gridOnline() || stock.capacity')
    patch(warehouse, 'long period = tile.getWorldObj().getTotalWorldTime() / 10;', 'long period = tile.getWorldObj()==null ? 0 : tile.getWorldObj().getTotalWorldTime() / 10;')
    patch(cooling, 'final class CoolingLoop {', '''final class CoolingLoop {
    final FluidTank cold = new FluidTank(16000, null), hot = new FluidTank(16000, null);''')
    patch(cooling, 'var world = tile.getWorldObj();',
          'var world = tile.getWorldObj(); if(world == null) return depth == 1 ? cold : hot;')
    patch(tile, '    private PowerUnit grid;', '    private PowerUnit grid;\n' + (TEST / 'inventory.inc').read_text() + (TEST / 'storage.inc').read_text())
    patch(tile, '    private boolean formed;', '    private boolean formed;\n' + (TEST / 'ports.inc').read_text())
    patch(tile, '    private FluidTank port(char symbol) {', '''    private FluidTank port(char symbol) {
        if (worldObj == null && testPorts != null) return testPorts[symbol];''')
    patch(tile, '    public boolean ownsProcessFrame(BlockPos pos) {', '''    public boolean ownsProcessFrame(BlockPos pos) {
        if (worldObj == null) return formed && testFrames.contains(pos);''')
    transfer = java / 'pipe/PipeTransfer.java'
    patch(transfer, 'if (pos == null) return world.getBlockTileEntity', '''if (world == null && pos == null) return PipeNetworks.testTiles.get(port.pos);
        if (pos == null) return world.getBlockTileEntity''')
    patch(transfer, 'var owner = world.getBlockTileEntity', 'var owner = world == null ? PipeNetworks.testTiles.get(pos) : world.getBlockTileEntity')
    patch(networks, 'static boolean loaded(World world, BlockPos pos) {', '''static boolean loaded(World world, BlockPos pos) {
        if (world == null) return !pos.equals(unloaded);''')
    patch(networks, '    private Network building;', '    private Network building;\n' + (TEST / 'networks.inc').read_text())
    patch(networks, 'PipeTransfer.move(world, pipe, source, target, allowed)',
          'world == null ? simulate(source, target, allowed) : PipeTransfer.move(world, pipe, source, target, allowed)')
    gravity = java / 'machine/gravitic'
    patch(gravity / 'transmitter/GraviticTransmitterTile.java', '    private ItemStack cardSlot;', '''    private ItemStack cardSlot;
    public static void verifyIgnition() {
        for (int tier : new int[]{2, 3}) {
            var tx = new GraviticTransmitterTile();
            int cost = GraviticTier.ignitionCost(tier);
            tx.energy.receiveEnergyInternal(cost - 1, false);
            if (tx.payIgnition(cost) || tx.energy.getEnergyStored() != cost - 1) throw new AssertionError("brownout");
            tx.energy.receiveEnergyInternal(1, false);
            if (!tx.payIgnition(cost) || tx.energy.getEnergyStored() != 0) throw new AssertionError("ignition");
        }
    }''')
    patch(gravity / 'collapser/GraviticCollapserTile.java', '    private int progressEnergy;', '''    private int progressEnergy;
    public static void verifyInvestment() {
        for (int[] batch : new int[][]{{3932160, 120}, {3932160, 100}, {4718592, 120}}) {
            var well = new GraviticCollapserTile();
            well.energy.receiveEnergyInternal(17, false);
            if (!well.investEnergy(10000) || well.progressEnergy != 17 || well.investEnergy(10000))
                throw new AssertionError("underpowered");
            well.progressEnergy = 0;
            int rate = (batch[0] + batch[1] - 1) / batch[1];
            for (int i = 0; i < batch[1]; i++) {
                int request = Math.min(rate, batch[0] - well.progressEnergy);
                well.energy.receiveEnergyInternal(request, false);
                if (!well.investEnergy(request) || well.energy.getEnergyStored() != 0)
                    throw new AssertionError("undercharged");
            }
            if (well.progressEnergy != batch[0]) throw new AssertionError("wrong progress");
        }
    }''')
    patch(java / 'machine/basicalloyfurnace/BasicAlloyFurnaceTile.java',
          '    private AlloyRecipe activeRecipe;', '''    private AlloyRecipe activeRecipe;
    public static void verifyChange() {
        var furnace = new BasicAlloyFurnaceTile();
        var recipes = AlloyRecipeRegistry.recipes();
        var recipe = recipes.get(0);
        int slot = 0;
        for (var in : recipe.inputs())
            furnace.items[slot++] = new ItemStack(in.item(), in.count(), Math.max(0, in.subtype()));
        furnace.selectRecipe(recipe);
        furnace.cookTimeTotal = recipe.durationTicks();
        furnace.cookTime = 80;
        var tag = new NBTTagCompound();
        furnace.writeToNBT(tag);
        var copy = new BasicAlloyFurnaceTile();
        copy.readFromNBT(tag);
        if (copy.cookTime != 80) throw new AssertionError("lost heat progress");
        copy.selectRecipe(recipes.get(1));
        if (copy.cookTime != 0) throw new AssertionError("swapped recipe");
        tag.setString("AlloyRecipe", recipes.get(1).progressKey());
        furnace.readFromNBT(tag);
        if (furnace.cookTime != 0) throw new AssertionError("stale progress");
    }''')
    patch(registry, '        validate("foundry", FoundryTile.RECIPES);',
          '''        validate("foundry", FoundryTile.RECIPES);
        com.pixulse.machines.machine.assembler.AssemblerTile.verifyFactory();
        com.pixulse.machines.machine.assembler.AssemblerTile.verifyStorage();
        com.pixulse.machines.pipe.PipeNetworks.verifySchedule();
        com.pixulse.machines.machine.assembler.AssemblerTile.verifyPorts();
        com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterTile.verifyIgnition();
        com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile.verifyInvestment();
        com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile.verifyChange();
''' + (TEST / 'export.inc').read_text() + '''
        System.out.println("FACTORY_REGRESSION_OK");
        System.exit(0);''')
    log = temp / "client.log"
    with log.open('w') as stream:
        result = subprocess.run(['./gradlew', '--offline', 'runClient'], cwd=temp, stdout=stream,
                                stderr=subprocess.STDOUT, timeout=180)
    output = log.read_text(errors="replace")
    for line in output.splitlines():
        if 'STOCK_TEST_OK' in line:
            print('Warehouse, freight, reservations and NBT passed')
        if 'FRAME_ROUTES_OK' in line:
            print(line.split('FRAME_ROUTES_OK')[-1].strip(), 'rotated frame routes passed twice')
    if result.returncode or 'FACTORY_REGRESSION_OK' not in output:
        raise RuntimeError(output[-6000:])
    return (temp / 'run/recipes.tsv').read_text().splitlines()


def check_routes(lines):
    def names(raw):
        return {part.split('*')[0] for part in raw.split(',') if part}

    rows = []
    for line in lines:
        machine, recipe, raw, products, *_ = line.split('|')
        inputs = names(raw)
        if machine not in ('assembler', 'foundry', 'crusher'):
            inputs.add('tile.' + machine)
        if machine in ('gas_turbine', 'vacuum_furnace', 'arc_furnace'):
            inputs.add('mate.fluid.loop_water')
        if machine in ('salt_cell', 'vacuum_furnace', 'zone_refiner', 'circuit_fab'):
            inputs.add('tile.step_up')
        if machine == 'arc_furnace':
            inputs.add('tile.substation')
        rows.append((inputs, names(products), machine))

    # Non-industrial starting stock is explicit. A deleted recipe cannot turn its product into a raw material.
    base = set((TEST / 'starter.txt').read_text().split())

    def available(skip):
        known = base.copy()
        while True:
            size = len(known)
            for inputs, products, machine in rows:
                if machine != skip and inputs <= known:
                    known.update(products)
            if len(known) == size:
                return known

    target = set('tile.gravitic_collapser_controller tile.gravitic_pylon_controller tile.gravitic_casing '
                 'tile.gravitic_coil tile.gravitic_focal_pole tile.storage_array item.breaker_stack tile.high_voltage_bus'.split())
    missing = (target | set.union(*(row[1] for row in rows))) - available(None)
    if missing:
        raise AssertionError(f'Unreachable: {sorted(missing)}')
    for machine in ('pumpjack desalter coke_oven blast_furnace converter electrolyzer boiler steam_turbine condenser '
                    'gas_turbine heat_recovery cooling_tower gasifier vacuum_column olefin_column circuit_fab '
                    'precision_washer arc_furnace air_column vacuum_furnace').split():
        if target <= available(machine):
            raise AssertionError(f'Bypass: {machine}')
    print(f'{len(rows)} recipes passed, including required routes, storage, cooling, freight and grid scheduling')


if __name__ == '__main__':
    with tempfile.TemporaryDirectory(prefix='factory-regression-') as tmp:
        check_routes(exercise(Path(tmp)))
