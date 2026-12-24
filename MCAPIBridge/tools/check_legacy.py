#!/usr/bin/env python3
"""Verify the original Yarn builds separately from installable ports. Run after ./gradlew build."""
from email.parser import BytesHeaderParser
import json
from zipfile import ZipFile

from build_ports import ROOT, VERSIONS, PACKAGE, mod_version, require


def verify(module):
    mc = module.name.removeprefix("fabric-")
    version = mod_version(mc)
    runtime = VERSIONS[mc]["java"]
    artifact = module / "build/libs" / f"mcapibridge-fabric-{version}-legacy.jar"
    with ZipFile(artifact) as archive:
        names = set(archive.namelist())
        require(len(names) == len(archive.namelist()) and archive.testzip() is None, "corrupt archive")
        manifest = BytesHeaderParser().parsebytes(archive.read("META-INF/MANIFEST.MF"))
        require(manifest.get_all("Implementation-Version") == [version], "manifest version")
        metadata = json.loads(archive.read("fabric.mod.json"))
        require(metadata["id"] == "mcapibridge" and metadata["version"] == version, "Fabric metadata")
        require(metadata["depends"]["minecraft"] == mc, "wrong game version")
        require(metadata["depends"]["java"] == f">={runtime}", "wrong runtime")
        require("LICENSE" in names, "missing license")
        for side, classes in metadata["entrypoints"].items():
            for clazz in classes:
                require(clazz.replace(".", "/") + ".class" in names, f"missing entrypoint {side} {clazz}")
        for entry in metadata["mixins"]:
            name = entry if isinstance(entry, str) else entry["config"]
            mixins = json.loads(archive.read(name))
            require(mixins["compatibilityLevel"] == f"JAVA_{runtime}", f"{name} Java compatibility")
        for name in names:
            if name.endswith(".class"):
                data = archive.read(name)
                require(name.startswith(PACKAGE) and not name.endswith("Test.class"), f"unexpected class {name}")
                require(int.from_bytes(data[6:8], "big") <= runtime + 44, f"{name} exceeds Java {runtime}")
        for name in ("BridgeSocket", "AudioMixer", "Request", "CommandInput"):
            require(PACKAGE + "protocol/" + name + ".class" in names, f"missing {name}")
        for name in ("Playback", "LegacyTextures", "ModConfig"):
            require(PACKAGE + "client/" + name + ".class" in names, f"missing {name}")
        for locale in ("en_us", "zh_cn", "zh_hk", "zh_tw"):
            name = "assets/mcapibridge/lang/" + locale + ".json"
            source = (ROOT / "fabric-1.21.4/src/main/resources" / name).read_text(encoding="utf-8-sig")
            require(json.loads(archive.read(name)) == json.loads(source), f"stale language {locale}")
    return artifact


if __name__ == "__main__":
    modules = sorted(p for p in ROOT.glob("fabric-*") if (p / "build.gradle").is_file())
    require(bool(modules), "No legacy modules found")
    for module in modules:
        print("Verified", verify(module).name)
    print(f"Verified {len(modules)} original Yarn builds.")
