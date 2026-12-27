"""Build a local unsigned APK, or run isolated JVM checks with --test."""
import argparse
import os
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parent
cli = argparse.ArgumentParser(description=__doc__)
cli.add_argument("--test", action="store_true", help="run host checks instead of packaging")
cli.add_argument("--json-jar", type=Path, help="org.json:json:20250517 for host tests only")
cli.add_argument("--android-jar", type=Path)
cli.add_argument("--build-tools", type=Path)
args = cli.parse_args()
sdk = Path(os.environ.get("ANDROID_HOME", "."))
android = (args.android_jar or sdk / "platforms/android-35/android.jar").resolve()
bt = (args.build_tools or sdk / "build-tools/35.0.0").resolve()
jdk = Path(os.environ.get("JAVA_HOME", ".")).resolve() / "bin"
ext = ".exe" if os.name == "nt" else ""
java, javac, jar = [jdk / (name + ext) for name in ("java", "javac", "jar")]
aapt, align = bt / ("aapt2" + ext), bt / ("zipalign" + ext)
src = ROOT / "app/src/top/dana/voice"


def run(*cmd):
    subprocess.run([str(x) for x in cmd], cwd=ROOT, check=True)


def cp(*paths):
    return os.pathsep.join(map(str, paths))


def compile_java(out, classpath, *sources):
    out.mkdir(exist_ok=True)
    run(javac, "-J-Duser.language=en", "-encoding", "UTF-8", "-cp", classpath, "-d", out, *sources)


def checks(tmp):
    if not args.json_jar or not args.json_jar.is_file():
        cli.error("--test requires --json-jar with org.json:json:20250517")
    core = "Costs Deep J Weather ServiceClock Pronounce Segment Speech Wake WordDecoder Family Planner VoiceGate"
    tests = ["ProtocolChecks", "FamilyChecks", "PlanChecks"]
    classes = tmp / "classes"
    path = cp(classes, args.json_jar.resolve(), "ort/classes.jar")
    compile_java(classes, path, *(src / (name + ".java") for name in core.split()),
                 *("tests/" + name + ".java" for name in tests))

    def test(name, classpath):
        run(java, "-Dfile.encoding=UTF-8", "-Djava.io.tmpdir=" + str(tmp),
            "-cp", classpath, "top.dana.voice." + name)

    for name in tests:
        test(name, path)
    for name, stubs, unit in [
        ("EngineChecks", sorted((ROOT / "tests/host").glob("*.java")), "Engine"),
        ("LayoutChecks", ["tests/host/Context.java", "tests/LayoutChecks.java"], "Vault"),
    ]:
        dest = tmp / name
        compile_java(dest, cp(path, android), *stubs, src / (unit + ".java"))
        test(name, cp(dest, path, android))


def package(tmp):
    for folder in ("classes", "gen", "dex"):
        (tmp / folder).mkdir()
    run(aapt, "compile", "--dir", "app/res", "-o", tmp / "compiled.zip")
    run(aapt, "link", "-o", tmp / "stage.apk", "-I", android, "--manifest",
        "app/AndroidManifest.xml", "--java", tmp / "gen", "-A", "app/assets",
        "--min-sdk-version", "26", "--target-sdk-version", "35", tmp / "compiled.zip")
    run(javac, "-J-Duser.language=en", "-encoding", "UTF-8", "-source", "8", "-target", "8", "-bootclasspath",
        cp(android, bt / "core-lambda-stubs.jar"), "-classpath", "ort/classes.jar",
        "-d", tmp / "classes", *sorted(src.glob("*.java")), *sorted((tmp / "gen").rglob("*.java")))
    run(jar, "cf", tmp / "app.jar", "-C", tmp / "classes", ".")
    run(java, "-cp", bt / "lib/d8.jar", "com.android.tools.r8.D8", "--release",
        "--lib", android, "--min-api", "26", "--output", tmp / "dex",
        tmp / "app.jar", "ort/classes.jar")
    run(sys.executable, "bundle.py", tmp)
    apk = tmp / "aligned.apk"
    run(align, "-P", "16", "4", tmp / "payload.apk", apk)
    run(align, "-c", "-P", "16", "4", apk)
    run(sys.executable, "tests/PackageChecks.py", apk)
    output = ROOT / "build/EGO-unsigned.apk"
    apk.replace(output)
    print("Unsigned APK:", output)


if __name__ == "__main__":
    for required in [java, javac, android] + ([] if args.test else [jar, aapt, align]):
        if not required.is_file():
            cli.error(f"Missing {required}. Check JAVA_HOME and ANDROID_HOME.")
    run(sys.executable, "../tools/assets.py", "--platform", "android")
    (ROOT / "build").mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=ROOT / "build") as folder:
        (checks if args.test else package)(Path(folder))
