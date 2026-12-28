"""Verify the release-history parser against Android's real org.json implementation."""
import os
from pathlib import Path
import subprocess
import tempfile

sdk = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
android = sdk / "platforms/android-36/android.jar"
d8 = sdk / "build-tools/36.0.0/d8"
model = Path("extensions/extension/src/main/java/app/template/extension/settings/UpdateHistory.java")
test = Path("extensions/extension/src/testHost/java/app/template/extension/settings/UpdateHistoryTest.java")
asset = Path("patches/src/main/resources/morphe/whats-new.json")
remote = f"/data/local/tmp/letterboxd-history-{os.getpid()}"
with tempfile.TemporaryDirectory() as temp:
    directory = Path(temp); classes = directory / "classes"; classes.mkdir()
    subprocess.run(["javac", "--release", "11", "-classpath", android, "-d", classes, model, test], check=True)
    jar = directory / "classes.jar"; dex = directory / "test.jar"
    subprocess.run(["jar", "--create", "--file", jar, "-C", classes, "."], check=True)
    subprocess.run([d8, "--lib", android, "--min-api", "26", "--output", dex, jar], check=True)
    try:
        subprocess.run(["adb", "push", dex, remote + ".jar"], check=True)
        subprocess.run(["adb", "push", asset, remote + ".json"], check=True)
        subprocess.run(["adb", "shell", "CLASSPATH=" + remote + ".jar", "app_process", "/system/bin",
                        "app.template.extension.settings.UpdateHistoryTest", remote + ".json"], check=True)
    finally:
        subprocess.run(["adb", "shell", "rm", "-f", remote + ".jar", remote + ".json"], check=False)
