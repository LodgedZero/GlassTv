"""Loads GlassTv.pyw as a module without starting it. Shared by the other tools."""
import importlib.machinery, importlib.util
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP = ROOT / "GlassTv.pyw"


def load():
    loader = importlib.machinery.SourceFileLoader("glasstv", str(APP))
    spec = importlib.util.spec_from_loader("glasstv", loader)
    module = importlib.util.module_from_spec(spec)
    loader.exec_module(module)
    return module
