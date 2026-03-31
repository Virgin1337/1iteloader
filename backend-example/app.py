from __future__ import annotations

import hashlib
import json
import os
from pathlib import Path

from fastapi import FastAPI, HTTPException
from fastapi.responses import FileResponse

BASE_DIR = Path(__file__).resolve().parent
ARTIFACTS_DIR = Path(os.getenv('LITELOADER_ARTIFACTS_DIR', BASE_DIR / 'artifacts')).resolve()
MANIFEST_PATH = ARTIFACTS_DIR / 'manifest.json'

app = FastAPI(title='1iteLoader Example Backend')


def load_manifest() -> dict:
    if not MANIFEST_PATH.is_file():
        raise HTTPException(status_code=404, detail=f'manifest not found: {MANIFEST_PATH}')
    return json.loads(MANIFEST_PATH.read_text(encoding='utf-8'))


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open('rb') as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b''):
            digest.update(chunk)
    return digest.hexdigest()


@app.get('/api/loader/manifest')
def loader_manifest() -> dict:
    manifest = load_manifest()
    payload_path = (ARTIFACTS_DIR / manifest['artifact']['path']).resolve()
    if not payload_path.is_file():
        raise HTTPException(status_code=404, detail=f'payload not found: {payload_path}')

    artifact = dict(manifest['artifact'])
    artifact['sha256'] = sha256_file(payload_path)

    dependencies = []
    for dependency in manifest.get('dependencies', []):
        dependency_path = (ARTIFACTS_DIR / dependency['path']).resolve()
        if not dependency_path.is_file():
            raise HTTPException(status_code=404, detail=f'dependency not found: {dependency_path}')
        hydrated = dict(dependency)
        hydrated['sha256'] = sha256_file(dependency_path)
        dependencies.append(hydrated)

    return {
        'version': manifest.get('version', 'dev'),
        'artifact': artifact,
        'dependencies': dependencies,
        'forceUpdate': bool(manifest.get('forceUpdate', False)),
    }


@app.get('/api/loader/artifact/{artifact_path:path}')
def loader_artifact(artifact_path: str) -> FileResponse:
    target = (ARTIFACTS_DIR / artifact_path).resolve()
    if not str(target).startswith(str(ARTIFACTS_DIR)):
        raise HTTPException(status_code=400, detail='invalid artifact path')
    if not target.is_file():
        raise HTTPException(status_code=404, detail=f'artifact not found: {target}')

    return FileResponse(target, media_type='application/java-archive', filename=target.name)
