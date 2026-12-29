"""Opens GlassTv, starts the virtual TV and puts your design on it."""
import runpy, sys
from pathlib import Path

sys.argv = ["GlassTv.pyw", "--show"]
runpy.run_path(str(Path(__file__).resolve().parent / "GlassTv.pyw"), run_name="__main__")
