"""Read-only source guards for TestBench. Usage: python .testbench/static_guard.py <check>."""

import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
INSTALL_PERMS = ("REQUEST_INSTALL_PACKAGES", "REQUEST_DELETE_PACKAGES")


def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")


def git_grep(pattern: str, *paths: str) -> list[str]:
    """Tracked files only: skips build output, private agent notes and the llama.cpp submodule."""
    proc = subprocess.run(
        ["git", "grep", "-nIiE", pattern, "--", *paths],
        cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="replace",
    )
    if proc.returncode > 1:
        sys.exit(f"git grep failed: {proc.stderr.strip()}")
    return proc.stdout.splitlines()


def check_play() -> list[str]:
    errors = []
    main = read("androidCMP/src/main/AndroidManifest.xml")
    errors += [f"main manifest declares {p}" for p in INSTALL_PERMS if p in main]
    prod = read("androidCMP/src/Prod/AndroidManifest.xml")
    for perm in INSTALL_PERMS:
        if not re.search(rf'{perm}"\s+tools:node="remove"', prod):
            errors.append(f"Prod manifest does not remove {perm}")
    factory = read("androidCMP/src/Prod/kotlin/io/github/raghavsatyadev/grammarfix/AppUpdatesFactory.kt")
    if "NoOpAppUpdates" not in factory:
        errors.append("Prod AppUpdatesFactory is not the no-op updater")
    for line in git_grep(r"updater\.android\.installer|updater-android-installer", "*.gradle.kts"):
        if "DevImplementation" not in line and "GitImplementation" not in line:
            errors.append(f"installer wired outside Dev/Git: {line}")
    return errors


def check_strings() -> list[str]:
    """Placeholders must be positional and numbered 1..n; translations must match the base."""
    errors = []
    tag = re.compile(r'<string name="([^"]+)"[^>]*>(.*?)</string>', re.S)
    spec = re.compile(r"%(?!%)(\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?([sdf])")
    for base in ("composeApp/src/commonMain/composeResources", "androidCMP/src/main/res"):
        files = sorted((ROOT / base).glob("values*/strings.xml"), key=lambda f: f.parent.name != "values")
        expected: dict[str, list[tuple[str, str]]] = {}
        for file in files:
            for name, value in tag.findall(file.read_text(encoding="utf-8")):
                found = spec.findall(value.replace("%%", ""))
                where = f"{file.relative_to(ROOT).as_posix()}:{name}"
                if any(not index for index, _ in found):
                    errors.append(f"{where}: non-positional placeholder")
                    continue
                args = sorted(set(found))
                if [int(i[:-1]) for i, _ in args] != list(range(1, len(args) + 1)):
                    errors.append(f"{where}: placeholder numbers are not 1..n")
                if file.parent.name == "values":
                    expected[name] = args
                elif name in expected and expected[name] != args:
                    errors.append(f"{where}: placeholders differ from base")
    return errors


def check_theme() -> list[str]:
    return git_grep(
        r"isSystemInDarkTheme|follow_?system|follow (the )?(system|phone) theme|AppThemeMode\.SYSTEM",
        "composeApp/src/**/*.kt", "composeApp/src/**/*.xml",
        "androidCMP/src/**/*.kt", "androidCMP/src/main/res",
    )


def check_company() -> list[str]:
    return git_grep("infocusp|cuspgrammar", ".", ":(exclude).testbench")


CHECKS = {"play": check_play, "strings": check_strings, "theme": check_theme, "company": check_company}

if __name__ == "__main__":
    name = sys.argv[1] if len(sys.argv) > 1 else ""
    if name not in CHECKS:
        sys.exit(f"usage: static_guard.py {'|'.join(CHECKS)}")
    problems = CHECKS[name]()
    for problem in problems:
        print(problem)
    print(f"{name}: {'FAIL' if problems else 'OK'}")
    sys.exit(1 if problems else 0)
