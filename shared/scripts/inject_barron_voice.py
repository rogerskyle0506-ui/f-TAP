#!/usr/bin/env python3
"""
THE F-TAP — OFFLINE BARRON VOICE PACK BUILDER & INJECTOR
Builds a standalone `orange-barron-voice.ftapvoice` pack (100% offline) from any Piper VITS
`.onnx` + `.onnx.json` model (or `.zip` / `.tar.bz2` / folder), automatically generating
`tokens.txt` and injecting required sherpa-onnx VITS metadata into the `.onnx` file when
`onnx` is installed. Can also inject directly into `android/app/src/main/assets/voices/orange_barron/`.
"""

import argparse
import json
import shutil
import tarfile
import tempfile
import zipfile
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
ANDROID_BARRON_ASSETS = REPO_ROOT / "android" / "app" / "src" / "main" / "assets" / "voices" / "orange_barron"


def generate_tokens_txt(piper_json_path: Path, out_tokens: Path) -> bool:
    data = json.loads(piper_json_path.read_text(encoding="utf-8"))
    pmap = data.get("phoneme_id_map") or {}
    if not pmap:
        return False
    rows = []
    for sym, ids in pmap.items():
        if not ids or sym in ("\n", "\r"):
            continue
        rows.append((int(ids[0]), sym))
    rows.sort(key=lambda x: x[0])
    out_tokens.write_text("\n".join(f"{sym} {idx}" for idx, sym in rows) + "\n", encoding="utf-8")
    return True


def add_piper_metadata_to_onnx(onnx_path: Path, piper_json_path: Path):
    """Injects sherpa-onnx required VITS metadata tags into raw Piper `.onnx` files if `onnx` package is present."""
    try:
        import onnx  # type: ignore
    except ImportError:
        print("  [note] Python 'onnx' package not installed; keeping existing ONNX metadata as-is.")
        return

    config = json.loads(piper_json_path.read_text(encoding="utf-8"))
    model = onnx.load(str(onnx_path))
    existing = {p.key for p in model.metadata_props}
    if "model_type" in existing and "comment" in existing:
        print("  -> ONNX already contains sherpa-onnx VITS metadata.")
        return

    audio_cfg = config.get("audio") or {}
    inf_cfg = config.get("inference") or {}
    espeak_cfg = config.get("espeak") or {}

    meta = {
        "model_type": "vits",
        "comment": "piper",
        "language": str(espeak_cfg.get("voice") or "en-us"),
        "voice": str(espeak_cfg.get("voice") or "en-us"),
        "has_espeak": "1",
        "n_speakers": str(config.get("num_speakers", 1)),
        "sample_rate": str(audio_cfg.get("sample_rate", 22050)),
        "noise_scale": str(inf_cfg.get("noise_scale", 0.667)),
        "length_scale": str(inf_cfg.get("length_scale", 1.0)),
        "noise_scale_w": str(inf_cfg.get("noise_w", 0.8)),
    }
    for k, v in meta.items():
        if k not in existing:
            prop = model.metadata_props.add()
            prop.key = k
            prop.value = v
    onnx.save(model, str(onnx_path))
    print(f"  -> Injected sherpa-onnx Piper metadata into {onnx_path.name}")


def unpack_source(src: Path, work_dir: Path):
    if src.is_dir():
        shutil.copytree(src, work_dir, dirs_exist_ok=True)
    elif src.suffix.lower() in (".zip", ".ftapvoice"):
        with zipfile.ZipFile(src, "r") as zf:
            zf.extractall(work_dir)
    elif src.name.lower().endswith((".tar.bz2", ".tar.gz", ".tgz", ".tar")):
        with tarfile.open(src, "r:*") as tf:
            tf.extractall(work_dir)
    elif src.suffix.lower() == ".onnx":
        shutil.copy2(src, work_dir / src.name)
        sibling_json = Path(str(src) + ".json")
        if sibling_json.exists():
            shutil.copy2(sibling_json, work_dir / sibling_json.name)
    else:
        raise ValueError(f"Unsupported voice source: {src}")


def maybe_quantize_int8(onnx_path: Path):
    """Optionally applies dynamic INT8 quantization (~3x smaller, ~2.5x faster on mobile CPUs)."""
    try:
        from onnxruntime.quantization import QuantType, quantize_dynamic  # type: ignore
    except ImportError:
        print("  [note] Install 'onnxruntime' to enable --quantize-int8 compression; keeping original FP32.")
        return
    q_path = onnx_path.with_name(onnx_path.stem + "_int8.onnx")
    quantize_dynamic(str(onnx_path), str(q_path), weight_type=QuantType.QUInt8, op_types_to_quantize=["MatMul", "Gemm"])
    if q_path.exists() and q_path.stat().st_size > 1024:
        q_path.replace(onnx_path)
        print(f"  -> Quantized {onnx_path.name} to INT8 ({onnx_path.stat().st_size / (1024 * 1024):.1f} MB)")


def build_pack(src: Path, out_pack: Path, voice_name: str, extra_json: Path | None, inject_apk: bool, quantize_int8: bool = False):
    with tempfile.TemporaryDirectory() as tmp:
        stage = Path(tmp) / "stage"
        stage.mkdir(parents=True)
        unpack_source(src, stage)
        if extra_json and extra_json.exists():
            shutil.copy2(extra_json, stage / extra_json.name)

        onnx_files = sorted(stage.rglob("*.onnx"))
        if not onnx_files:
            raise FileNotFoundError(f"No .onnx voice file found in {src}")
        onnx_file = onnx_files[0]
        model_root = onnx_file.parent

        # Prepare clean output bundle directory
        bundle = Path(tmp) / "bundle"
        bundle.mkdir(parents=True)
        dest_onnx = bundle / "barron.onnx"
        shutil.copy2(onnx_file, dest_onnx)

        # Copy voices.bin if Kitten/Kokoro multi-speaker pack
        voices_bins = list(model_root.glob("voices.bin"))
        if voices_bins:
            shutil.copy2(voices_bins[0], bundle / "voices.bin")

        # Locate or generate tokens.txt + inject Piper metadata
        json_files = sorted(model_root.glob("*.onnx.json")) or sorted(stage.rglob("*.onnx.json"))
        tokens_files = sorted(model_root.glob("tokens.txt")) or sorted(stage.rglob("tokens.txt"))

        if quantize_int8:
            maybe_quantize_int8(dest_onnx)

        if json_files:
            shutil.copy2(json_files[0], bundle / "barron.onnx.json")
            add_piper_metadata_to_onnx(dest_onnx, json_files[0])
            if not tokens_files:
                generate_tokens_txt(json_files[0], bundle / "tokens.txt")

        if tokens_files:
            shutil.copy2(tokens_files[0], bundle / "tokens.txt")

        if not (bundle / "tokens.txt").exists():
            raise FileNotFoundError("Could not find tokens.txt or Piper .onnx.json to generate tokens.txt")

        # Optional espeak-ng-data if provided (otherwise app automatically shares bundled espeak-ng-data!)
        espeak_dirs = [p for p in stage.rglob("espeak-ng-data") if p.is_dir()]
        if espeak_dirs:
            shutil.copytree(espeak_dirs[0], bundle / "espeak-ng-data", dirs_exist_ok=True)

        manifest = {
            "name": voice_name,
            "character": "orange_barron",
            "format": "ftap-offline-voice-v1",
            "model": "barron.onnx",
            "tokens": "tokens.txt",
        }
        (bundle / "voice_manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")

        out_pack.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(out_pack, "w", zipfile.ZIP_DEFLATED) as zf:
            for p in sorted(bundle.rglob("*")):
                if p.is_file():
                    zf.write(p, arcname=str(p.relative_to(bundle)))
        print(f"[inject_barron_voice] Built {out_pack} ({out_pack.stat().st_size / (1024 * 1024):.2f} MB)")

        if inject_apk:
            if ANDROID_BARRON_ASSETS.exists():
                shutil.rmtree(ANDROID_BARRON_ASSETS)
            shutil.copytree(bundle, ANDROID_BARRON_ASSETS)
            print(f"[inject_barron_voice] Injected directly into {ANDROID_BARRON_ASSETS}")


def main():
    ap = argparse.ArgumentParser(description="Package & inject a 100% offline Orange Barron voice pack (.ftapvoice)")
    ap.add_argument("--input", required=True, help="Path to Piper .onnx, .zip, .ftapvoice, .tar.bz2, or directory")
    ap.add_argument("--json", default="", help="Optional path to Piper .onnx.json config")
    ap.add_argument("--name", default="The Orange Barron Custom Voice", help="Display name inside f-TAP")
    ap.add_argument("--out", default="orange-barron-voice.ftapvoice", help="Output .ftapvoice pack filename")
    ap.add_argument("--inject-apk", action="store_true", help="Also inject into android/app/src/main/assets/voices/orange_barron/")
    ap.add_argument("--quantize-int8", action="store_true", help="Compress FP32 ONNX to INT8 (~3x smaller & faster on Android CPUs)")
    args = ap.parse_args()

    build_pack(
        src=Path(args.input),
        out_pack=Path(args.out),
        voice_name=args.name,
        extra_json=Path(args.json) if args.json else None,
        inject_apk=args.inject_apk,
        quantize_int8=args.quantize_int8,
    )


if __name__ == "__main__":
    main()
