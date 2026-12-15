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
    patch(cooling, 'final class CoolingLoop {', '''final class CoolingLoop {
    final FluidTank cold = new FluidTank(16000, null), hot = new FluidTank(16000, null);''')
    patch(cooling, 'var world = tile.getWorldObj();',
          'var world = tile.getWorldObj(); if(world == null) return depth == 1 ? cold : hot;')
    patch(tile, '    private PowerUnit grid;', '    private PowerUnit grid;\n' + (TEST / 'inventory.inc').read_text())
    patch(networks, '    private Network building;', '''    private Network building;
    public static void verifySchedule() {
        var queue = new ArrayDeque<Network>();
        for (int i = 0; i < 512; i++) queue.add(new Network(com.pixulse.machines.register.MATEBlocks.highVoltageBus));
        for (int tick = 0; tick < 200; tick++) {
            dispatch(queue, null, tick, queue.size());
            if (queue.size() != 512) throw new AssertionError("lost grid");
            for (var n : queue) if (n.nextTransferTick != tick + 1) throw new AssertionError("skipped tick");
        }
    }''')
    patch(registry, '        validate("foundry", FoundryTile.RECIPES);',
          '''        validate("foundry", FoundryTile.RECIPES);
        com.pixulse.machines.machine.assembler.AssemblerTile.verifyFactory();
        com.pixulse.machines.pipe.PipeNetworks.verifySchedule();
''' + (TEST / 'export.inc').read_text() + '''
        System.out.println("FACTORY_REGRESSION_OK");
        System.exit(0);''')
    log = temp / "client.log"
    with log.open('w') as stream:
        result = subprocess.run(['./gradlew', '--offline', 'runClient'], cwd=temp, stdout=stream,
                                stderr=subprocess.STDOUT, timeout=180)
    output = log.read_text(errors="replace")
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
