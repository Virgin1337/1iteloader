# Zoomify Example

This example uses `zoomify-2.15.2+1.21.11.jar` as an input Fabric mod and shows the generated 1iteLoader payload output.

## Layout
- `input/`: original mod jar
- `source/`: source snapshot provided for the same mod
- `artifacts/`: generated payload, extracted nested jars, and backend manifest

## Rebuild Example
```bash
cd /Users/virgin/IdeaProjects/1iteLoader
./patcher/build/install/patcher/bin/patcher \
  --input ./examples/zoomify/input/zoomify-2.15.2+1.21.11.jar \
  --output-dir ./examples/zoomify/artifacts \
  --base-url http://127.0.0.1:8000/api/loader/artifact/examples/zoomify
```

## Serve With backend-example
Point the backend at `examples/zoomify/artifacts/manifest.json` or copy these files into another backend deployment.
