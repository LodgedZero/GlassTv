"""Builds dist/GlassTv.exe, the single file people download. Run it on Windows:

    pip install pyinstaller
    python tools/build_exe.py
"""
import subprocess, sys
from gt import APP, ROOT

sys.exit(subprocess.call([
    sys.executable, "-m", "PyInstaller", "--noconfirm", "--clean", "--onefile", "--windowed",
    "--name", "GlassTv", "--icon", str(ROOT / "tools" / "glasstv.ico"),
    "--distpath", str(ROOT / "dist"), "--workpath", str(ROOT / "build"), "--specpath", str(ROOT / "build"), str(APP)]))
