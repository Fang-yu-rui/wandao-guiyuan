"""Offline build using local Forge SRG artifacts. Python 3.11+."""
from pathlib import Path
import os, sys, json, tomllib, subprocess, zipfile, tempfile, hashlib, shutil

root = Path(__file__).resolve().parent
os.chdir(root)
if len(sys.argv) != 3:
    sys.exit("Usage: python build.py <libraries> <cultivation.jar>")
libs, base = map(Path, sys.argv[1:])
names = Path("dependencies.txt").read_text().splitlines()
if not base.is_file() or base.name != names[0] or not libs.is_dir():
    sys.exit("Check libraries and base mod paths")
paths = [base]
for name in names[1:]:
    hits = list(libs.rglob(name))
    if len(hits) != 1:
        sys.exit(f"Expected one local copy of {name}, found {len(hits)}")
    paths.append(hits[0])
home = os.getenv("JAVA_HOME")
compiler = shutil.which("javac", path=str(Path(home)/"bin") if home else None)
if not compiler:
    sys.exit("Set JAVA_HOME to an installed JDK")
res = Path("src/main/resources")
meta = tomllib.loads((res/"META-INF/mods.toml").read_text("utf8"))
mod = meta["mods"][0]
mix = mod["modId"] + ".mixins.json"
cfg = json.loads((res/mix).read_bytes())
json.loads((res/"pack.mcmeta").read_bytes())
if "MixinConfigs: "+mix not in (res/"META-INF/MANIFEST.MF").read_text():
    sys.exit("Missing MixinConfigs")
out = Path("build")
out.mkdir(exist_ok=True)
target = out / ("wandao_guiyuan-"+mod["version"]+".jar")
with tempfile.TemporaryDirectory(dir=out) as tmp:
    classes = Path(tmp)/"classes"
    classes.mkdir()
    subprocess.run([compiler,"--release","17","-encoding","UTF-8","-proc:none",
                    "-classpath",os.pathsep.join(map(str,paths)),"-d",str(classes),
                    *map(str,sorted(Path("src/main/java").rglob("*.java")))],check=True)
    jar = Path(tmp)/"compiled.jar"
    with zipfile.ZipFile(jar,"w") as z:
        z.writestr(zipfile.ZipInfo("META-INF/LICENSE"),Path("LICENSE").read_bytes())
        for n in ["META-INF/MANIFEST.MF","META-INF/mods.toml","pack.mcmeta",mix]:
            z.writestr(zipfile.ZipInfo(n),(res/n).read_bytes())
        for p in sorted(classes.rglob("*.class")):
            z.writestr(zipfile.ZipInfo(p.relative_to(classes).as_posix()),p.read_bytes())
    with zipfile.ZipFile(jar) as z:
        if z.testzip() or any(z.read(n)[6:8]!=bytes([0,61]) for n in z.namelist() if n.endswith(".class")):
            sys.exit("Bad archive or class version")
        for name in cfg["mixins"] + cfg["client"]:
            z.getinfo(cfg["package"].replace(".","/")+"/"+name+".class")
    jar.replace(target)
print(target,hashlib.sha256(target.read_bytes()).hexdigest())
