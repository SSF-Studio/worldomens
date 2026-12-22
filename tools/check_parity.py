import json
import re
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main"
PACKAGE = Path("java/dev/santiagosantofimio/worldomens")
RESOURCE = Path("resources")
LEGITIMATE_DIFFERENCES = {
    "1.16.5": {"advancement_directory": "advancements", "resource_format": "legacy_1_16"},
    "1.18.2": {"advancement_directory": "advancements", "resource_format": "legacy_1_18"},
    "1.20.1": {"advancement_directory": "advancements", "resource_format": "legacy_1_20"},
    "1.21.1": {"advancement_directory": "advancement", "resource_format": "legacy_1_21"},
}
LANGUAGES = (
    Path("worldomens/lang/en_us.json"),
    Path("worldomens/lang/es_es.json"),
    Path("assets/worldomens/lang/en_us.json"),
    Path("assets/worldomens/lang/es_es.json"),
)


def files_under(base, extension):
    return {path.relative_to(base) for path in base.rglob(f"*.{extension}")}


def registered_events(source):
    return set(re.findall(r"EventRegistry\s*\.\s*register\s*\(\s*new\s+(\w+)\s*\(", source))


def registered_creatures(source):
    calls = re.findall(r"Creature\s*\.\s*registerKinds\s*\((.*?)\)\s*;", source, re.DOTALL)
    return {name for call in calls for name in re.findall(r"\b(\w+)\s*\.\s*KIND\b", call)}


def registered_items(source):
    return set(re.findall(r"\bregister\s*\(\s*new\s+EventItem\s*\(\s*\"([^\"]+)\"", source))


def json_keys(path):
    return set(json.loads(path.read_text(encoding="utf-8")))


def inspect_version(version, reference):
    differences = LEGITIMATE_DIFFERENCES.get(version.name, {})
    source = version / "common/src/main"
    gaps = []
    for folder in ("event/impl", "mob"):
        relative = PACKAGE / folder
        for file in sorted(files_under(reference / relative, "java")):
            if not (source / relative / file).is_file():
                gaps.append(f"{version.name}: falta {relative / file}")

    mod_file = PACKAGE / "WorldOmensMod.java"
    if not (source / mod_file).is_file():
        gaps.append(f"{version.name}: falta {mod_file}")
    else:
        original = (reference / mod_file).read_text(encoding="utf-8")
        ported = (source / mod_file).read_text(encoding="utf-8")
        for name in sorted(registered_events(original) - registered_events(ported)):
            gaps.append(f"{version.name}: falta EventRegistry.register({name})")
        for name in sorted(registered_creatures(original) - registered_creatures(ported)):
            gaps.append(f"{version.name}: falta Creature.registerKinds({name}.KIND)")

    items_file = PACKAGE / "item/EventItems.java"
    if not (source / items_file).is_file():
        gaps.append(f"{version.name}: falta {items_file}")
    else:
        original = (reference / items_file).read_text(encoding="utf-8")
        ported = (source / items_file).read_text(encoding="utf-8")
        for name in sorted(registered_items(original) - registered_items(ported)):
            gaps.append(f"{version.name}: falta EventItems {name}")

    original_advancements = reference / RESOURCE / "data/worldomens/advancement"
    advancement_directory = differences.get("advancement_directory", "advancement")
    ported_advancements = source / RESOURCE / "data/worldomens" / advancement_directory
    for file in sorted(files_under(original_advancements, "json")):
        if not (ported_advancements / file).is_file():
            gaps.append(f"{version.name}: falta logro {file} en {advancement_directory}")

    for folder, extension in (("models", "json"), ("textures", "png")):
        relative = RESOURCE / "assets/worldomens" / folder
        for file in sorted(files_under(reference / relative, extension)):
            if "resource_format" in differences and Path(file).stem.endswith("_spawn_egg"):
                continue
            if not (source / relative / file).is_file():
                gaps.append(f"{version.name}: falta {relative / file}")

    for file in LANGUAGES:
        original = reference / RESOURCE / file
        ported = source / RESOURCE / file
        if not ported.is_file():
            gaps.append(f"{version.name}: falta {RESOURCE / file}")
            continue
        try:
            missing = json_keys(original) - json_keys(ported)
        except (OSError, ValueError) as error:
            gaps.append(f"{version.name}: JSON inválido en {RESOURCE / file}: {error}")
            continue
        for key in sorted(missing):
            gaps.append(f"{version.name}: falta clave {key} en {RESOURCE / file}")
    return gaps


def main():
    versions = sorted(path for path in (ROOT / "versions").iterdir() if (path / "common").is_dir())
    if len(sys.argv) > 1:
        requested = set(sys.argv[1:])
        unknown = requested - {path.name for path in versions}
        for name in sorted(unknown):
            print(f"versión desconocida: {name}")
        if unknown:
            return 1
        versions = [path for path in versions if path.name in requested]
    gaps = [gap for version in versions for gap in inspect_version(version, SOURCE)]
    for gap in gaps:
        print(gap)
    if gaps:
        return 1
    print(f"Paridad correcta: {len(versions)} versiones")
    return 0


if __name__ == "__main__":
    sys.exit(main())
