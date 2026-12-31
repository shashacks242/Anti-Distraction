"""StudyLock for Windows: a study countdown that blocks apps and websites."""
import ctypes
import json
import os
import re
import subprocess
import sys
import time
from pathlib import Path

HOSTS = Path(os.environ.get("SystemRoot", r"C:\Windows")) / "System32/drivers/etc/hosts"
STATE = Path(os.environ.get("APPDATA", str(Path.home()))) / "studylock.json"
BEGIN, END = "# STUDYLOCK BEGIN", "# STUDYLOCK END"
DEFAULT_SITES = "instagram.com, facebook.com, x.com, snapchat.com, reddit.com, youtube.com"
DEFAULT_APPS = "Discord.exe, Telegram.exe, WhatsApp.exe, WhatsApp.Root.exe"
PROTECTED = {"explorer.exe", "python.exe", "pythonw.exe", "winlogon.exe",
             "csrss.exe", "svchost.exe", "services.exe", "lsass.exe"}


def split(text):
    return [item.strip() for item in text.split(",") if item.strip()]


def clean_site(text):
    site = re.sub(r"^https?://", "", text.strip().lower()).split("/")[0]
    site = site[4:] if site.startswith("www.") else site
    return site if re.fullmatch(r"[a-z0-9-]+(\.[a-z0-9-]+)+", site) else None


def without_block(text):
    pattern = rf"\r?\n?{BEGIN}.*?{END}\r?\n?"
    return re.sub(pattern, "\n", text, flags=re.S)


def set_hosts(sites):
    """Replace our section of the hosts file. An empty list removes it."""
    raw = HOSTS.read_bytes().decode("utf-8", "surrogateescape").replace("\r\n", "\n")
    text = without_block(raw).rstrip("\n") + "\n"
    if sites:
        lines = [f"{ip} {prefix}{site}"
                 for site in sites
                 for prefix in ("", "www.", "m.")
                 for ip in ("0.0.0.0", "::")]
        text += "\n".join([BEGIN, *lines, END]) + "\n"
    HOSTS.write_bytes(text.replace("\n", "\r\n").encode("utf-8", "surrogateescape"))
    if os.name == "nt":
        subprocess.run(["ipconfig", "/flushdns"], capture_output=True,
                       creationflags=subprocess.CREATE_NO_WINDOW)


def kill(apps):
    for app in apps:
        subprocess.run(["taskkill", "/F", "/T", "/IM", app], capture_output=True,
                       creationflags=subprocess.CREATE_NO_WINDOW)


def load():
    try:
        return json.loads(STATE.read_text())
    except (OSError, ValueError):
        return {}


def main():
    import tkinter as tk
    from tkinter import messagebox

    BG, CARD, TEXT, MUTED, ACCENT = "#0f1226", "#1b1f3b", "#f5f6ff", "#9aa0c3", "#7c5cff"
    FONT = "Segoe UI"
    state = load()
    root = tk.Tk()
    root.title("StudyLock")
    root.configure(bg=BG, padx=28, pady=18)
    root.resizable(False, False)

    tk.Label(root, text="StudyLock", font=(FONT, 20, "bold"), bg=BG, fg=TEXT).pack()
    status = tk.Label(root, font=(FONT, 10), bg=BG, fg=MUTED)
    status.pack()

    ring = tk.Canvas(root, width=230, height=230, bg=BG, highlightthickness=0)
    ring.pack(pady=8)
    ring.create_oval(15, 15, 215, 215, outline=CARD, width=14)
    arc = ring.create_arc(15, 15, 215, 215, start=90, extent=-359.9,
                          style="arc", outline=ACCENT, width=14)
    clock = ring.create_text(115, 115, font=(FONT, 28, "bold"), fill=TEXT)

    def show(left, total):
        ring.itemconfig(clock, text=f"{left // 3600:02}:{left // 60 % 60:02}:{left % 60:02}")
        ring.itemconfig(arc, extent=-359.9 * (left / total if total else 1))

    def flat(parent, text, command, bg=CARD, size=10):
        return tk.Button(parent, text=text, command=command, font=(FONT, size, "bold"),
                         bg=bg, fg=TEXT, activebackground=ACCENT, activeforeground=TEXT,
                         disabledforeground=MUTED, relief="flat", bd=0,
                         padx=14, pady=6, cursor="hand2")

    def field(label, value, width=52):
        tk.Label(root, text=label, font=(FONT, 9), bg=BG, fg=MUTED).pack(anchor="w", pady=(8, 2))
        entry = tk.Entry(root, width=width, font=(FONT, 10), bg=CARD, fg=TEXT,
                         insertbackground=TEXT, disabledbackground=CARD,
                         disabledforeground=MUTED, relief="flat")
        entry.insert(0, value)
        entry.pack(fill="x", ipady=6)
        return entry

    presets = tk.Frame(root, bg=BG)
    presets.pack()

    def pick(value):
        minutes.delete(0, "end")
        minutes.insert(0, str(value))
        show(value * 60, value * 60)

    chips = [flat(presets, f"{m} min", lambda m=m: pick(m)) for m in (25, 45, 60, 90)]
    for chip in chips:
        chip.pack(side="left", padx=4)

    minutes = field("Study time (minutes)", "60")
    apps = field("Apps to close (names from Task Manager > Details)",
                 state.get("apps", DEFAULT_APPS))
    sites = field("Websites to block", state.get("sites", DEFAULT_SITES))
    button = flat(root, "Start studying", None, bg=ACCENT, size=13)
    button.pack(fill="x", pady=(18, 4), ipady=4)

    def lock(active):
        for widget in (minutes, apps, sites, button, *chips):
            widget.config(state="disabled" if active else "normal")
        status.config(text="Stay focused. You can do this." if active
                      else "Pick a time and start focusing")

    def tick():
        left = int(state.get("end", 0) - time.time() + 0.999)
        if left > 0:
            show(left, state.get("total", left))
            kill(a for a in split(state["apps"]) if a.lower() not in PROTECTED)
            root.after(1000, tick)
            return
        show(0, 0)
        state["end"] = 0
        STATE.write_text(json.dumps(state))
        set_hosts([])
        lock(False)
        root.bell()
        messagebox.showinfo("StudyLock", "Session finished. Well done!")

    def start():
        value = minutes.get().strip()
        if not value.isdigit() or not 1 <= int(value) <= 720:
            messagebox.showerror("StudyLock", "Enter 1 to 720 minutes")
            return
        domains = [clean_site(s) for s in split(sites.get())]
        if None in domains:
            messagebox.showerror("StudyLock", "Check the website names, e.g. instagram.com")
            return
        if not messagebox.askyesno("StudyLock", "Selected apps will be force closed. "
                                   "Save your work first. Start now?"):
            return
        total = int(value) * 60
        state.update(end=time.time() + total, total=total, apps=apps.get(), sites=sites.get())
        STATE.write_text(json.dumps(state))
        set_hosts(domains)
        lock(True)
        tick()

    def close():
        if state.get("end", 0) > time.time():
            messagebox.showwarning("StudyLock", "Session running. Keep studying!")
        else:
            root.destroy()

    button.config(command=start)
    root.protocol("WM_DELETE_WINDOW", close)
    show(3600, 3600)
    lock(False)

    if state.get("end", 0) > time.time():  # resume after a restart
        set_hosts([d for d in map(clean_site, split(state["sites"])) if d])
        lock(True)
        tick()
    else:
        set_hosts([])  # clean up if the program was killed earlier

    root.mainloop()


if __name__ == "__main__":
    if os.name != "nt":
        sys.exit("This program is for Windows.")
    if not ctypes.windll.shell32.IsUserAnAdmin():  # hosts file needs admin rights
        ctypes.windll.shell32.ShellExecuteW(
            None, "runas", sys.executable,
            subprocess.list2cmdline([os.path.abspath(__file__)]), None, 1)
        sys.exit()
    main()
