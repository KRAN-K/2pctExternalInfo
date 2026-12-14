# 2%SDinfo v1.14

A single-file Windows tool (Python 3.9+, standard library only) that checks micro SD cards and USB drives, and can recover accidentally deleted files.

- **Card info:** label, filesystem, size, serial, model, firmware, bus type, sector sizes, partition style, health, write-protect.
- **Integrity test:** H2testw-style write and read-back of unique data. Detects fake capacity, bad blocks and silent corruption.
- **Speed test:** sequential MB/s, random 4K IOPS, write stall detection.
- **Stability score:** 0-100 with a verdict.
- **Devices panel and dark mode:** the right side lists every disk and volume live; click one to select it in all tabs. Five themes (Light, Black, Gray, Crimson Eclipse, Deep Ocean, Violet Haze) from a dropdown, remembered between launches.
- **Pi (Raspberry Pi Imager equivalent):** live OS list from Raspberry Pi's servers filtered by Pi model, download with SHA-256 check, write + verify, and first-boot setup (hostname, user, Wi-Fi, SSH, time zone, keyboard, SPI/I2C) as cloud-init or firstrun.sh.
- **Partitions (AOMEI-style):** disk map, format (including FAT32 above 32 GB), create, delete, resize NTFS, label, drive letter, initialize MBR/GPT, clean, wipe, eject. Removable/USB/SD disks only.
- **Eject:** button and right-click menu in the devices panel.
- **Disk Imager:** read a card to an image, write an image to a card with verification, compare, and hash (MD5, SHA-1, SHA-256), with safety locks.
- **Recover deleted files:** read-only signature carving for JPG, PNG, GIF, BMP, PDF, DOCX/XLSX/PPTX, ZIP, MP4/MOV/HEIC, WAV/AVI, 7z and SQLite.

See [MANUAL.md](MANUAL.md) for the full installation and usage guide.

![2%SDinfo](assets/2pctSDinfo_icon.png)

Icon files (PNG and .ico, for shortcuts) are in the `assets` folder.

## Quick start

Double-click **`2pctSDinfo_v1.15.py`** (needs Python 3.9+ with Tkinter, from python.org with "Add to PATH" ticked). The console hides itself and Windows asks for administrator rights, which recovery and the imager need.

Or from a terminal:

```
python 2pctSDinfo_v1.15.py
```

Add `--no-admin` to skip the administrator prompt.

Command line:

```
python 2pctSDinfo_v1.15.py --cli E:\ --mode quick --report report.txt
python 2pctSDinfo_v1.15.py --image E:\ D:\Claude\card.img
python 2pctSDinfo_v1.15.py --recover D:\Claude\card.img --out D:\Claude\Recovered
python 2pctSDinfo_v1.15.py --format E:\ --fs FAT32 --label MYCARD
python 2pctSDinfo_v1.15.py --eject E:\
python 2pctSDinfo_v1.15.py --validate E:\ --samples 2304
```

## Versions

Versions are written v1.0, v1.1, v1.2, v1.3 ... The current file is `2pctSDinfo_v1.15.py`. To release a new version: change `APP_VERSION`, add an entry at the top of `CHANGELOG` (it appears on the About tab), rename the file to match, and update the docs. Extra About-tab sections can be added to `ABOUT_EXTRA`.

| Version | Highlights |
|---|---|
| v1.15 | All text selectable / copyable; OS Check recognises Windows |
| v1.14 | OS Check tab (what OS is on a card / image) |
| v1.13 | Linux / Raspberry Pi OS support + install_pi.sh |
| v1.12 | New Validate tab (ValiDrive-style fake-capacity check with colour map, backup and restore); `--validate` CLI |
| v1.11 | Partitions tab: Set Disk Online / Offline; offline marker and right-click entries in the devices panel |
| v1.10 | Pi tab: SSH key box fills from GitHub or this PC's key |
| v1.9.1 | Fix: Format / Delete confirmation on partitions without a drive letter |
| v1.9 | Pi tab: Android-based systems folder (Android / LineageOS / AOSP / Bass OS / KonstaKANG / emteria) |
| v1.8 | New icon; Pi tab: Update list now button and your own OS list |
| v1.7 | New Pi tab: Raspberry Pi OS list, download, write, first-boot setup |
| v1.6 | Themes renamed (Black, Gray) with a lighter Gray, new Violet Haze |
| v1.5 | Partitions tab (format, create, delete, resize, wipe), FAT32 above 32 GB, Eject |
| v1.4 | Theme dropdown: Dark Gray, Crimson Eclipse (black and red), Deep Ocean |
| v1.3 | Renamed 2%SDinfo, About tab, dark mode, live devices panel |
| v1.2 | Disk Imager (read, write, verify, hash) with safety locks |
| v1.1 | Deleted-file recovery |
| v1.0 | Card info, integrity and speed tests, stability score |

## Tests

`tests/make_test_image.py` builds a disk image containing 10 real files of different types among random data. Run the recovery against it and compare hashes to verify carving.

## Warning

If you want to recover deleted files, stop using the card first and do not run the integrity test. It writes to free space and can overwrite deleted data.


## Standalone .exe

Run `build_exe.bat` on a Windows PC (needs Python once). It uses PyInstaller to make `dist\2pctSDinfo.exe`: a single file that needs no Python, asks for administrator rights on start, and uses the emblem icon. Unsigned exes that touch raw disks are sometimes flagged by antivirus; add an exception if that happens.


## Android app (root)

`android/` holds an Android app (needs a rooted phone/tablet): lists removable SD cards / USB drives, Validate (same fake-capacity check as the Windows tab, with backup and restore), read-speed test, and write / verify / read image files. Build with `gradle -p android :app:assembleDebug` or let the GitHub Action "Build Android APK" produce `app-debug.apk`. Unmount the drive in Android's storage settings before testing it. Internal storage and anything holding /data or /system is refused.


## Raspberry Pi OS / Linux

Copy `2pctSDinfo_v1.15.py`, `install_pi.sh` and the `assets` folder to the Pi, then run `sudo bash install_pi.sh`. It installs the needed packages (python3-tk, parted, udisks2 ...), puts the program in `/opt/2pctsdinfo`, adds the menu entry *Accessories > 2%SDinfo* and the command `2pctsdinfo`. Remove it with `sudo bash install_pi.sh --uninstall`.

On Linux the program asks for the administrator password (pkexec) because raw disk access needs it. Works: device list, Test & Info, Recover, Disk Imager, Validate, Pi tab, eject, and the CLI (`--validate /dev/sdb`, `--write-image`, ...). Not available yet: the Partitions tab (use GParted). Disks that hold `/` or `/boot` are protected, and a card's partitions are unmounted before raw writes. Tested here against a real Linux block device (loop) for Validate and image write/verify; not yet tested on a Pi 5 with real SD cards.


## 2%SDinfo Lite (single HTML page)

Open `2pctSDinfo_lite.html` in Chrome or Edge - no install. It has a file-based fill test (H2testw style, on a mounted drive), a Raspberry Pi first-boot setup builder (writes `user-data` / `network-config` or `firstrun.sh` straight onto the card's boot drive, or downloads them), a file hash tool and download links. It cannot touch raw disks or write images; use the full program for that.


## Downloads

`downloads/2pctSDinfo_all_v1.15.zip` has everything (program, exe builder, Pi installer, Lite HTML, Android APK, docs). The APK is also at `downloads/2pctSDinfo_android_v1.0.apk`.
