"""Lets a flow do what Maestro has no command for: share a file from another app, drag a page,
paste, start a launcher shortcut, or change the screen size.

Started by run.ps1. Listens on this computer only and runs only the actions listed in ACTIONS.
support/device.js calls it from a flow.
"""

import argparse
import re
import subprocess
from http.server import BaseHTTPRequestHandler, HTTPServer

APP = "in.c1ph3rj.scanly"
MAIN = f"{APP}/.MainActivity"
# Pixels and density; phone is the device's own screen.
SCREENS = {
    "phone": None,
    "phone-land": ("2400x1080", "420"),
    "foldable": ("1768x2208", "420"),
    "tablet": ("1600x2360", "320"),
    "tablet-land": ("2360x1600", "320"),
}


class Device:
    def __init__(self, adb, serial, run_id):
        self.adb, self.serial, self.run_id = adb, serial, run_id

    def shell(self, command):
        result = subprocess.run([self.adb, "-s", self.serial, "shell", command], capture_output=True, text=True, timeout=60)
        if result.returncode != 0 or "Error:" in result.stdout + result.stderr:
            raise RuntimeError(f"{command}: {result.stdout}{result.stderr}")
        return result.stdout

    def media_uri(self, collection, name):
        base = f"content://media/external/{collection}"
        rows = self.shell(f"content query --uri {base} --projection _id --where \"_display_name='{name}'\"")
        match = re.search(r"_id=(\d+)", rows)
        if not match:
            raise RuntimeError(f"{name} is not in the media library")
        return f"{base}/{match[1]}"

    def share_photo(self):
        uri = self.media_uri("images/media", f"page-1-{self.run_id}.png")
        # As data too: am only grants read access to that, while apps that share also cover the extra.
        self.shell(
            f"am start -a android.intent.action.SEND -d {uri} -t image/png "
            f"--eu android.intent.extra.STREAM {uri} --grant-read-uri-permission -n {MAIN}"
        )

    def open_pdf(self):
        uri = self.media_uri("file", f"maestro-report-{self.run_id}.pdf")
        self.shell(f"am start -a android.intent.action.VIEW -d {uri} -t application/pdf --grant-read-uri-permission -n {MAIN}")

    def shortcut(self, name):
        self.shell(f"am start -a {APP}.action.{name} -n {MAIN}")

    def drag_page_1_to_2(self):
        """Holds page 1 in the two-column grid of a phone and drops it on page 2."""
        width, height = map(int, re.findall(r"(\d+)x(\d+)", self.shell("wm size"))[-1])
        y = int(height * 0.4)
        moves = " ".join(str(int(width * part / 100)) for part in range(30, 76, 5))
        self.shell(
            f"input motionevent DOWN {int(width * 0.27)} {y}; sleep 1; "
            f"for x in {moves}; do input motionevent MOVE $x {y}; done; sleep 0.5; "
            f"input motionevent UP {int(width * 0.75)} {y}"
        )

    def screen(self, name):
        size = SCREENS[name]
        if size is None:
            self.shell("wm size reset; wm density reset")
        else:
            self.shell(f"wm size {size[0]}; wm density {size[1]}")


ACTIONS = {
    "share-photo": lambda device: device.share_photo(),
    "paste": lambda device: device.shell("input keyevent KEYCODE_PASTE"),
    "open-pdf": lambda device: device.open_pdf(),
    "drag-page-1-to-2": lambda device: device.drag_page_1_to_2(),
    **{f"shortcut-{name.lower()}": lambda device, name=name: device.shortcut(name) for name in ("SCAN", "IMPORT", "QR", "LIBRARY")},
    **{f"screen-{name}": lambda device, name=name: device.screen(name) for name in SCREENS},
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--adb", required=True)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--run-id", required=True)
    parser.add_argument("--port-file", required=True)
    args = parser.parse_args()
    device = Device(args.adb, args.serial, args.run_id)

    class Handler(BaseHTTPRequestHandler):
        def do_POST(self):
            action = ACTIONS.get(self.path.strip("/"))
            status, body = 200, "ok"
            if action is None:
                status, body = 404, f"Unknown action: {self.path}"
            else:
                try:
                    action(device)
                except Exception as error:  # Reported to the flow, which fails with this text.
                    status, body = 500, str(error)
            data = body.encode()
            self.send_response(status)
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)

        def log_message(self, *_):
            pass

    server = HTTPServer(("127.0.0.1", 0), Handler)
    with open(args.port_file, "w", encoding="ascii") as file:
        file.write(str(server.server_port))
    server.serve_forever()


if __name__ == "__main__":
    main()
