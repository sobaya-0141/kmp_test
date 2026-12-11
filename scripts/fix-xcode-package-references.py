"""Remove XcodeGen folder references that conflict with local Swift packages.

Xcode 27.2 reports "already open as a Folder" when a package is referenced
both by PBXFileReference (folder) and XCLocalSwiftPackageReference.
Keep the package dependency and its products; remove only the folder entries.
Run automatically by iosApp/project.yml's postGenCommand.

Usage:
  python3 fix-xcode-package-references.py                      # iosApp/KmpTestApp.xcodeproj
  python3 fix-xcode-package-references.py path/to/X.xcodeproj  # any other project (bench consumers)
"""

import json
from pathlib import Path
import re
import subprocess
import sys


if len(sys.argv) > 1:
    project = Path(sys.argv[1]).resolve() / "project.pbxproj"
else:
    project = (
        Path(__file__).resolve().parent.parent
        / "iosApp/KmpTestApp.xcodeproj/project.pbxproj"
    )
objects = json.loads(
    subprocess.check_output(["plutil", "-convert", "json", "-o", "-", str(project)])
)["objects"]
package_paths = {
    obj["relativePath"]
    for obj in objects.values()
    if obj.get("isa") == "XCLocalSwiftPackageReference"
}
folder_ids = {
    key
    for key, obj in objects.items()
    if obj.get("isa") == "PBXFileReference"
    and obj.get("lastKnownFileType") == "folder"
    and obj.get("sourceTree") == "SOURCE_ROOT"
    and obj.get("path") in package_paths
}

if folder_ids:
    # XcodeGen emits each folder definition and group membership on one line.
    # Use the parsed object IDs so this remains independent of generated IDs.
    pattern = re.compile(r"\b(?:" + "|".join(map(re.escape, folder_ids)) + r")\b")
    text = project.read_text()
    project.write_text(
        "".join(line for line in text.splitlines(keepends=True) if not pattern.search(line))
    )
    print(f"Removed {len(folder_ids)} conflicting local package folder reference(s).")
