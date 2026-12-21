#!/usr/bin/env python3
"""Exercise the isolated offline sample via ADB without customer credentials."""

import argparse
import pathlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "ir.attribio.sample.offline"
ACTIVITY = f"{PACKAGE}/ir.attribio.sample.MainActivity"
QUEUE = "files/AttribioPackageQueue"
PURCHASE = b"00000000-0000-4000-8000-000000000001"
ANALYTICS = b"00000000-0000-4000-8000-000000000002"
CART = b"00000000-0000-4000-8000-000000000003"


class Device:
    def __init__(self, adb, serial, screenshots=None):
        self.command = [adb, "-s", serial]
        self.screenshots = screenshots
        self.lookup_seconds = 0.0
        self.lookup_count = 0
        self.started = time.monotonic()

    def adb(self, *args, binary=False):
        result = subprocess.check_output(self.command + list(args), timeout=70)
        return result if binary else result.decode().strip()

    def screen(self):
        for attempt in range(3):
            try:
                self.adb("shell", "uiautomator", "dump", "/sdcard/sample-window.xml")
                return ET.fromstring(self.adb("shell", "cat", "/sdcard/sample-window.xml"))
            except (subprocess.CalledProcessError, ET.ParseError):
                if attempt == 2:
                    raise
                time.sleep(1)
        raise AssertionError("Unable to read emulator UI")

    def find(self, label):
        started = time.monotonic()
        root = self.screen()
        self.lookup_seconds += time.monotonic() - started
        self.lookup_count += 1
        parents = {child: parent for parent in root.iter() for child in parent}
        for node in root.iter("node"):
            if label in (node.get("text"), node.get("content-desc")):
                left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds", "")))
                if right - left > 0 and bottom - top > 0:
                    # Compose exposes button labels as child text nodes. The closest
                    # clickable ancestor owns the enabled state and click bounds.
                    target = node
                    while target.get("clickable") != "true" and target in parents:
                        target = parents[target]
                    return target if target.get("clickable") == "true" else node
        return None

    def scroll(self, down):
        width, height = map(int, re.search(r"(\d+)x(\d+)$", self.adb("shell", "wm", "size")).groups())
        start, end = (0.77, 0.30) if down else (0.30, 0.77)
        self.adb("shell", "input", "swipe", str(width // 2), str(int(height * start)), str(width // 2), str(int(height * end)), "450")
        time.sleep(0.35)

    def wait(self, label, scroll=None, timeout=40):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            node = self.find(label)
            if node is not None:
                return node
            if scroll is not None:
                self.scroll(scroll)
            else:
                time.sleep(0.5)
        raise AssertionError(f"Screen did not contain {label!r}")

    def tap(self, label, scroll=None):
        node = self.wait(label, scroll)
        assert node.get("enabled") != "false", f"Disabled control: {label}"
        left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds", "")))
        self.adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
        print(f"[{time.monotonic() - self.started:.1f}s] Tapped {label}", flush=True)

    def wait_enabled(self, label):
        deadline = time.monotonic() + 45
        while time.monotonic() < deadline:
            node = self.find(label)
            if node is not None and node.get("enabled") == "true":
                return
            time.sleep(0.5)
        raise AssertionError(f"Control did not become available: {label}")

    def rotate(self, rotation):
        self.adb("shell", "settings", "put", "system", "accelerometer_rotation", "0")
        self.adb("shell", "settings", "put", "system", "user_rotation", str(rotation))
        deadline = time.monotonic() + 30
        while time.monotonic() < deadline:
            if self.screen().get("rotation") == str(rotation):
                return
        raise AssertionError(f"Screen did not rotate to {rotation}")

    def launch(self):
        self.adb("shell", "am", "force-stop", PACKAGE)
        print(self.adb("shell", "am", "start", "-W", "-n", ACTIVITY), flush=True)
        self.wait("Everyday essentials", timeout=90)

    def capture(self, name):
        if self.screenshots is not None:
            self.screenshots.mkdir(parents=True, exist_ok=True)
            (self.screenshots / f"{name}.png").write_bytes(self.adb("exec-out", "screencap", "-p", binary=True))

    def queue(self):
        return self.adb("exec-out", "run-as", PACKAGE, "cat", QUEUE, binary=True)

    def wait_queue(self, markers):
        deadline = time.monotonic() + 25
        while time.monotonic() < deadline:
            try:
                value = self.queue()
                if all(marker in value for marker in markers):
                    return value
            except subprocess.CalledProcessError:
                pass
            time.sleep(0.5)
        raise AssertionError("Expected event markers not found in SDK queue")


def run(args):
    device = Device(args.adb, args.serial, args.screenshots)
    print(f"Android API: {device.adb('shell', 'getprop', 'ro.build.version.sdk')}", flush=True)
    print(device.adb("install", "-r", str(args.apk)), flush=True)
    # The script only resets the disposable offline sample, never a configured live package.
    print(device.adb("shell", "pm", "clear", PACKAGE), flush=True)
    device.launch()
    device.wait("Offline demo")
    device.capture("01-shop")
    if not args.release:
        initial = device.wait_queue([b"SESSION", b"MainActivity"])
        print(f"Initial queue: {len(initial)} bytes", flush=True)
    device.tap("Find a product")
    device.adb("shell", "input", "text", "Commuter")
    device.tap("Search")
    device.tap("Commuter tumbler")
    device.wait("Add to cart", scroll=True)
    device.capture("02-product")
    device.tap("Add to cart", scroll=True)
    device.wait("Your cart")
    device.capture("03-cart")
    if args.rotation:
        try:
            device.rotate(1)
            device.wait("Your cart")
            device.wait("Cart (1)")
            device.capture("cart-landscape")
        finally:
            device.rotate(0)
        device.wait("Your cart")
        device.wait("Cart (1)")
    device.tap("Complete purchase", scroll=True)
    device.wait("Order complete")
    device.capture("04-receipt")
    if not args.release:
        device.wait_queue([PURCHASE, b"ReceiptActivity"])
    device.tap("Back to cart")
    device.wait("Your cart is empty")
    device.tap("Shop")
    device.wait("Commuter")
    device.wait("1 product")
    device.tap("Diagnostics")
    device.wait("SDK diagnostics")
    device.wait(args.expected_version)
    device.capture("05-diagnostics")
    device.tap("Disable SDK", scroll=True)
    device.wait_enabled("Enable SDK")
    if not args.release:
        baseline = device.queue()
    device.tap("Track manual page", scroll=True)
    time.sleep(1.5)
    if not args.release:
        assert device.queue() == baseline, "Disabled SDK should not queue a page view"
    device.tap("Enable SDK", scroll=False)
    device.wait_enabled("Disable SDK")
    resume = device.wait("Resume sending", scroll=True)
    assert resume.get("enabled") == "false", "Offline sample must keep sending disabled"
    device.tap("Track manual page", scroll=True)
    if not args.release:
        device.wait_queue([b"sample_manual_page"])
    device.tap("Track custom event", scroll=True)
    device.tap("Track structured analytics", scroll=True)
    device.capture("06-actions")
    device.tap("Check advertising ID", scroll=True)
    device.wait_enabled("Check advertising ID")
    device.tap("Check install referrer", scroll=True)
    device.wait_enabled("Check install referrer")
    device.wait("Activity log", scroll=True)
    device.capture("07-log")
    device.tap("Copy log", scroll=True)
    device.tap("Clear log", scroll=True)
    device.wait("No actions recorded", scroll=True)
    if not args.release:
        markers = [PURCHASE, ANALYTICS, CART, b"sample_product", b"sample_cart", b"ReceiptActivity", b"sample_manual_page", b"query_length"]
        queued = device.wait_queue(markers)
        assert len(queued) > len(initial)
        print(f"Queue after actions: {len(queued)} bytes; all event markers found", flush=True)
    device.launch()
    device.wait("Offline demo")
    if not args.release:
        restarted = device.wait_queue(markers)
        assert len(restarted) >= len(queued)
        print(f"Queue after restart: {len(restarted)} bytes; all event markers preserved", flush=True)
    print(f"UI lookups: {device.lookup_count}, {device.lookup_seconds:.1f}s total; elapsed {time.monotonic() - device.started:.1f}s", flush=True)
    print("PASS: shopping journey, diagnostics, offline isolation and restart", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", required=True)
    parser.add_argument("--apk", type=pathlib.Path, default=pathlib.Path(__file__).resolve().parents[1] / "app/build/outputs/apk/demo/debug/app-demo-debug.apk")
    parser.add_argument("--release", action="store_true", help="Test a signed minified APK; skip debug-only run-as checks")
    parser.add_argument("--expected-version", default="android1.0.0")
    parser.add_argument("--screenshots", type=pathlib.Path)
    parser.add_argument("--rotation", action="store_true", help="Exercise cart state across landscape and portrait on a disposable device")
    args = parser.parse_args()
    try:
        run(args)
    except Exception:
        if args.screenshots:
            try:
                Device(args.adb, args.serial, args.screenshots).capture("failure")
            except (OSError, subprocess.SubprocessError):
                pass
        raise


if __name__ == "__main__":
    main()
