# © Murr · https://github.com/vtstv
"""VoiceInputBridge setup for Linux and Windows. Portable settings exclude API keys."""
import os
import queue
import re
import shutil
import sys
import threading
import tkinter as tk
import webbrowser
from pathlib import Path
import local_state
from discovery import discover
import translations
from translations import tr
from tkinter import filedialog, ttk

from bridge import AMAZON_KEYBOARDS, APP, KB, Device, SetupError
from recovery import Record, check_permissions, uninstall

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
        translations.choose(translations.load_language())
        self.labels = []
        self.initial = "Use the same trusted network. Turn on ADB Debugging under Developer Options."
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
        header = tk.Frame(window, bg="#102639")
        header.pack(fill="x")
        self.locale = ttk.Combobox(header, values=list(translations.LANGUAGES), width=12, state="readonly")
        self.locale.pack(side="right", padx=(8, 24))
        self.locale.current(list(translations.LANGUAGES.values()).index(translations.language))
        self.locale.bind("<<ComboboxSelected>>", self.localize)
        tk.Label(header, text="Language", bg="#102639", fg="white").pack(side="right")
        tk.Label(header, text="VoiceInputBridge", bg="#102639", fg="#69e6c1",
                 font=("Segoe UI", 19, "bold"), anchor="w", padx=24, pady=14).pack(fill="x")
        box = ttk.Frame(window, padding=(24, 16))
        box.pack(fill="both", expand=True)
        box.columnconfigure(1, weight=1)
        self.ip, self.adb, self.app, self.lean, self.key = [tk.StringVar() for _ in range(5)]
        self.adb.set(locate_adb())
        self.bundled = locate_app() if FROZEN else ""
        self.app.set("Included release APK" if self.bundled else locate_app())
        self.smart = tk.BooleanVar(value=True)
        self.amazon = tk.BooleanVar(value=False)
        self.lean_smart_choice = None
        self.provider = tk.StringVar(value="GroqCloud")
        self.action = tk.StringVar(value="Install and configure")
        self.note = tk.StringVar(value=self.initial)
        saved = local_state.read()
        for name in ("ip", "provider", "smart"):
            if name in saved:
                getattr(self, name).set(saved[name])
        for name in ("adb", "app", "lean"):
            if name == "app" and self.bundled:
                continue
            if name in saved and Path(saved[name]).is_file():
                getattr(self, name).set(saved[name])
        self.action.set(saved.get("task", local_state.TASKS[0]))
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
                    file = filedialog.askopenfilename(title=tr(text), filetypes=[
                        (tr("Android package"), "*.apk") if var != self.adb else ("Android Debug Bridge", ADB)])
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
            if row == 1:
                self.tasks = values
                self.task_menu = menu
                menu.configure(textvariable="")
                menu.bind("<<ComboboxSelected>>", lambda _: self.action.set(values[menu.current()]))

        ip = field(0, "Fire TV IP address", self.ip)
        ip.grid_configure(columnspan=1)
        ip.focus_set()
        self.find = ttk.Button(box, text="Find Fire TV", command=self.search)
        self.find.grid(row=0, column=2, padx=(8, 0), sticky="ew")
        choice(1, "Task", self.action, local_state.TASKS)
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
        modes = ttk.Frame(box)
        modes.grid(row=8, column=0, columnspan=3, sticky="w", pady=7)
        self.amazon_button = ttk.Checkbutton(modes, text="Use Amazon keyboard (beta)",
                                             variable=self.amazon, command=self.select_keyboard_mode)
        self.amazon_button.pack(anchor="w", pady=(0, 3))
        self.smart_button = ttk.Checkbutton(modes, text="Enable Smart Return accessibility access",
                                            variable=self.smart)
        self.smart_button.pack(anchor="w")
        self.fields.extend((self.amazon_button, self.smart_button))
        ttk.Label(box, textvariable=self.note, wraplength=540, foreground="#245d70",
                  justify="left").grid(row=9, column=0, columnspan=3, sticky="ew", pady=9)
        self.undo = ttk.Button(box, text="Restore settings", command=lambda: self.start(True))
        self.undo.grid(row=10, column=0, sticky="w")
        self.go = ttk.Button(box, text="Continue", style="Main.TButton", command=self.start)
        self.go.grid(row=10, column=1, columnspan=2, sticky="ew", padx=(8, 0))
        self.key_label = box.grid_slaves(row=7, column=0)[0]
        self.key_options = [widget for row in (6, 7) for widget in box.grid_slaves(row=row)]
        self.install_options = [widget for row in (3, 4, 5, 8) for widget in box.grid_slaves(row=row)]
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

        self.capture_labels(window)
        self.localize()

    def save_profile(self):
        try:
            local_state.save(dict(ip=self.ip.get().strip(), provider=self.provider.get(),
                                  adb=self.adb.get(), app="" if self.bundled else self.app.get(),
                                  lean=self.lean.get(), smart=self.smart.get(), task=self.action.get()))
            return True
        except OSError:
            self.note.set(tr("Cannot save settings next to the installer. Move it to a writable folder."))
            return False

    def search(self):
        if self.busy:
            return
        self.busy = True
        self.enable()
        self.note.set(tr("Searching the local network…"))

        def worker():
            try:
                devices = discover()
            except (OSError, ValueError):
                devices = []
            self.events.put(("devices", devices))

        threading.Thread(target=worker, daemon=True).start()

    def show_devices(self, devices):
        self.busy = False
        self.enable()
        if not devices:
            self.note.set(tr("No devices replied. Check the network or enter the IP address manually."))
            return
        if len(devices) == 1 and devices[0][1] == "Fire TV":
            self.ip.set(devices[0][0])
        else:
            dialog = tk.Toplevel(self.window)
            dialog.title(tr("Find Fire TV"))
            dialog.transient(self.window)
            frame = ttk.Frame(dialog, padding=16)
            frame.pack()
            ttk.Label(frame, text=tr("Select your device. DIAL candidates may be other TVs.")).pack()
            items = ttk.Combobox(frame, state="readonly", width=42,
                                 values=[f"{label}    {addr}" for addr, label in devices])
            items.current(0)
            items.pack(pady=12)

            def select_device():
                self.ip.set(devices[items.current()][0])
                dialog.destroy()

            ttk.Button(frame, text=tr("Continue"), command=select_device).pack(side="right")
            ttk.Button(frame, text=tr("Cancel"), command=dialog.destroy).pack(side="left")
            dialog.bind("<Escape>", lambda _: dialog.destroy())
            dialog.grab_set()
            items.focus_set()
            self.window.wait_window(dialog)
        self.select_task()
        self.save_profile()

    def capture_labels(self, parent):
        for widget in parent.winfo_children():
            if isinstance(widget, (tk.Label, ttk.Label, ttk.Button, ttk.Checkbutton)):
                text = widget.cget("text")
                if text in translations.MESSAGES and not widget.cget("textvariable"):
                    self.labels.append((widget, text))
            self.capture_labels(widget)

    def localize(self, event=None):
        code = translations.LANGUAGES[self.locale.get()]
        try:
            translations.choose(code, persist=event is not None)
        except OSError:
            self.window.bell()
        self.window.title("VoiceInputBridge  |  " + tr("Fire TV setup"))
        for widget, text in self.labels:
            widget.configure(text=tr(text))
        self.task_menu.configure(values=[tr(task) for task in self.tasks])
        self.task_menu.current(self.tasks.index(self.action.get()))
        if self.bundled:
            self.app.set(tr("Included release APK"))
        self.select_task()
        if self.action.get() == "Install and configure":
            self.note.set(tr(self.initial))

    def select_task(self, *_):
        self.enable()
        self.note.set({
            "Check permissions": tr("Check both apps first. Repair requires confirmation. No APK or API key needed."),
            "Uninstall": tr("Review removal before confirming. The app and its saved keys will be deleted. No APK is needed."),
            "Update only": tr("Keep your keys, keyboard and service settings."),
            "Update API key": tr("Choose the provider and enter a new key. No APK or permission changes are needed."),
            "Install and configure": tr("Choose trusted APKs. A recovery record will be saved on this computer."),
        }[self.action.get()])

    def select_keyboard_mode(self):
        if self.amazon.get():
            self.lean_smart_choice = self.smart.get()
            self.smart.set(True)
        elif self.lean_smart_choice is not None:
            self.smart.set(self.lean_smart_choice)
            self.lean_smart_choice = None
        self.enable()

    def enable(self):
        for item in self.fields + [self.go, self.locale, self.find]:
            item.state(["disabled" if self.busy else "!disabled"])
        self.undo.state(["!disabled" if self.previous and self.previous.undo and not self.busy
                         else "disabled"])
        checking = self.action.get() == "Check permissions"
        removing = self.action.get() == "Uninstall"
        key_only = self.action.get() == "Update API key"
        self.key_label.configure(text=tr("New API key") if key_only else tr("API key (optional)"))
        for widget in self.key_options:
            if checking:
                widget.grid_remove()
            else:
                widget.grid()
        for widget in self.install_options:
            if key_only or checking:
                widget.grid_remove()
            else:
                widget.grid()
        self.go.configure(text=tr("Check permissions") if checking else tr("Review removal") if removing else
                          tr("Update API key") if key_only else tr("Continue"))
        if key_only or checking:
            self.undo.grid_remove()
        else:
            self.undo.grid()
        if self.bundled:
            for item in self.fields[4:6]:
                item.state(["disabled"])
        if removing or checking:
            self.key.set("")
            for item in self.fields[4:]:
                item.state(["disabled"])
        if self.action.get() == "Update only":
            self.key.set("")
            self.key_entry.state(["disabled"])
        if self.action.get() != "Install and configure" or self.busy:
            self.amazon_button.state(["disabled"])
            self.smart_button.state(["disabled"])
        elif self.amazon.get():
            self.smart_button.state(["disabled"])

    def exit(self):
        if not self.busy:
            self.key.set("")
            if not self.save_profile():
                if not self.ask("VoiceInputBridge", self.note.get() + "\n\n" + tr("Close without saving?")):
                    return
            self.window.destroy()
        else:
            self.note.set(tr("Wait for the current step to finish before closing."))

    def poll(self):
        while not self.events.empty():
            kind, value = self.events.get()
            if kind == "devices":
                self.show_devices(value)
            elif kind == "confirm":
                question, answer = value
                answer.put(self.ask("VoiceInputBridge", question))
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
                self.note.set(tr("Extract Platform Tools and browse to the adb executable."))
                return
            try:
                device = Device(self.adb.get(), self.ip.get())
            except SetupError as e:
                self.note.set(str(e))
                return
        task = "Restore" if restore else self.action.get()
        key = "" if task in ("Restore", "Update only", "Uninstall", "Check permissions") else self.key.get().strip()
        if task == "Update API key" and not key:
            self.note.set(tr("Enter an API key first."))
            return
        if key and (not re.fullmatch(r"[!-~]{12,256}", key)
                    or key.startswith("gsk_") != (self.provider.get() == "GroqCloud")):
            self.note.set(tr("Check the API key and provider."))
            return
        if key:
            try:
                import cryptography
            except ImportError:
                self.note.set(tr("Key transfer requires Python cryptography. You can enter the key on TV instead."))
                return
        if not restore and not self.save_profile():
            return
        self.key.set("")
        self.busy = True
        self.enable()
        path = self.bundled or self.app.get()
        args = (device, task, path, self.lean.get(), self.smart.get(), self.provider.get(), key, self.amazon.get())
        threading.Thread(target=self.worker, args=args, daemon=True).start()

    def ask(self, title, question):
        dialog = tk.Toplevel(self.window)
        dialog.withdraw()
        dialog.title(title)
        dialog.transient(self.window)
        frame = ttk.Frame(dialog, padding=20)
        frame.pack(fill="both", expand=True)
        ttk.Label(frame, text=question, wraplength=480, justify="left").pack(pady=(0, 16))
        answer = tk.BooleanVar(value=False)

        def finish(accepted):
            answer.set(accepted)
            dialog.destroy()

        no = ttk.Button(frame, text=tr("No"), command=lambda: finish(False))
        no.pack(side="right")
        yes = ttk.Button(frame, text=tr("Yes"), command=lambda: finish(True))
        yes.pack(side="right", padx=8)
        for button in (no, yes):
            button.bind("<Return>", lambda e: e.widget.invoke())
        dialog.bind("<Escape>", lambda _: finish(False))
        dialog.update_idletasks()
        x = self.window.winfo_rootx() + (self.window.winfo_width() - dialog.winfo_reqwidth()) // 2
        y = self.window.winfo_rooty() + (self.window.winfo_height() - dialog.winfo_reqheight()) // 2
        dialog.geometry(f"+{max(x, 0)}+{max(y, 0)}")
        dialog.deiconify()
        dialog.wait_visibility()
        dialog.grab_set()
        no.focus_set()
        self.window.wait_window(dialog)
        return answer.get()

    def confirm_restore(self):
        return self.ask(tr("Restore settings"),
            tr("Restore the last keyboard, recognition and accessibility selections on this TV? "
            "Apps, permissions and saved keys will remain."))

    def worker(self, device, task, app, lean, smart, provider, key, amazon=False):
        result = tr("Setup stopped. Check the TV and try again.")
        try:
            self.status(tr("Connecting… Approve the debugging prompt on Fire TV."))
            model = device.connect()
            model = f"{model} ({device.serial.split(':')[0]})"
            if task == "Check permissions":
                self.status(tr("Check permissions"))
                result = check_permissions(device, model, self.confirm)
                return
            if task == "Uninstall":
                self.status(tr("Checking the TV and local setup record…"))
                result = uninstall(device, model, self.confirm)
                if result != tr("Uninstall cancelled. No changes were made.") and self.previous and self.previous.serial == device.serial:
                    self.previous = None
                return
            if task == "Restore":
                device.restore()
                result = tr("Previous selections restored. Apps and permissions were kept.")
                return
            setup = task == "Install and configure"
            amazon = setup and amazon
            if amazon and device.setting("default_input_method") not in AMAZON_KEYBOARDS:
                raise SetupError(tr("Select the Amazon keyboard on Fire TV before using this setup option."))
            missing = setup and not amazon and not device.installed(KB)
            if missing and not lean:
                raise SetupError(tr("LeanKey is missing. Download its APK and select it with Browse."))
            if not setup and not device.installed(APP):
                raise SetupError(tr("Install VoiceInputBridge first."))
            details = tr("{task} on {model}?").format(task=tr(task), model=model)
            if task == "Update API key":
                details = tr("Save a new {provider} key on {model}? Confirm the code and replacement on the TV.").format(
                    provider=provider, model=model)
            if setup:
                if amazon:
                    details += tr("\n\nKeep the Amazon keyboard and recognition service. Grant VoiceInputBridge microphone and Smart Return accessibility access. The beta session is started manually on the TV.")
                else:
                    details += (tr("\n\nSelect LeanKey and VoiceInputBridge as defaults. Grant microphone "
                                "and requested LeanKey storage access. Use only trusted APKs."))
                if smart or amazon:
                    details += tr("\n\nSmart Return can inspect fields and navigate windows.")
            if not self.confirm(details):
                result = tr("Cancelled. No changes were made.")
                return
            if setup:
                device.record = Record.begin(device)
            if setup or task == "Update only":
                self.status(tr("Installing the selected APKs…"))
                device.install(app, APP)
                if setup:
                    device.record.installed(device, APP)
                if missing:
                    device.install(lean, KB)
                    device.record.installed(device, KB)
            if setup:
                self.status(tr("Checking permissions and current services…"))
                if not self.previous or not self.previous.undo or self.previous.serial != device.serial:
                    self.previous = device
                else:
                    device.undo = self.previous.undo
                checkpoint = len(device.undo)
                try:
                    if amazon:
                        device.configure_amazon()
                    else:
                        device.configure(smart)
                except Exception:
                    if len(device.undo) > checkpoint:
                        try:
                            device.restore(checkpoint)
                        except Exception:
                            raise SetupError(tr("Setup interrupted. Use Restore settings or check the TV."))
                    raise
            if key:
                self.status(tr("Waiting for the TV pairing code…"))
                device.pair(provider, key, lambda code: self.confirm(
                    tr("Does the TV show {code}?\n\nChoose Yes only if the codes match.").format(code=code)),
                    self.status)
            else:
                device.shell("am", "start", "-n", APP + "/.Home")
            if task == "Update API key":
                result = tr("{provider} key saved on Fire TV. Test voice recognition on the TV.").format(
                    provider=provider)
                return
            result = tr("Done. ")
            if setup and not key:
                result += tr("Save your API key on the TV if needed. ")
            if setup and amazon:
                result += tr("Enable Amazon keyboard readiness on Fire TV. Turn off ADB Debugging when finished.")
            else:
                if setup and smart:
                    result += tr("Choose Insertion → Universal Smart Return. ")
                if setup:
                    result += tr("Try the LeanKey microphone. Turn off ADB Debugging when finished.")
                else:
                    result += tr("Turn off ADB Debugging when finished.")
        except SetupError as exc:
            result = str(exc)
            if task == "Uninstall":
                result += tr(" Check the TV before retrying.")
        except OSError:
            result = tr("Operation interrupted. Check local file access and the TV connection.")
        except Exception:
            result = tr("Setup interrupted. Check the TV and retry. No API key was logged.")
        finally:
            try:
                device.disconnect()
            except Exception:
                result += tr(" Disconnect ADB manually.")
            self.events.put(("done", result))


if __name__ == "__main__":
    window = tk.Tk()
    Setup(window)
    window.mainloop()
