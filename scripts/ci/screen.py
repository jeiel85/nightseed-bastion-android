"""What is on the screen of the emulator, for device.sh.

  adb exec-out uiautomator dump /dev/tty | python3 screen.py where <text> [<text>…]   middle of the first thing with that text or description
  adb exec-out screencap                | python3 screen.py drawn                     how many different colours the picture has
"""
import re
import struct
import sys

raw = sys.stdin.buffer.read()
if sys.argv[1] == "where":
    page = raw.decode("utf-8", "replace").replace("&#10;", " ")
    for want in sys.argv[2:]:
        for node in re.findall(r"<node [^>]*>", page):
            said = re.search(r' text="([^"]*)"', node), re.search(r' content-desc="([^"]*)"', node)
            box = re.search(r'bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"', node)
            if box and any(m and m.group(1).startswith(want) for m in said):
                x0, y0, x1, y1 = map(int, box.groups())
                print((x0 + x1) // 2, (y0 + y1) // 2)
                sys.exit()
    sys.exit(1)
w, h = struct.unpack("<II", raw[:8])
px = raw[len(raw) - w * h * 4 :]  # the header is 12 or 16 bytes, by Android version
# The upper half only: there the wall is, and no text.
print(len({px[i : i + 3] for y in range(h // 8, h // 2, 3) for i in range((y * w) * 4, (y * w + w) * 4, 12)}))
