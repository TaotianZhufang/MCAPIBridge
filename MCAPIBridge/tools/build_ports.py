#!/usr/bin/env python3
"""Build selected MCAPIBridge targets and verify installable JARs. Requires Python 3.9+."""
import argparse
from email.parser import BytesHeaderParser
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
VERSIONS = json.loads((ROOT / "other-versions/versions.json").read_text(encoding="utf-8"))
RELEASE = re.search(r"(?m)^bridgeVersion=(\S+)", (ROOT / "gradle.properties").read_text(encoding="utf-8"))[1]
TARGETS = [f"{loader}-{mc}" for mc, info in VERSIONS.items()
           for loader in ("forge", "fabric") if info.get(loader)]
PACKAGE = "org/taskchou/mcapibridge/"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def mod_version(mc):
    return f"{mc}-{RELEASE}"


def jar_name(target):
    loader, mc = target.split("-", 1)
    base = f"mcapibridge-{loader}"
    return f"{base}-{mod_version(mc)}.jar"


def verify(target):
    loader, mc = target.split("-", 1)
    spec = VERSIONS[mc]
    game = tuple(map(int, mc.split(".")))
    version = mod_version(mc)
    artifact = ROOT / "build" / target / "libs" / jar_name(target)
    with zipfile.ZipFile(artifact) as jar:
        names = set(jar.namelist())
        require(len(names) == len(jar.namelist()), "duplicate entries in archive")
        require(jar.testzip() is None, "damaged archive")
        manifest = BytesHeaderParser().parsebytes(jar.read("META-INF/MANIFEST.MF"))
        require(manifest.get_all("Implementation-Version") == [version], "bad JAR manifest version")
        require("LICENSE" in names, "missing license")
        require(not any(n.startswith(("net/minecraft/", "net/minecraftforge/", "net/fabricmc/",
                                      "com/mojang/", "org/lwjgl/")) for n in names),
                "game or loader classes bundled")
        for n in names:
            if n.endswith(".class"):
                require(int.from_bytes(jar.read(n)[6:8], "big") <= spec["java"] + 44, f"{n} exceeds target JVM")
                require(n.startswith(PACKAGE) and not n.endswith(("Smoke.class", "Trace.class",
                        "ProtocolTest.class", "AudioMixerTest.class", "PacketTest.class", "DeviceStateTest.class")), "foreign or test code bundled")
            if n.endswith((".json", ".mcmeta")):
                json.loads(jar.read(n).decode("utf-8"))
        for cls in ("BridgeServer", "client/VideoTextures", "client/VideoTexture", "client/VideoStats",
                    "client/TurboJpeg", "client/AudioOutput", "client/Playback", "block/DeviceEntity", "Network",
                    "protocol/AudioMixer", "protocol/BridgeSocket",
                    loader.title() + "Bridge", "client/" + loader.title() + "Client"):
            require(PACKAGE + cls + ".class" in names, f"missing {cls}")
        require(int.from_bytes(jar.read(PACKAGE + "BridgeServer.class")[6:8], "big") == spec["java"] + 44,
                "incorrect build JDK")
        expected = {}
        for locale in ("en_us", "zh_cn", "zh_hk", "zh_tw"):
            path = f"assets/mcapibridge/lang/{locale}.json"
            strings = json.loads(jar.read(path).decode("utf-8"))
            source = ROOT / "fabric-1.21.4/src/main/resources" / path
            require(strings == json.loads(source.read_text(encoding="utf-8")), f"stale translations for {locale}")
            for key in ("block.mcapibridge.screen", "block.mcapibridge.io", "mcapibridge.gui.title",
                        "mcapibridge.gui.io.title", "key.category.mcapibridge.macros",
                        "mcapibridge.msg.config.error.size",
                        "mcapibridge.options.offsetValue", "mcapibridge.options.volumeValue"):
                require(bool(strings.get(key)), f"missing {locale} label {key}")
            formats = {}
            for key, text in strings.items():
                require(text.strip() and "%" not in re.sub(r"%(?:%|s)", "", text), f"bad format {locale} {key}")
                formats[key] = (text.count("%s"), text.count("%%"))
            if expected:
                require(expected == formats, f"mismatched keys or placeholders in {locale}")
            else:
                expected = formats
        obsolete = (PACKAGE + "AudioEngine$", PACKAGE + "client/AudioOutput$")
        require(not any(n.startswith(obsolete) for n in names), "stale audio classes, rebuild from clean outputs")
        world = jar.read(PACKAGE + "WorldCommands.class")
        require((b"net/minecraft/class_" in world) == (loader == "fabric" and spec["java"] < 25),
                "incorrect intermediary mapping")
        require(bool(re.search(rb"m_[0-9]+_", world)) == (loader == "forge" and spec["java"] in (16, 17)),
                "incorrect SRG mapping")
        require(bool(re.search(rb"func_[0-9]+_", world)) == (loader == "forge" and spec["java"] == 8),
                "incorrect legacy SRG mapping")
        legacy_sync = game < (1, 18)
        state = PACKAGE + "Wire$State.class"
        require((state in names) == legacy_sync, "incorrect device synchronization path")
        if legacy_sync:
            require(b"Wire$State" in jar.read(PACKAGE + "block/DeviceEntity.class") and
                    b"Wire$State" in jar.read(PACKAGE + "client/ClientBridge.class"),
                    "missing legacy device delta handler")
        if loader == "forge":
            meta = jar.read("META-INF/mods.toml").decode("utf-8")
            for text in ('modId="mcapibridge"', f'version="{version}"', f'versionRange="[{mc}]"',
                         f'versionRange="[{spec["forge"]},)"'):
                require(text in meta, f"bad Forge metadata {text}")
            require("fabric.mod.json" not in names and "$" not in meta, "wrong Forge metadata")
            pack = json.loads(jar.read("pack.mcmeta"))["pack"]
            require(pack.get("max_format", pack.get("pack_format")) == spec["pack"], "wrong pack version")
        else:
            meta = json.loads(jar.read("fabric.mod.json"))
            require(meta["id"] == "mcapibridge" and meta["version"] == version, "bad Fabric metadata")
            deps = meta["depends"]
            require(deps["minecraft"] == mc and deps["java"] == ">=" + str(spec["java"]), "bad Fabric target")
            if spec["java"] == 8:
                require("fabric" not in deps and "fabric-api" not in deps, "unexpected Fabric API dependency")
                require("mcapibridge.classic.json" in meta["mixins"], "missing legacy mixin config")
                require("PackMixin" in json.loads(jar.read("mcapibridge.classic.json"))["mixins"],
                        "legacy Fabric without Fabric API must mount both resource and data packs")
                require(json.loads(jar.read("pack.mcmeta"))["pack"]["pack_format"] == spec["pack"],
                        "bad legacy pack format")
            else:
                api = "fabric" if game < (1, 18, 2) or (1, 19) <= game < (1, 19, 2) else "fabric-api"
                require(deps[api] == ">=" + spec["fabric"], "bad Fabric API dependency")
                if game < (1, 19, 2):
                    require("mcapibridge.chat.json" in meta["mixins"], "missing legacy chat mixin config")
                    require(b"method_12048" in jar.read(PACKAGE + "mixin/ChatMixin.class"),
                            "chat injection target was not remapped")
            for config in meta.get("mixins", []):
                mixins = json.loads(jar.read(config))
                for cls in mixins.get("mixins", []) + mixins.get("client", []):
                    require(mixins["package"].replace(".", "/") + "/" + cls + ".class" in names, f"missing {cls}")
            require("META-INF/mods.toml" not in names, "mixed loaders")
        texture = jar.read(PACKAGE + "client/VideoTexture.class")
        if game < (1, 21, 5):
            if loader == "forge":
                config = jar.read("META-INF/accesstransformer.cfg").decode().split()
                owner = "com.mojang.blaze3d.platform.NativeImage"
                field = "f_84964_" if spec["java"] in (16, 17) else "pixels"
                if spec["java"] == 8:
                    owner, field = "net.minecraft.client.renderer.texture.NativeImage", "field_195722_d"
                require(config[:3] == ["public", owner, field],
                        "bad texture access transformer")
            else:
                config = jar.read(meta["accessWidener"]).decode().split()
                require(config[2:5] == ["intermediary", "accessible", "field"], "bad access widener")
                field = config[6]
                require(config[5].encode() in texture and field.startswith("field_"), "bad native image owner")
            require(field.encode() in texture, "texture field mapping differs from runtime configuration")
        else:
            require("META-INF/accesstransformer.cfg" not in names and "mcapibridge.accesswidener" not in names,
                    "unnecessary native image access override")
        assets = "assets/mcapibridge/"
        for entry in names:
            if not entry.startswith(assets + "models/") or not entry.endswith(".json"):
                continue
            model = json.loads(jar.read(entry))
            for texture in model.get("textures", {}).values():
                if texture.startswith("mcapibridge:"):
                    resource = assets + "textures/" + texture.split(":", 1)[1] + ".png"
                    require(resource in names and jar.read(resource).startswith(b"\x89PNG\r\n\x1a\n"),
                            f"missing or invalid texture {resource}")
        suffix = "" if game >= (1, 21) else "s"
        for block in ("io", "screen"):
            item_dir = "items" if game >= (1, 21, 4) else "models/item"
            for path in (f"assets/mcapibridge/{item_dir}/{block}.json",
                         f"assets/mcapibridge/blockstates/{block}.json",
                         f"data/mcapibridge/loot_table{suffix}/blocks/{block}.json"):
                require(path in names, f"missing {path}")
            states = json.loads(jar.read(assets + f"blockstates/{block}.json"))["variants"]
            require(len(states) == (2 if block == "io" else 4), "missing block state")
            item = json.loads(jar.read(assets + f"{item_dir}/{block}.json"))
            item_model = item["model"]["model"] if game >= (1, 21, 4) else item["parent"]
            for model in [item_model] + [state["model"] for state in states.values()]:
                resource = assets + "models/" + model.split(":", 1)[-1] + ".json"
                require(resource in names, f"missing model {resource}")
            pool = json.loads(jar.read(f"data/mcapibridge/loot_table{suffix}/blocks/{block}.json"))["pools"][0]
            require(pool["entries"][0]["name"] == "mcapibridge:" + block, "incorrect block drop")
            if loader == "forge" and spec["java"] == 8:
                require(bool(pool.get("name")), "legacy Forge requires named loot pools")
            recipe = json.loads(jar.read(f"data/mcapibridge/recipe{suffix}/{block}.json"))
            if game < (1, 16) and block == "io":
                require(recipe["key"]["S"] == {"item": "minecraft:cobblestone"},
                        "stone_tool_materials does not exist before 1.16")
            result = "id" if game >= (1, 20, 5) else "item"
            require(recipe["result"][result] == "mcapibridge:" + block, "bad recipe")
            require(all(isinstance(value, str if game >= (1, 21, 2) else dict)
                        for value in recipe["key"].values()), "bad ingredient schema")
    return artifact


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("targets", nargs="*", help="Examples: forge-1.20.1 fabric-26.4.1")
    parser.add_argument("--all", action="store_true", help="Build the complete version matrix")
    parser.add_argument("--list", action="store_true", help="Print supported targets")
    parser.add_argument("--verify-only", action="store_true", help="Inspect already built artifacts")
    parser.add_argument("--output", type=Path, help="Copy verified JARs and checksums here")
    args = parser.parse_args()
    if args.list:
        print("\n".join(TARGETS))
        return 0
    targets = TARGETS if args.all else list(dict.fromkeys(args.targets))
    if not targets or (args.all and args.targets):
        parser.error("choose --all or specify one or more targets")
    if not set(targets).issubset(TARGETS):
        parser.error("unknown target, use --list")
    wrapper = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    failures = []
    selected = []
    for target in targets:
        print(f"\n[{target}]", flush=True)
        try:
            if not args.verify_only:
                # Each target uses the same Gradle task names but writes to different directories.
                # Keep incremental build history separate when two matrices run at the same time.
                cache = ROOT / ".gradle" / "other-versions" / target
                subprocess.run([str(wrapper), "--console=plain", "--project-cache-dir", str(cache),
                                f"-Ptarget={target}", "build"], cwd=ROOT, check=True)
            artifact = verify(target)
            selected.append((target.partition("-")[0], artifact))
            print(f"Verified {artifact.name}", flush=True)
        except (subprocess.CalledProcessError, OSError, KeyError, IndexError, TypeError, ValueError, zipfile.BadZipFile) as exc:
            print(f"{target} failed: {exc}", file=sys.stderr)
            failures.append(target)
    if failures:
        print("Failed:", *failures, file=sys.stderr)
        return 1
    if args.output:
        checksums = []
        for loader, artifact in selected:
            dest = args.output / loader / artifact.name
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(artifact, dest)
            checksums.append(f"{hashlib.sha256(dest.read_bytes()).hexdigest()}  {loader}/{artifact.name}\n")
        (args.output / "SHA256SUMS").write_text("".join(sorted(checksums)), encoding="utf-8")
    print(f"Verified {len(selected)} installable JARs.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
