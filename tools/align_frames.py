"""Join Measure-Picky -Stages frame samples with optional PickyProbe logcat markers.

Run python tools/align_frames.py STAGE_DIRECTORY. events.txt contains raw
logcat lines of the form "<System.nanoTime()> <event>". A marker is assigned
to the preceding HandleInputStart, including time between UI frames. Multiple
markers repeat metrics for the same frame. Group by sample and frame before
computing percentiles. Only valid (Flags=0) retained rows are represented.
"""
import argparse
import csv
from pathlib import Path
import re


def load_events(path):
    if not path.exists():
        return []
    events = []
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        match = re.match(r"(\d+) (.+)", line)
        if match:
            events.append((int(match[1]), match[2]))
    if not events:
        raise ValueError(f"No timestamped events in {path}")
    return events


def read_frames(path):
    lines = path.read_text(encoding="utf-8-sig").splitlines()
    header = next(line for line in lines if line.startswith("Flags,")).split(",")
    rows = [dict(zip(header, map(int, line.rstrip(",").split(","))))
            for line in lines if line.startswith("0,")]
    if not rows:
        raise ValueError(f"No valid frames in {path}")
    if any(a["HandleInputStart"] >= b["HandleInputStart"] for a, b in zip(rows, rows[1:])):
        raise ValueError(f"Expected one chronological window in {path}")
    return rows


def ms(end, start):
    return round((end - start) / 1e6, 2)


def align(path, events, writer):
    rows = read_frames(path)
    start = rows[0]["IntendedVsync"]
    for i, row in enumerate(rows):
        begin = row["HandleInputStart"]
        end = (rows[i + 1]["HandleInputStart"] if i + 1 < len(rows)
               else row["FrameCompleted"])
        metrics = [path.stem, i, ms(row["IntendedVsync"], start),
                   ms(row["SyncQueued"], begin),
                   ms(row["PerformTraversalsStart"], row["AnimationStart"]),
                   ms(row["SyncQueued"], row["DrawStart"]),
                   ms(row["FrameCompleted"], row["IssueDrawCommandsStart"])]
        markers = [(ms(t, begin), "ui" if t < row["SyncQueued"] else "after_ui", event)
                   for t, event in events if begin <= t < end]
        for marker in markers or [("", "", "")]:
            writer.writerow(metrics + list(marker))
        if any(event == "scope.new" for _, _, event in markers):
            print(path.stem, "handoff frame", i, "UI ms", metrics[3])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    root = parser.parse_args().directory
    files = sorted(p for p in root.glob("*.txt")
                   if re.fullmatch(r"(cancel|left|undo)\d+", p.stem))
    if not files:
        parser.error("No Measure-Picky -Stages samples found")
    events = load_events(root / "events.txt")
    with (root / "timeline.csv").open("w", newline="", encoding="utf-8") as stream:
        writer = csv.writer(stream)
        writer.writerow(["sample", "frame", "vsync_ms", "ui_ms", "animation_ms",
                         "draw_ms", "issue_to_complete_ms", "event_ms", "phase", "event"])
        for path in files:
            align(path, events, writer)


if __name__ == "__main__":
    main()
