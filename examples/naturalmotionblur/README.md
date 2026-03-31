# Natural Motion Blur Example

This example uses `naturalmotionblur-1.3.0+mc1.21.9.jar` as an input Fabric mod and shows the generated 1iteLoader payload output.

## Layout
- `input/`: original mod jar
- `source/`: source snapshot provided for the same mod
- `artifacts/`: generated payload, extracted nested jars, and backend manifest

## Rebuild Example
```bash
cd /Users/virgin/IdeaProjects/1iteLoader
./patcher/build/install/patcher/bin/patcher \
  --input ./examples/naturalmotionblur/input/naturalmotionblur-1.3.0+mc1.21.9.jar \
  --output-dir ./examples/naturalmotionblur/artifacts \
  --base-url http://127.0.0.1:8000/api/loader/artifact/examples/naturalmotionblur
```
