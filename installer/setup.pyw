# © Murr · https://github.com/vtstv
"""VoiceInputBridge setup for Linux and Windows. No saved form data."""
import os
import queue
import re
import shutil
import sys
import threading
import tkinter as tk
import webbrowser
from pathlib import Path
from tkinter import filedialog, messagebox, ttk

from bridge import APP, KB, Device, SetupError
from recovery import Record, uninstall

FROZEN = getattr(sys, "frozen", False)
HERE = Path(sys.executable if FROZEN else __file__).resolve().parent
TOOLS = "https://developer.android.com/tools/releases/platform-tools"
KEYBOARD = "https://github.com/yuliskov/LeanKeyboard/releases"
ADB = "adb.exe" if os.name == "nt" else "adb"


def locate_adb():
    for path in (shutil.which(ADB), HERE / "platform-tools" / ADB,
                 Path(os.environ.get("ANDROID_HOME", str(HERE))) / "platform-tools" / ADB):
        if path and Path(path).is_file():
            return str(path)
    return ""


def locate_app():
    bundled = Path(__file__).parent / "VoiceInputBridge.apk"
    if bundled.is_file():
        return str(bundled)
    apks = list(HERE.glob("VoiceInputBridge*.apk"))
    return str(apks[0]) if len(apks) == 1 else ""


class Setup:
    def __init__(self, window):
        self.window = window
        self.events = queue.Queue()
        self.previous = None
        self.busy = False
        window.title("VoiceInputBridge  |  Fire TV setup")
        window.configure(bg="#102639")
        window.protocol("WM_DELETE_WINDOW", self.exit)
        style = ttk.Style()
        style.theme_use("clam")
        style.configure(".", font=("Segoe UI", 10), background="#f5f8fa", foreground="#153449")
        style.configure("TButton", padding=(10, 7))
        style.configure("TEntry", padding=6)
        style.configure("Main.TButton", background="#086456", foreground="white",
                        font=("Segoe UI", 11, "bold"))
        style.map("Main.TButton", background=[("active", "#075247"), ("disabled", "#668581")])
        tk.Label(window, text="VoiceInputBridge", bg="#102639", fg="#69e6c1",
                 font=("Segoe UI", 19, "bold"), anchor="w", padx=24, pady=14).pack(fill="x")
        box = ttk.Frame(window, padding=(24, 16))
        box.pack(fill="both", expand=True)
        box.columnconfigure(1, weight=1)
        self.ip, self.adb, self.app, self.lean, self.key = [tk.StringVar() for _ in range(5)]
        self.adb.set(locate_adb())
        self.bundled = locate_app() if FROZEN else ""
        self.app.set("Included release APK" if self.bundled else locate_app())
        self.smart = tk.BooleanVar()
        self.provider = tk.StringVar(value="GroqCloud")
        self.action = tk.StringVar(value="Install and configure")
        self.note = tk.StringVar(value="Use the same trusted network. Turn on ADB Debugging under Developer Options.")
        self.fields = []

        def label(row, text):
            ttk.Label(box, text=text).grid(row=row, column=0, sticky="w", padx=(0, 14), pady=5)

        def field(row, text, var, pick=False, secret=False):
            label(row, text)
            entry = ttk.Entry(box, textvariable=var, width=38, show="*" if secret else "",
                              exportselection=False)
            entry.grid(row=row, column=1, columnspan=1 if pick else 2, sticky="ew", pady=4)
            self.fields.append(entry)
            if pick:
                def browse():
                    file = filedialog.askopenfilename(title=text, filetypes=[
                        ("Android package", "*.apk") if var != self.adb else ("Android Debug Bridge", ADB)])
                    if file:
                        var.set(file)
                button = ttk.Button(box, text="Browse", command=browse)
                button.grid(row=row, column=2, padx=(8, 0), sticky="ew")
                self.fields.append(button)
            return entry

        def choice(row, text, var, values):
            label(row, text)
            menu = ttk.Combobox(box, textvariable=var, values=values, state="readonly")
            menu.grid(row=row, column=1, columnspan=2, sticky="ew", pady=5)
            self.fields.append(menu)

        field(0, "Fire TV IP address", self.ip).focus_set()
        choice(1, "Task", self.action, ["Install and configure", "Update only", "Send API key only", "Uninstall"])
        field(2, "ADB executable", self.adb, True)
        field(3, "VoiceInputBridge APK", self.app, True)
        field(4, "LeanKey if missing", self.lean, True)
        links = ttk.Frame(box)
        links.grid(row=5, column=1, columnspan=2, sticky="w")
        for text, url in (("Get Platform Tools", TOOLS), ("Get LeanKey", KEYBOARD)):
            ttk.Button(links, text=text, command=lambda u=url: webbrowser.open(u)).pack(
                side="left", padx=(0, 6), pady=4)
        choice(6, "Provider", self.provider, ["GroqCloud", "Gemini"])
        self.key_entry = field(7, "API key (optional)", self.key, secret=True)
        self.smart_button = ttk.Checkbutton(box, text="Enable Smart Return accessibility access",
                                            variable=self.smart)
        self.smart_button.grid(row=8, column=0, columnspan=3, sticky="w", pady=7)
        self.fields.append(self.smart_button)
        ttk.Label(box, textvariable=self.note, wraplength=540, foreground="#245d70",
                  justify="left").grid(row=9, column=0, columnspan=3, sticky="ew", pady=9)
        self.undo = ttk.Button(box, text="Restore settings", command=lambda: self.start(True))
        self.undo.grid(row=10, column=0, sticky="w")
        self.go = ttk.Button(box, text="Continue", style="Main.TButton", command=self.start)
        self.go.grid(row=10, column=1, columnspan=2, sticky="ew", padx=(8, 0))
        self.action.trace_add("write", self.select_task)
        self.enable()
        window.after(70, self.poll)

        credit = ttk.Frame(box)
        credit.grid(row=11, column=0, columnspan=3, sticky="w", pady=(12, 0))
        ttk.Label(credit, text="© Murr · ").pack(side="left")
        url = "https://github.com/vtstv"
        link = ttk.Label(credit, text=url, foreground="#086456", cursor="hand2",
                         font=("Segoe UI", 10, "underline"), takefocus=True)
        link.pack(side="left")
        for event in ("<Button-1>", "<Return>", "<space>"):
            link.bind(event, lambda _: webbrowser.open(url))

    def select_task(self, *_):
        self.enable()
        self.note.set({
            "Uninstall": "Review removal before confirming. The app and its saved keys will be deleted. No APK is needed.",
            "Update only": "Keep your keys, keyboard and service settings.",
            "Send API key only": "Enter a key and compare the pairing codes before saving on TV.",
            "Install and configure": "Choose trusted APKs. A recovery record will be saved on this computer.",
        }[self.action.get()])

    def enable(self):
        for item in self.fields + [self.go]:
            item.state(["disabled" if self.busy else "!disabled"])
        self.undo.state(["!disabled" if self.previous and self.previous.undo and not self.busy
                         else "disabled"])
        removing = self.action.get() == "Uninstall"
        self.go.configure(text="Review removal" if removing else "Continue")
        if removing:
            self.key.set("")
            for item in self.fields[4:]:
                item.state(["disabled"])
        if self.action.get() == "Update only":
            self.key_entry.state(["disabled"])
        if self.action.get() != "Install and configure":
            self.smart_button.state(["disabled"])

    def exit(self):
        if not self.busy:
            self.key.set("")
            self.window.destroy()
        else:
            self.note.set("Wait for the current step to finish before closing.")

    def poll(self):
        while not self.events.empty():
            kind, value = self.events.get()
            if kind == "confirm":
                question, answer = value
                answer.put(messagebox.askyesno("VoiceInputBridge", question, default="no"))
            else:
                self.note.set(value)
                if kind == "done":
                    self.busy = False
                    self.enable()
        self.window.after(70, self.poll)

    def confirm(self, text):
        answer = queue.Queue()
        self.events.put(("confirm", (text, answer)))
        return answer.get()

    def status(self, text):
        self.events.put(("progress", text))

    def start(self, restore=False):
        if self.busy:
            return
        if restore:
            if not self.confirm_restore():
                return
            device = self.previous
        else:
            if not Path(self.adb.get()).is_file():
                self.note.set("Extract Platform Tools and browse to the adb executable.")
                return
            try:
                device = Device(self.adb.get(), self.ip.get())
            except SetupError as e:
                self.note.set(str(e))
                return
        task = "Restore" if restore else self.action.get()
        key = "" if task in ("Restore", "Update only", "Uninstall") else self.key.get().strip()
        if task == "Send API key only" and not key:
            self.note.set("Enter an API key first.")
            return
        if key and (not re.fullmatch(r"[!-~]{12,256}", key)
                    or key.startswith("gsk_") != (self.provider.get() == "GroqCloud")):
            self.note.set("Check the API key and provider.")
            return
        if key:
            try:
                import cryptography
            except ImportError:
                self.note.set("Key transfer requires Python cryptography. You can enter the key on TV instead.")
                return
        self.key.set("")
        self.busy = True
        self.enable()
        path = self.bundled if self.app.get() == "Included release APK" else self.app.get()
        args = (device, task, path, self.lean.get(), self.smart.get(), self.provider.get(), key)
        threading.Thread(target=self.worker, args=args, daemon=True).start()

    def confirm_restore(self):
        return messagebox.askyesno("Restore settings",
            "Restore the last keyboard, recognition and accessibility selections on this TV? "
            "Apps, permissions and saved keys will remain.", default="no")

    def worker(self, device, task, app, lean, smart, provider, key):
        result = "Setup stopped. Check the TV and try again."
        try:
            self.status("Connecting… Approve the debugging prompt on Fire TV.")
            model = device.connect()
            if task == "Uninstall":
                self.status("Checking the TV and local setup record…")
                result = uninstall(device, model, self.confirm)
                if not result.startswith("Uninstall cancelled") and self.previous and self.previous.serial == device.serial:
                    self.previous = None
                return
            if task == "Restore":
                device.restore()
                result = "Previous selections restored. Apps and permissions were kept."
                return
            setup = task == "Install and configure"
            missing = setup and not device.installed(KB)
            if missing and not lean:
                raise SetupError("LeanKey is missing. Download its APK and select it with Browse.")
            if not setup and not device.installed(APP):
                raise SetupError("Install VoiceInputBridge first.")
            details = task + " on " + model + "?"
            if setup:
                details += ("\n\nSelect LeanKey and VoiceInputBridge as defaults. Grant microphone "
                            "and requested LeanKey storage access. Use only trusted APKs.")
                if smart:
                    details += "\n\nSmart Return can inspect fields and navigate windows."
            if not self.confirm(details):
                result = "Cancelled. No changes were made."
                return
            if setup:
                device.record = Record.begin(device)
            if setup or task == "Update only":
                self.status("Installing the selected APKs…")
                device.install(app, APP)
                if setup:
                    device.record.installed(device, APP)
                if missing:
                    device.install(lean, KB)
                    device.record.installed(device, KB)
            if setup:
                self.status("Checking permissions and current services…")
                if not self.previous or not self.previous.undo or self.previous.serial != device.serial:
                    self.previous = device
                else:
                    device.undo = self.previous.undo
                checkpoint = len(device.undo)
                try:
                    device.configure(smart)
                except Exception:
                    if len(device.undo) > checkpoint:
                        try:
                            device.restore(checkpoint)
                        except Exception:
                            raise SetupError("Setup interrupted. Use Restore settings or check the TV.")
                    raise
            if key:
                self.status("Waiting for the TV pairing code…")
                device.pair(provider, key, lambda code: self.confirm(
                    "Does the TV show " + code + "?\n\nChoose Yes only if the codes match."),
                    self.status)
            else:
                device.shell("am", "start", "-n", APP + "/.Home")
            result = "Done. "
            if setup and not key:
                result += "Save your API key on the TV if needed. "
            if setup and smart:
                result += "Choose Insertion → Universal Smart Return. "
            result += "Try the LeanKey microphone. Turn off ADB Debugging when finished."
        except SetupError as exc:
            result = str(exc)
            if task == "Uninstall":
                result += " Check the TV before retrying."
        except OSError:
            result = "Operation interrupted. Check local file access and the TV connection."
        except Exception:
            result = "Setup interrupted. Check the TV and retry. No API key was logged."
        finally:
            try:
                device.disconnect()
            except Exception:
                result += " Disconnect ADB manually."
            self.events.put(("done", result))


if __name__ == "__main__":
    window = tk.Tk()
    Setup(window)
    window.mainloop()
