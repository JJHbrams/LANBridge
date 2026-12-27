"""Regression for update discovery + install monotonicity and release metadata."""
import importlib.util
from pathlib import Path
spec=importlib.util.spec_from_file_location("gate",Path(__file__).resolve().parents[1]/"scripts/check-upgrade.py")
gate=importlib.util.module_from_spec(spec);spec.loader.exec_module(gate)
def reject(fn):
    try:fn()
    except ValueError:return
    raise AssertionError("Unexpected acceptance")
assert gate.compare(("0.2.0",6),("0.2.1",7)).startswith("PASS")
reject(lambda:gate.compare(("0.2.0",6),("0.2.1",6)))
reject(lambda:gate.compare(("0.2.0",6),("0.1.9",99)))
reject(lambda:gate.compare(("0.2.0",6),("0.2.0",7)))
assert gate.parse_badging("package: name='io.lanbridge' versionCode='7' versionName='0.2.1'")==("0.2.1",7)
reject(lambda:gate.parse_badging("package: name='other.package' versionCode='7' versionName='0.2.1'"))
def release(version):
    tag="v"+version; name="LANBridge-"+version+".apk"
    return {"draft":False,"tag_name":tag,"assets":[{"name":name,"state":"uploaded","size":200000,"digest":"sha256:"+"a"*64,"browser_download_url":gate.BASE+"/download/"+tag+"/"+name}]}
assert gate.latest_asset([release("0.2.0"),release("0.1.9")])[0]=="0.2.0"
broken=release("0.2.1");broken["assets"][0]["digest"]=None
reject(lambda:gate.latest_asset([release("0.2.0"),broken]))
print("PASS 8 upgrade gate controls (semver, versionCode, package, baseline asset)")
