"""Prepare a reviewed version bump, or verify the tagged source before signing."""
import argparse
import datetime
import re
import subprocess
from pathlib import Path

gradle = Path("app/build.gradle.kts")
changelog = Path("CHANGELOG.md")
number = r"(0|[1-9][0-9]*)"
version = re.compile(rf"v{number}\.{number}\.{number}(?:-(alpha|beta|rc)(?:\.([1-9][0-9]*))?)?")


def order(tag):
    match = version.fullmatch(tag)
    if not match:
        raise SystemExit(f"Invalid version: {tag}")
    major, minor, patch, channel, sequence = match.groups()
    return (int(major), int(minor), int(patch),
            ("alpha", "beta", "rc", None).index(channel), int(sequence or 0))


def git(*args):
    return subprocess.check_output(["git", *args], text=True, encoding="utf-8").strip()


def fields(text):
    name, = re.findall(r'^\s*versionName = "([^"]+)"', text, re.M)
    code, = re.findall(r"^\s*versionCode = ([0-9]+)", text, re.M)
    return f"v{name}", int(code)


def changes(previous):
    categories = {"feat": "Added", "fix": "Fixed", "perf": "Performance",
                  "ci": "Automation", "docs": "Documentation"}
    groups = {}
    for subject in git("log", "--no-merges", "--format=%s", f"{previous}..HEAD").splitlines():
        match = re.match(r"^(\w+)(?:\([^)]+\))?!?: (.+)", subject)
        kind, title = match.groups() if match else ("", subject)
        groups.setdefault(categories.get(kind, "Changed"), []).append(f"- {title}")
    return "\n\n".join(f"### {group}\n\n" + "\n".join(items) for group, items in groups.items())


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("operation", choices=["prepare", "verify"])
    parser.add_argument("tag")
    args = parser.parse_args()
    tag = args.tag
    target = order(tag)
    if target[3] != 3 and not target[4]:
        parser.error("Number prereleases, for example v0.1.0-alpha.1")
    preparing = args.operation == "prepare"
    tags = [t for t in git("tag", "--list", "v*").splitlines() if version.fullmatch(t)]
    if preparing and tag in tags:
        parser.error("Tag already exists")
    previous = max((t for t in tags if t != tag), key=order)
    source = gradle.read_text(encoding="utf-8")
    current, code = fields(source)
    _, previous_code = fields(git("show", f"{previous}:{gradle.as_posix()}"))
    if target <= order(previous):
        parser.error(f"Choose a version after {previous}")
    log = changelog.read_text(encoding="utf-8")
    heading = f"## [{tag[1:]}]"
    if preparing:
        if target <= order(current):
            parser.error(f"Choose a version after {current}")
        new_code = max(code, previous_code) + 1
        source = source.replace(f'versionName = "{current[1:]}"', f'versionName = "{tag[1:]}"')
        source = source.replace(f"versionCode = {code}", f"versionCode = {new_code}")
        before, unreleased = log.split("## Unreleased\n")
        notes, separator, history = unreleased.partition("\n## ")
        notes = "\n\n".join(filter(None, [notes.strip(), changes(previous)]))
        if not notes.strip():
            parser.error("No changes to release")
        log = (f"{before}## Unreleased\n\n{heading} - {datetime.date.today()}\n\n"
               f"{notes.strip()}\n{separator}{history}")
        gradle.write_text(source, encoding="utf-8")
        changelog.write_text(log, encoding="utf-8")
        print(f"Prepared {tag}, versionCode {new_code}. Review CHANGELOG.md before merging.")
    else:
        if current != tag or code <= previous_code or code > 2_100_000_000:
            parser.error("Tag must match versionName and versionCode must increase")
        if git("rev-parse", f"{tag}^{{commit}}") != git("rev-parse", "HEAD"):
            parser.error("Tag does not identify this commit")
        section = log.split(heading + " - ", 1)[-1].partition("\n")[2].split("\n## ", 1)[0]
        if heading + " - " not in log or not section.strip():
            parser.error("Missing release notes")
        print(section.strip())


if __name__ == "__main__":
    main()
