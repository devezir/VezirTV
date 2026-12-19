import os
import sys
import json
import re
import subprocess
import zipfile
import shutil
import glob
from datetime import datetime

base_dir = os.path.dirname(os.path.abspath(__file__))
tools_dir = r"C:\Users\Vezir\tools"
jdk_bin = r"C:\Users\Vezir\tools\jdk-21\bin"
sdk_root = r"C:\Users\Vezir\AppData\Local\Android\Sdk"

aapt2 = os.path.join(sdk_root, "build-tools", "35.0.0", "aapt2.exe")
android_jar = os.path.join(sdk_root, "platforms", "android-36", "android.jar")
r8_jar = os.path.join(tools_dir, "r8.jar")
bundletool_jar = os.path.join(tools_dir, "bundletool.jar")
signer_jar = os.path.join(tools_dir, "uber-apk-signer.jar")
javac = os.path.join(jdk_bin, "javac.exe")
java = os.path.join(jdk_bin, "java.exe")
jarsigner = os.path.join(jdk_bin, "jarsigner.exe")

version_file = os.path.join(base_dir, "version.json")
manifest_file = os.path.join(base_dir, "AndroidManifest.xml")
releases_dir = os.path.join(base_dir, "releases")
os.makedirs(releases_dir, exist_ok=True)

# 1. Version Management
with open(version_file, "r", encoding="utf-8") as f:
    ver_data = json.load(f)

cur_vc = ver_data.get("versionCode", 1)
cur_vn = ver_data.get("versionName", "1.0.0")
desc = "Build update"

if "--bump" in sys.argv:
    bump_idx = sys.argv.index("--bump")
    bump_type = sys.argv[bump_idx + 1] if len(sys.argv) > bump_idx + 1 else "patch"
    parts = [int(p) for p in cur_vn.split(".")]
    while len(parts) < 3:
        parts.append(0)
    if bump_type == "major":
        parts[0] += 1
        parts[1] = 0
        parts[2] = 0
    elif bump_type == "minor":
        parts[1] += 1
        parts[2] = 0
    else:
        parts[2] += 1
    cur_vn = f"{parts[0]}.{parts[1]}.{parts[2]}"
    cur_vc += 1
    if len(sys.argv) > bump_idx + 2 and not sys.argv[bump_idx + 2].startswith("--"):
        desc = sys.argv[bump_idx + 2]
    ver_data["versionCode"] = cur_vc
    ver_data["versionName"] = cur_vn
    ver_data.setdefault("history", []).append({
        "versionCode": cur_vc,
        "versionName": cur_vn,
        "date": datetime.now().strftime("%Y-%m-%d"),
        "description": desc
    })
    with open(version_file, "w", encoding="utf-8") as f:
        json.dump(ver_data, f, indent=2, ensure_ascii=False)
    print(f"[*] Version bumped to {cur_vn} (versionCode: {cur_vc})")

elif "--set" in sys.argv:
    idx = sys.argv.index("--set")
    cur_vn = sys.argv[idx + 1]
    cur_vc = int(sys.argv[idx + 2])
    if len(sys.argv) > idx + 3:
        desc = sys.argv[idx + 3]
    ver_data["versionCode"] = cur_vc
    ver_data["versionName"] = cur_vn
    ver_data.setdefault("history", []).append({
        "versionCode": cur_vc,
        "versionName": cur_vn,
        "date": datetime.now().strftime("%Y-%m-%d"),
        "description": desc
    })
    with open(version_file, "w", encoding="utf-8") as f:
        json.dump(ver_data, f, indent=2, ensure_ascii=False)
    print(f"[*] Version set to {cur_vn} (versionCode: {cur_vc})")

# 2. Sync AndroidManifest.xml
with open(manifest_file, "r", encoding="utf-8") as f:
    manifest_content = f.read()

manifest_content = re.sub(r'android:versionCode="\d+"', f'android:versionCode="{cur_vc}"', manifest_content)
manifest_content = re.sub(r'android:versionName="[^"]+"', f'android:versionName="{cur_vn}"', manifest_content)

with open(manifest_file, "w", encoding="utf-8") as f:
    f.write(manifest_content)
print(f"[*] AndroidManifest.xml synced: package=com.vezir.tv, versionCode={cur_vc}, versionName={cur_vn}, targetSdk=36")

os.chdir(base_dir)

# Load release keystore password
release_keystore = os.path.join(base_dir, "keystore", "saftv-release.jks")
ks_pass = os.environ.get("SAFTV_KS_PASS")
ks_pass_file = os.path.join(base_dir, "keystore", "keystore_pass.txt")
if not ks_pass and os.path.exists(ks_pass_file):
    try:
        with open(ks_pass_file, "r", encoding="utf-8") as pf:
            ks_pass = pf.read().strip()
    except Exception:
        pass

# 3. Compile Resources
print("\n[1/6] Compiling Android resources with AAPT2 (SDK 36)...")
res_zip = os.path.join(base_dir, "compiled_res.zip")
if os.path.exists(res_zip):
    os.remove(res_zip)

res = subprocess.run([aapt2, "compile", "--dir", "res", "-o", res_zip], capture_output=True, text=True, encoding="utf-8", errors="replace")
if res.returncode != 0:
    print("AAPT2 compile error:", res.stderr)
    sys.exit(1)
print("AAPT2 compile OK")

# 4. Link Resources (Binary APK) & Generate R.java
print("[2/6] Linking resources (binary format) and generating R.java...")
shutil.rmtree(os.path.join(base_dir, "gen"), ignore_errors=True)
base_apk = os.path.join(base_dir, "base.apk")
if os.path.exists(base_apk):
    os.remove(base_apk)

cmd_link = [
    aapt2, "link", res_zip,
    "-I", android_jar,
    "--manifest", "AndroidManifest.xml",
    "-o", base_apk,
    "--java", "gen",
    "--auto-add-overlay"
]
res = subprocess.run(cmd_link, capture_output=True, text=True, encoding="utf-8", errors="replace")
if res.returncode != 0:
    print("AAPT2 link error:", res.stderr)
    sys.exit(1)
print("AAPT2 link (APK) OK")

# 5. Compile Java
print("[3/6] Compiling Java code with javac (JDK 21 -> Java 8 bytecode)...")
obj_dir = os.path.join(base_dir, "obj")
shutil.rmtree(obj_dir, ignore_errors=True)
os.makedirs(obj_dir, exist_ok=True)

java_files = glob.glob("gen/**/*.java", recursive=True) + glob.glob("src/**/*.java", recursive=True)
cmd_javac = [
    javac,
    "-encoding", "UTF-8",
    "-source", "1.8",
    "-target", "1.8",
    "-cp", android_jar,
    "-d", obj_dir
] + java_files
res = subprocess.run(cmd_javac, capture_output=True, text=True, encoding="utf-8", errors="replace")
if res.returncode != 0:
    print("javac error:", res.stderr)
    print("stdout:", res.stdout)
    sys.exit(1)
print("javac OK")

# 6. Convert to DEX
print("[4/6] Converting classes to DEX with D8...")
bin_dir = os.path.join(base_dir, "bin")
shutil.rmtree(bin_dir, ignore_errors=True)
os.makedirs(bin_dir, exist_ok=True)

class_files = glob.glob("obj/**/*.class", recursive=True)
cmd_d8 = [
    java, "-cp", r8_jar,
    "com.android.tools.r8.D8",
    "--lib", android_jar,
    "--min-api", "21",
    "--output", bin_dir
] + class_files
res = subprocess.run(cmd_d8, capture_output=True, text=True, encoding="utf-8", errors="replace")
if res.returncode != 0:
    print("D8 error:", res.stderr)
    sys.exit(1)
print("D8 OK. Generated DEX files:", os.listdir(bin_dir))
dex_file = os.path.join(bin_dir, "classes.dex")

# 7. Package & Sign APKs (Legal + Local Full)
print("[5/6] Packaging APKs and signing with release keystore...")

def build_and_sign_apk(flavor_name, seed_json_path, root_apk_name, release_apk_name):
    flavor_unsigned = os.path.join(base_dir, f"base_{flavor_name}.apk")
    shutil.copy2(base_apk, flavor_unsigned)

    with zipfile.ZipFile(flavor_unsigned, "a") as z:
        z.write(dex_file, "classes.dex")
        if seed_json_path and os.path.exists(seed_json_path):
            z.write(seed_json_path, "assets/seed_channels.json")
            print(f"[*] [{flavor_name.upper()}] Seeded with {os.path.basename(seed_json_path)}")
        else:
            print(f"[*] [{flavor_name.upper()}] Clean build (0 seed channels)")

    out_dir = os.path.join(base_dir, f"out_{flavor_name}")
    shutil.rmtree(out_dir, ignore_errors=True)
    os.makedirs(out_dir, exist_ok=True)

    cmd_sign = [
        java, "-jar", signer_jar,
        "-a", flavor_unsigned,
        "-o", out_dir,
        "--allowResign"
    ]
    if os.path.exists(release_keystore) and ks_pass:
        cmd_sign += [
            "--ks", release_keystore,
            "--ksAlias", "saftv",
            "--ksPass", ks_pass,
            "--ksKeyPass", ks_pass
        ]
    res = subprocess.run(cmd_sign, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if res.returncode != 0:
        print(f"Signing error for {flavor_name}:", res.stderr)
        return None

    final_apks = glob.glob(os.path.join(out_dir, "*.apk"))
    if not final_apks:
        print(f"No APK generated for {flavor_name}")
        return None

    rel_apk_path = os.path.join(releases_dir, release_apk_name)
    shutil.copy2(final_apks[0], rel_apk_path)

    latest_apk_path = os.path.join(base_dir, root_apk_name)
    shutil.copy2(final_apks[0], latest_apk_path)

    if os.path.exists(flavor_unsigned):
        os.remove(flavor_unsigned)
    shutil.rmtree(out_dir, ignore_errors=True)

    return latest_apk_path, rel_apk_path, os.path.getsize(latest_apk_path)

results = {}

res_legal = build_and_sign_apk(
    flavor_name="legal",
    seed_json_path=None,
    root_apk_name="VezirTV.apk",
    release_apk_name=f"VezirTV_v{cur_vn}_vc{cur_vc}.apk"
)
if res_legal:
    results["PLAY STORE TEST APK (0 Kanal)"] = res_legal

master_seed = os.path.join(base_dir, "channels_master.json")
if os.path.exists(master_seed):
    res_full = build_and_sign_apk(
        flavor_name="full",
        seed_json_path=master_seed,
        root_apk_name="VezirTV_Full.apk",
        release_apk_name=f"VezirTV_Full_v{cur_vn}_vc{cur_vc}.apk"
    )
    if res_full:
        ch_count = 0
        try:
            with open(master_seed, "r", encoding="utf-8") as f:
                ch_count = len(json.load(f))
        except Exception:
            pass
        results[f"LOCAL FULL APK ({ch_count} Kanal - GitHub Disi)"] = res_full
else:
    print("[!] channels_master.json bulunamadi, yerel tohumlu APK atlandi.")

# 8. Build & Sign Google Play Store AAB (bundletool)
print("[6/6] Building & signing Google Play Store AAB (Android App Bundle)...")
aab_path = os.path.join(base_dir, "VezirTV.aab")
rel_aab_path = os.path.join(releases_dir, f"VezirTV_v{cur_vn}_vc{cur_vc}.aab")
proto_apk = os.path.join(base_dir, "base_proto.apk")
module_zip = os.path.join(base_dir, "base_module.zip")

for tmp in [proto_apk, module_zip, aab_path]:
    if os.path.exists(tmp):
        os.remove(tmp)

cmd_proto = [
    aapt2, "link", res_zip,
    "-I", android_jar,
    "--manifest", "AndroidManifest.xml",
    "-o", proto_apk,
    "--proto-format",
    "--auto-add-overlay"
]
res = subprocess.run(cmd_proto, capture_output=True, text=True, encoding="utf-8", errors="replace")
if res.returncode != 0:
    print("AAPT2 proto link error:", res.stderr)
    sys.exit(1)

with zipfile.ZipFile(proto_apk, "r") as zin, zipfile.ZipFile(module_zip, "w", zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        data = zin.read(item.filename)
        if item.filename == "AndroidManifest.xml":
            zout.writestr("manifest/AndroidManifest.xml", data)
        elif item.filename == "resources.pb":
            zout.writestr("resources.pb", data)
        elif item.filename.startswith("res/"):
            zout.writestr(item.filename, data)
    zout.write(dex_file, "dex/classes.dex")

cmd_aab = [
    java, "-jar", bundletool_jar,
    "build-bundle",
    f"--modules={module_zip}",
    f"--output={aab_path}"
]
res = subprocess.run(cmd_aab, capture_output=True, text=True, encoding="utf-8", errors="replace")
if res.returncode != 0:
    print("bundletool error:", res.stderr)
    sys.exit(1)

if os.path.exists(release_keystore) and ks_pass:
    cmd_jarsign = [
        jarsigner,
        "-keystore", release_keystore,
        "-storepass", ks_pass,
        "-keypass", ks_pass,
        "-sigalg", "SHA256withRSA",
        "-digestalg", "SHA-256",
        aab_path,
        "saftv"
    ]
    res = subprocess.run(cmd_jarsign, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if res.returncode != 0:
        print("AAB jarsigner error:", res.stderr, res.stdout)
        sys.exit(1)
    print("AAB signed OK with saftv-release.jks")
else:
    print("[!] Keystore/sifre eksik: VezirTV.aab imzalanmadi!")

shutil.copy2(aab_path, rel_aab_path)
results["GOOGLE PLAY AAB (0 Kanal - Imzali)"] = (aab_path, rel_aab_path, os.path.getsize(aab_path))

# Clean temporary files
for tmp in [base_apk, proto_apk, module_zip]:
    if os.path.exists(tmp):
        os.remove(tmp)

print("\n" + "=" * 60)
print(f"BUILD FINISHED! com.vezir.tv v{cur_vn} (vc:{cur_vc}, targetSdk:36)")
for label, (latest_path, rel_path, size) in results.items():
    print(f"\n--- {label} ---")
    print(f"Latest:   {latest_path}")
    print(f"Archived: {rel_path}")
    print(f"Size:     {size} bytes (~{size / 1024:.1f} KB)")
print("=" * 60 + "\n")
