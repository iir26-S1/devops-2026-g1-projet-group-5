import os
from pathlib import Path

project_root = Path(__file__).resolve().parents[2]
os.environ.setdefault("REDIS_URL", "redis://localhost:6379/0")
os.environ.setdefault("CATALOG_PATH", str(project_root / "datasets" / "enriched_catalog.csv"))
os.environ.setdefault("MODEL_ONNX_PATH", str(project_root / "ml-service" / "model.onnx"))
