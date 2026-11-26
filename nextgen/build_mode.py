"""Build mode contract."""
import os
MODE=os.environ.get("AXMOL_BUILD_MODE","beta")
MODES={"fast-dev":("x64",("x86_64",),True),"phone-dev":("arm64",("arm64-v8a",),True),"beta":("arm64;x64",("arm64-v8a","x86_64"),False),"stable":("arm64;x64",("arm64-v8a","x86_64"),False)}
if MODE not in MODES:raise ValueError("Unknown build mode: "+MODE)
ARCH,ABIS,DEV=MODES[MODE]
PACKAGE="com.ahmednasr.cuetour.nextgen"+(".dev" if DEV else "")
VERSION_CODE=550
VERSION_NAME="5.5.0-"+MODE
