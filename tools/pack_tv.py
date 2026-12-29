"""Puts the TV app from tv/ into GlassTv.pyw.

    python tools/pack_tv.py           pack the source, then build and pack the finished app
    python tools/pack_tv.py --check   only check that GlassTv.pyw is up to date

GlassTv.pyw carries both the TV app's source (TV_SOURCE) and the finished app (TV_APK),
so people only ever download one file. Edit the files in tv/, then run this.
Building needs Android Studio, or the Android SDK and a JDK.
"""
import base64, hashlib, io, re, sys, zipfile
from gt import APP, ROOT, load

TV = ROOT / "tv"
SOURCE = re.compile(r'^TV_SOURCE = "([A-Za-z0-9+/=]+)"', re.M)
MADE_FOR = re.compile(r'^TV_APK_FOR = "([0-9a-f]{64})"', re.M)
READY = re.compile(r'^TV_APK = "([A-Za-z0-9+/=]+)"', re.M)


def on_disk():
    return {p.relative_to(TV).as_posix(): p.read_bytes().replace(b"\r\n", b"\n") for p in sorted(TV.rglob("*")) if p.is_file()}


def inside(text):
    with zipfile.ZipFile(io.BytesIO(base64.b64decode(SOURCE.search(text).group(1)))) as z:
        return {n: z.read(n).replace(b"\r\n", b"\n") for n in z.namelist() if not n.endswith("/")}


def fingerprint(text):
    return hashlib.sha256(SOURCE.search(text).group(1).encode()).hexdigest()


def write(text):
    APP.write_bytes(text.encode("utf-8"))


def main():
    text = APP.read_bytes().decode("utf-8")
    want, have = on_disk(), inside(text)
    changed = sorted(n for n in want.keys() | have.keys() if want.get(n) != have.get(n))
    fresh = MADE_FOR.search(text).group(1) == fingerprint(text)
    if not changed and fresh:
        print("GlassTv.pyw is up to date.")
        return 0
    if "--check" in sys.argv:
        print("Not packed yet: " + (", ".join(changed) or "the finished app") + "\nRun: python tools/pack_tv.py")
        return 1
    if changed:
        blob = io.BytesIO()
        with zipfile.ZipFile(blob, "w", zipfile.ZIP_DEFLATED) as z:
            for name, data in want.items():
                z.writestr(zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)), data, zipfile.ZIP_DEFLATED)
        text = SOURCE.sub(f'TV_SOURCE = "{base64.b64encode(blob.getvalue()).decode()}"', text, count=1)
        write(text)
        print("Packed the source: " + ", ".join(changed))
    app = load()
    try:
        apk = app.build_apk()
    except app.Oops as e:
        print(e)
        return 1
    if not apk:
        print("The source is packed, but the finished app couldn't be built. Install Android Studio and run this again.")
        return 1
    text = MADE_FOR.sub(f'TV_APK_FOR = "{fingerprint(text)}"', text, count=1)
    write(READY.sub(f'TV_APK = "{base64.b64encode(apk.read_bytes()).decode()}"', text, count=1))
    print("Packed the finished app.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
