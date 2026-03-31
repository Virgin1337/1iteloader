# 1iteLoader

`1iteLoader` is a small open-source workflow for turning a Fabric client mod into a remote payload delivered by a lightweight Fabric loader.

## Modules
- `loader`: the Fabric loader mod you put in `mods/`
- `patcher`: CLI that converts an input Fabric mod jar into a remote payload package and backend artifacts
- `backend-example`: minimal FastAPI server that serves the payload manifest, payload jar, and dependency jars

## Current scope
- Supports Fabric `preLaunch`, `main`, and `client` entrypoints
- Extracts mixin configs from the source mod's `fabric.mod.json`
- Extracts nested jar dependencies and injects them on the target classpath like a remote fat jar
- Hides the loader from Mod Menu by marking it as a library

## Build
```bash
./gradlew :loader:build :patcher:installDist
```

## Patch a mod
```bash
./patcher/build/install/patcher/bin/patcher \
  --input /path/to/mod.jar \
  --output-dir ./backend-example/artifacts \
  --base-url http://127.0.0.1:8000/api/loader/artifact
```

This generates:
- `backend-example/artifacts/payload.jar`
- `backend-example/artifacts/libs/*.jar`
- `backend-example/artifacts/manifest.json`

## Example
- `examples/zoomify`: a complete example using `zoomify-2.15.2+1.21.11.jar`, including the original jar, source snapshot, generated payload, extracted dependency jars, and generated manifest
- `examples/naturalmotionblur`: a complete example using `naturalmotionblur-1.3.0+mc1.21.9.jar`, including the original jar, source snapshot, generated payload, and generated manifest

## Run backend
```bash
cd backend-example
python3 -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8000
```

## Loader manifest URL override
Default URL:
```text
http://127.0.0.1:8000/api/loader/manifest
```

Override with JVM property:
```text
-Dliteloader.manifestUrl=http://host:port/api/loader/manifest
```
