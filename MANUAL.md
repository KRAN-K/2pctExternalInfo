# 2%SDinfo v1.9: Installation and User Manual

For `2pctSDinfo_v1.15.py` on Windows 10/11. Tests micro SD cards and USB drives for real capacity, integrity, speed and stability, and recovers accidentally deleted files.

## 1. What you need

- Windows 10 or 11
- A micro SD card and a reader, or a USB drive
- Python 3.9 or newer
- `2pctSDinfo_v1.15.py`
- A backup of the card before running the Full test

## 2. Installation

1. **Check Python:** press Win+R, type `cmd`, run `python --version`. If it shows 3.9 or higher, skip to step 3.
2. **Install Python:** download from python.org/downloads. On the first screen tick **Add python.exe to PATH**, click Install Now, then confirm with `python --version` in a new Command Prompt. Tkinter is included.
3. **Place the file:** create `D:\Claude` and copy `2pctSDinfo_v1.15.py` into it.
4. **Start it by double-clicking `2pctSDinfo_v1.15.py`.** The console window hides itself, and Windows asks for administrator rights (needed for recovery and the imager). Click **Yes**. If you click No, the Test tab still works but recovery and imaging will say access denied.
   - If double-clicking opens the file in an editor, right-click it, choose Open with, then Python (tick Always use this app).
   - Manual start from a terminal: `python 2pctSDinfo_v1.15.py` (add `--no-admin` to skip the administrator prompt).
5. Optional: right-click `2pctSDinfo_v1.15.py`, Send to, Desktop (create shortcut).

## 3. Preparing the card

1. Insert the card and wait for a drive letter (for example `E:`).
2. Close programs that use it.
3. Make sure the lock switch is not locked.
4. Use a reader plugged directly into the PC, not through a hub.

## 3a. The window: devices panel and dark mode

- **Available devices (right side):** lists every disk and volume in the PC with bus type, free space and size, and updates by itself every few seconds when you insert or remove a card. **Green** is a removable or USB disk (safe to write), **red** is your system disk. Click a device and it becomes the selected device in all tabs. **Refresh now** forces an update.
- **Theme:** use the **Theme** dropdown at the top right of the devices panel. Choices: **Light**, **Black**, **Gray** (a lighter gray), **Crimson Eclipse** (black and red), **Deep Ocean** (navy and cyan) and **Violet Haze** (purple). Your choice is remembered in `.2pctsdinfo.json` in your user folder.

## 4. Test and Info tab

1. Select the card in the **Card / drive** list (removable drives first). Click Refresh after inserting.
2. Click **Card info only** to see label, filesystem, sizes, serials, model, firmware, bus type, sector sizes, partition style, health and write-protect state.
3. Choose a mode:

| Mode | Writes | Time | Finds |
|---|---|---|---|
| Quick | 512 MB of free space | 1-5 minutes | Bad cards, corruption, stalls, speed |
| Full | All free space | Minutes to hours | Everything in Quick plus fake capacity |

4. Click **Start test**. Phases: Writing, Verifying, random 4K. Do not remove the card. **Stop** ends it and removes the test files.
5. Click **Save report...** to keep the result.

USB flash drives work the same way. Ignore the SD speed class line for USB drives.

## 4a. About tab and versions

The **About** tab shows the program name and version, Python and Windows details, whether it is running as administrator, where the script and settings file are, and the full version history. **Copy diagnostics** puts those details on the clipboard so you can paste them when asking for help. **Open project page** opens the GitHub page.

Versions are written v1.0, v1.1, v1.2, v1.3, v1.4, v1.5, v1.9 and so on. The version appears in the window title, in saved reports, in the script's file name (`2pctSDinfo_v1.15.py`) and with `--version`.

## 5. Safety notes

- The test only writes into free space and never changes existing files.
- Test files are named `SDCHK_*.bin` and deleted when the test ends, fails or is stopped. Delete leftovers manually if the program crashed.
- A Full test writes the card heavily. Back up first if the data matters.
- **If you want to recover deleted files, do not run the test.** It writes into the space where deleted files live.

## 6. Reading the results

| Line | Meaning |
|---|---|
| Bad blocks | 1 MB blocks that did not match. Should be 0 |
| Sequential write / read | Large-file speed in MB/s |
| Random 4K write / read | Small-file IOPS. Read is often cache-inflated |
| Write stalls | 1 MB writes slower than 0.5 s. Should be 0 |
| Speed variability | Below about 25% is healthy |

| Score | Verdict | Action |
|---|---|---|
| 90-100 | EXCELLENT, stable | Safe to use |
| 75-89 | GOOD, stable | Safe for normal use |
| 55-74 | FAIR | Non-critical data only |
| below 55 | POOR | Do not trust |
| 0, bad blocks | FAILING, DATA CORRUPTION | Replace |
| 0, wrap-around | FAKE CAPACITY | Return or discard. The report estimates the real size |

## 7. Recovering accidentally deleted files

The **Recover deleted files** tab scans the card read-only and rebuilds deleted files from their internal signatures.

### Do this first

1. **Stop using the card immediately.** New writes can permanently overwrite deleted files.
2. **Do not format** the card and **do not run the test**.
3. Put the card in a PC reader.
4. Start the program (double-click `2pctSDinfo_v1.15.py`) and click **Yes** on the administrator prompt. Raw card reads need admin rights.

### Steps

1. Open the **Recover deleted files** tab.
2. Choose the card as **Source**, or click **Use image file...** to use a saved image.
3. Choose **Save recovered to** on a **different drive** (default `D:\Claude\Recovered`). The program refuses to save onto the card.
4. Tick the file groups you want.
5. Leave **Skip files that still exist on the card** ticked to get only deleted files.
6. Optional and safest: click **Make disk image first**, save the image on another drive, then recover from it.
7. Click **Scan and recover**.
8. Open the output folder. Files are sorted by group, and `recovery_report.csv` lists each file.

### Supported types

| Group | Types |
|---|---|
| Photos | JPG, PNG, GIF, BMP |
| Documents | PDF, DOCX, XLSX, PPTX, ODT, ZIP, APK |
| Video | MP4, MOV, HEIC, 3GP, M4A |
| Audio/Video | WAV, AVI |
| Other | 7z, SQLite |

### Limits

- File names and folders are lost. Files are named like `rec_00012_at340MB.jpg`.
- Overwritten data is gone for good.
- Fragmented files may fail. Files that cannot be validated are skipped.
- A quick format usually leaves data in place. A full format or secure erase does not.
- For failing cards, make an image first. Unreadable areas are zero-filled.
- Hardware-encrypted or physically dead cards cannot be recovered.

## 8. Disk Imager tab (like Win32 Disk Imager)

Read a whole card to an image file, write an image back to a card (for example a Raspberry Pi OS image), verify, and hash.

**Safety rules built in**
- Only removable, USB and SD disks can be written. Your system and boot disks are refused.
- You must type the card's drive letter to confirm a write.
- An image larger than the card is refused before anything is written.
- Volumes on the card are locked and dismounted before writing. Close Explorer windows on the card first.

**Read card to image (backup)**
1. Choose the **Device**, then click **Save as...** and pick a file on a different drive.
2. Leave **Read whole disk** ticked to copy every partition (needed for Pi cards). Untick it to copy only the selected volume.
3. Click **Read card to image**. Unreadable areas are zero-filled and counted.

**Write image to card (flash)**
1. Click **Open...** and pick the `.img`, `.iso`, `.bin` or `.dd` file. Compressed files (`.zip`, `.xz`, `.gz`) must be extracted first.
2. Choose the **Device**. Check the drive letter and size twice.
3. Leave **Verify after write** ticked.
4. Click **Write image to card**, read the warning, type the drive letter and confirm.
5. When it finishes, Windows may ask to format the new partitions. Click Cancel. Eject the card.

**Verify:** compares the image with the card and reports the first differing sector. A failure on a fresh write often means a faulty or fake card; run the Test tab.

**Hash image:** shows MD5, SHA-1 and SHA-256 so you can compare with the download page.

Command line:

```
python 2pctSDinfo_v1.15.py --image E:\ D:\Claude\card.img --whole-disk
python 2pctSDinfo_v1.15.py --write-image D:\Claude\pi.img E:\
python 2pctSDinfo_v1.15.py --verify D:\Claude\pi.img E:\
python 2pctSDinfo_v1.15.py --hash D:\Claude\pi.img
```

Add `--yes` to skip the typed confirmation and `--no-verify` to skip verification after a write.

## 9. Partitions tab (AOMEI-style) and Eject

### Eject
- In the devices panel, click a disk or volume and press **Eject**, or right-click it and choose **Eject**. The program asks the device to disconnect, waits until its drive letters disappear, and tells you when it is safe to unplug. If Windows will not release it, the disk is taken offline instead. If something is still using the drive you get a message: close Explorer windows and backup programs, then try again.
- Only removable, USB and SD disks can be ejected. Your system and internal disks are refused.
- The same thing is on the Partitions tab as **Eject Disk**, and on the command line as `--eject E:`.

### The Partitions tab
1. Pick the **Disk** at the top (it follows whatever you click in the devices panel). The header shows size, MBR/GPT, online state and **SAFE TO MODIFY** or **PROTECTED**.
2. The **disk map** shows every partition as a colored block sized to scale, with **Unallocated** space in between. Click a block, or a row in the list below it, to select it.
3. Use the buttons on the left:

| Button | What it does |
|---|---|
| Format Partition | Erase and format as FAT32, exFAT or NTFS, with a label, a cluster size and quick or full format |
| Delete Partition | Remove the partition and its data |
| Create Partition | In selected unallocated space: choose size, file system, label and cluster size |
| Resize Partition | Shrink or grow an NTFS partition within the range Windows allows |
| Change Label | Rename the volume |
| Change Drive Letter | Pick a free letter |
| Initialize Disk | Give an empty, uninitialized disk an MBR or GPT partition table |
| Clean Disk | Remove all partitions and the partition table (quick) |
| Wipe Disk | Overwrite the whole disk with zeros (slow, cannot be undone) |
| Eject Disk | Safely remove the device |

4. Destructive actions ask you to type the drive letter, partition number or disk number to confirm. Progress and results appear in the log under the list.

### FAT32 on cards larger than 32 GB
Windows refuses to format a volume above 32 GB as FAT32. When you choose FAT32 for a bigger partition, the program uses its own formatter (32 KB clusters by default for cards above 32 GB, which is what Windows would use). Quick format only. Some devices that need FAT32 (older cameras, dash cams, some consoles) are happy with this; others only accept up to 32 GB, so check the device manual. The formatter was checked against the Linux `fsck.fat` tool for sizes from 100 MB to 70 GiB.

### Limits
- Protected disks (system and internal) are shown but every operation is disabled.
- Windows can only resize NTFS partitions. For FAT32 or exFAT, back up, delete and create again.
- Operations run one at a time and take effect immediately. There is no pending-changes queue or undo as in AOMEI, so read each confirmation.
- Merging, splitting, moving and converting partitions without data loss are not included.

## 9a. Pi tab (Raspberry Pi Imager equivalent)

Writes Raspberry Pi OS (or any image in Raspberry Pi's list) to a card and sets it up for first boot. Needs internet.

1. Open the **Pi** tab. The list loads automatically from Raspberry Pi's servers (the same repository file the official Imager uses), so new releases appear without updating this program. If the main server is unreachable it tries mirrors, then the last saved copy.
2. Pick your **Raspberry Pi model** to hide images that do not suit it (or leave "No filtering").
3. Pick an operating system. Folders (for example "Raspberry Pi OS (other)") open with the arrow. To use a file you already have, click **Use own image file...** (.img, .xz, .gz, .zip).
4. Pick the **Storage** (your SD card). System and internal disks are refused.
5. Fill in **First-boot setup** if you want it: hostname, username and password, Wi-Fi name / password / country, time zone, keyboard, SSH (password login and/or a public key), and SPI / I2C / Serial / 1-Wire. Passwords are never saved to disk by this program; everything else is remembered.
6. Click **Download and write to card**, type the drive letter to confirm. The program downloads the image (resumes if interrupted), checks its SHA-256, unpacks it, writes it, reads it back, then writes the setup files onto the card's boot partition.
7. Click **Eject** on the right, put the card in the Pi.

**Apply setup only** adds the setup to a card that is already written: select the card's boot drive (the small FAT32 one containing `cmdline.txt`) as Storage.

Online / Offline (Partitions tab)
- **Set Disk Offline...** hides the whole disk from Windows, like Disk Management's Offline: its drive letters vanish and no program can read or write it until you click **Set Disk Online**. Handy to protect a card, or to stop Windows prompting to format a Linux/Pi card. The devices panel marks it "(offline)", and its right-click menu has **Set offline / online**.
- While a disk is offline, Format, Delete, Clean, Wipe and similar buttons are switched off. Only removable / USB / SD disks can be switched; your system disk is protected.
- If a disk comes back online "read-only", check the lock switch on the SD card or adapter.

SSH keys
- Next to the **SSH public key** box, **From GitHub...** asks for a GitHub user name and downloads that account's public keys from `https://github.com/<name>.keys` (add a key at github.com/settings/keys first if the account has none). **This PC's key** reads `.ssh\id_ed25519.pub` in your user folder, or creates a new key pair if you have none (needs the Windows "OpenSSH Client" feature). Keep the matching private file (no `.pub`) safe; you log in to the Pi with it.
- You can use a key with no password: enter a username, leave Password empty and fill the key (password login is then off).

Android on a Raspberry Pi
- Open the **Android-based systems (all)** folder. It collects every Android / LineageOS / AOSP / Bass OS image found in Raspberry Pi's own list (these download and write directly, like any other OS), plus project pages for KonstaKANG (AOSP, LineageOS, Android TV for Pi 4 and Pi 5) and emteria.OS.
- The KonstaKANG and emteria entries are on the project's web page, because their file-host links change with every build. Select one, click **Open download page**, save the .zip, then click **Use own image file...**, choose the zip, pick your card and write. The zip is unpacked automatically. Check the page for the newest build and read its install notes (some builds need a Pi 5 with at least 2 GB RAM, or an SD card marked A2).
- First-boot setup (Wi-Fi, user, SSH) is for Raspberry Pi OS only; Android images are written as they are and the setup step is skipped. Use Android's own settings after the first boot.

Keeping the list up to date
- Click **Update list now** at any time to download Raspberry Pi's newest list; the label shows when it was last updated. The list also loads each time the program starts.
- **My own list**: type a web address or choose a `.json` file in the same format Raspberry Pi Imager uses (an `os_list` array of entries with `name`, `description`, `url`, and optionally `extract_sha256`, `image_download_sha256`, `extract_size`, `init_format`, `devices`), then click **Add list**. Your entries appear in a "My list (custom)" folder next to the official ones, and are reloaded on every update. To publish updates for other people, host the .json file anywhere with a web link and give them the address.

Notes
- Downloaded images are cached in `.2pctsdinfo_cache` in your user folder, so a second card needs no download. Unpacking needs free space equal to the unpacked image (a few GB).
- Newer images (Raspberry Pi OS Trixie) take setup as cloud-init files `user-data` and `network-config`; older ones use `firstrun.sh` plus a `cmdline.txt` change. The program uses whichever the image's entry declares, or detects it on the card.
- Wi-Fi passwords are stored as a hashed key, user passwords as SHA-512 hashes.
- Custom or third-party images that do not support first-boot setup are written normally and the setup step is skipped.

## 10. Command line

```
python 2pctSDinfo_v1.15.py --cli E:\ --mode quick --size 512 --report D:\Claude\report.txt
python 2pctSDinfo_v1.15.py --cli E:\ --mode full
python 2pctSDinfo_v1.15.py --image E:\ D:\Claude\card.img
python 2pctSDinfo_v1.15.py --recover D:\Claude\card.img --out D:\Claude\Recovered
python 2pctSDinfo_v1.15.py --recover E:\ --out D:\Claude\Recovered --types Photos,Documents
```

| Option | Meaning |
|---|---|
| `--cli PATH` | Run the test without a window |
| `--mode quick\|full` | Test size |
| `--size MB` | Megabytes for quick mode |
| `--report FILE` | Save the report |
| `--image SRC DEST` | Sector-by-sector copy of the card |
| `--recover SRC` | Card, drive letter or image to scan |
| `--out FOLDER` | Recovery output folder (different drive) |
| `--types` | Photos, Documents, Video, Audio_Video, Other |
| `--keep-existing` | Also recover files that still exist |
| `--eject DRIVE` | Safely eject the removable disk behind this letter |
| `--format DRIVE` | Format that partition (erases it); use with `--fs FAT32\|exFAT\|NTFS`, `--label`, `--cluster`, `--full`, `--yes` |

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| `python` not recognized | Reinstall Python with Add to PATH ticked, open a new Command Prompt |
| `No module named tkinter` | Re-run the Python installer, Modify, enable tcl/tk and IDLE |
| Card not listed | Click Refresh, check Disk Management for a drive letter, or use Browse folder |
| Device details show n/a | Some readers hide them. Try a different reader or run as administrator |
| Access denied in recovery or imager | Start the program again and click Yes on the administrator prompt |
| Cannot lock the card when writing | Close Explorer windows, backup tools and anything using the card, then retry |
| Write error at the start | Check the lock switch, free space and read-only state |
| Write error partway | The card is failing or was removed |
| Very slow speeds | Try another USB port or reader, avoid hubs and USB 2.0 readers |
| Leftover `SDCHK_*.bin` | Delete them manually |

## 12. Limits

- SD cards have no S.M.A.R.T. data. USB readers usually hide the CID/CSD registers.
- Quick mode cannot prove full advertised capacity. Only Full can.
- Speed depends on the reader and port as well as the card.
- A pass is strong evidence for today, not a guarantee. Keep backups.

## 13. Quick-start checklist

1. Install Python with Add to PATH.
2. Copy `2pctSDinfo_v1.15.py` to `D:\Claude`.
3. Insert the card and run the program.
4. Click Card info only, then run Quick, then Full on new or suspicious cards.
5. Read the score and verdict and save the report.
6. Deleted something? Stop using the card, run as administrator, and use the Recover tab.


## Validate tab (ValiDrive-style)

Checks whether a USB stick or SD card really holds the capacity it claims. Pick a removable disk, choose Fast (576 spots), Thorough (2304) or Extreme (9216) and press **Start validation**.

For each spot (4 KB) the program: 1) saves what is there, 2) writes random data, 3) reads everything back in shuffled order, 4) puts your original data back. A colour map shows grey = waiting, blue = working, green = good, red = bad, orange = overwritten by another spot (the drive wraps around), yellow = unusually slow. The verdict gives the estimated real capacity and write/read latencies, and the report can be saved.

Safety: the originals are saved to `~\.2pctsdinfo_validate_backup.bin` before any write. If the drive is unplugged or the program stops mid-run, plug the same drive in and press **Restore from backup**. System disks are refused and the volumes are locked while it runs. Stopping with the Stop button restores the data first.

Command line: `--validate E:\ --samples 2304 --report r.txt`, `--restore-backup E:\`.


## Raspberry Pi OS / Linux

Run `sudo bash install_pi.sh` (next to the .py file). Start it from Accessories > 2%SDinfo or with `2pctsdinfo`. Everything except the Partitions tab works; pass a device (`/dev/sdb`) or a mount point wherever a drive letter is asked for. Raw access needs the administrator password; the program asks for it with pkexec.


## OS Check tab

Pick the card (or press **Use an image file...**) and press **Identify OS**. The program reads the partition table, the FAT boot partition and the ext4 root partition (read-only; it has its own readers, so it works on Windows even though Windows cannot open the Linux partition) and reports: the operating system and edition (for Raspberry Pi OS: Lite / Desktop / Full, 32 or 64-bit, Debian release, build date, kernels, desktop type), which Pi boards the card boots on and **whether it works on a Pi 5**, whether first-boot setup is still waiting, and whether the card was used before. Recognised: Raspberry Pi OS, Ubuntu, Kali, DietPi, Android / LineageOS, LibreELEC / CoreELEC, OSMC, Batocera, Recalbox and anything with a readable `/etc/os-release`. Command line: `--identify E:\ [--report r.txt]` or `--identify image.img`.


## Copying text

Every status line, warning, description and the About tab can be highlighted with the mouse and copied (Ctrl+C). Right-click any text box, field, device list or table for **Copy** (tables: *Copy row* / *Copy all rows*). In the OS Check tab, Windows is recognised from its EFI + NTFS layout; when you run the program from that same Windows it also shows the exact version (e.g. Windows 11 Pro 24H2, build number). Reading the version of a Windows on a different disk needs an NTFS reader, which is not included yet.
