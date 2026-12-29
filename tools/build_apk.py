"""Builds dist/GlassTvHome.apk with the same code GlassTv itself uses.

Needs the Android SDK (GLASSTV_SDK or ANDROID_HOME) and a JDK (GLASSTV_JDK or JAVA_HOME).
On Windows with Android Studio installed, both are found by themselves.
"""
import os, shutil, sys, tempfile
from gt import ROOT, load

os.environ.setdefault("GLASSTV_SDK", os.environ.get("ANDROID_HOME", ""))
os.environ.setdefault("GLASSTV_JDK", os.environ.get("JAVA_HOME", ""))
for k in ("GLASSTV_SDK", "GLASSTV_JDK"):
    if not os.environ[k]:
        del os.environ[k]

with tempfile.TemporaryDirectory() as tmp:
    os.environ["GLASSTV_DATA"] = tmp
    app = load()
    try:
        apk = app.build_apk()
    except app.Oops as e:
        sys.exit(str(e))
    if not apk:
        sys.exit("The Android SDK or a JDK wasn't found. See 'Change the TV app' in docs/TUTORIAL.md.")
    out = ROOT / "dist"
    out.mkdir(exist_ok=True)
    shutil.copyfile(apk, out / "GlassTvHome.apk")
    print(f"Built {out / 'GlassTvHome.apk'}")
