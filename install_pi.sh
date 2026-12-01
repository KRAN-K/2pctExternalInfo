#!/usr/bin/env bash
# Installer for 2%SDinfo on Raspberry Pi OS (Pi 5, Pi 4, Pi 400 ...) and other Debian-based Linux.
# Usage:  sudo bash install_pi.sh            install (menu entry: Accessories > 2%SDinfo)
#         sudo bash install_pi.sh --uninstall
# Put this file in the same folder as 2pctSDinfo_v*.py and the assets folder.
set -e
APP=/opt/2pctsdinfo
BIN=/usr/local/bin/2pctsdinfo
DESK=/usr/share/applications/2pctsdinfo.desktop
ICON=/usr/share/icons/hicolor/256x256/apps/2pctsdinfo.png
D="${DESTDIR:-}"

if [ "$1" = "--uninstall" ]; then
    rm -rf "$D$APP" "$D$BIN" "$D$DESK" "$D$ICON"
    echo "2%SDinfo removed."
    exit 0
fi
if [ -z "$D" ] && [ "$(id -u)" -ne 0 ]; then
    echo "Please run with sudo:  sudo bash $0"
    exit 1
fi
HERE="$(cd "$(dirname "$0")" && pwd)"
SCRIPT="$(ls "$HERE"/2pctSDinfo_v*.py 2>/dev/null | sort -V | tail -n 1)"
if [ -z "$SCRIPT" ]; then
    echo "Cannot find 2pctSDinfo_v*.py next to this installer."
    exit 1
fi

if [ -z "$D" ] && [ "$1" != "--no-apt" ] && command -v apt-get >/dev/null 2>&1; then
    echo "Installing required packages..."
    apt-get update -qq || true
    for p in python3 python3-tk util-linux parted dosfstools exfatprogs ntfs-3g openssh-client udisks2 eject policykit-1 polkitd pkexec; do
        if apt-cache show "$p" >/dev/null 2>&1; then
            apt-get install -y -qq "$p" || echo "  (could not install $p - continuing)"
        fi
    done
fi

install -d "$D$APP" "$D/usr/local/bin" "$D/usr/share/applications" "$D/usr/share/icons/hicolor/256x256/apps"
install -m 644 "$SCRIPT" "$D$APP/2pctSDinfo.py"
if [ -f "$HERE/assets/2pctSDinfo_icon.png" ]; then
    install -m 644 "$HERE/assets/2pctSDinfo_icon.png" "$D$ICON"
fi
cat > "$D$BIN" <<'LAUNCH'
#!/bin/sh
# Starts 2%SDinfo; the program asks for the administrator password itself (pkexec) because raw disk access needs it.
exec python3 /opt/2pctsdinfo/2pctSDinfo.py "$@"
LAUNCH
chmod 755 "$D$BIN"
cat > "$D$DESK" <<'DESKTOP'
[Desktop Entry]
Type=Application
Name=2%SDinfo
Comment=Check, test, image and recover SD cards and USB drives
Exec=/usr/local/bin/2pctsdinfo
Icon=2pctsdinfo
Terminal=false
Categories=System;Utility;
DESKTOP
chmod 644 "$D$DESK"
command -v gtk-update-icon-cache >/dev/null 2>&1 && [ -z "$D" ] && gtk-update-icon-cache -q /usr/share/icons/hicolor 2>/dev/null || true
echo
echo "Installed $(basename "$SCRIPT") to $APP"
echo "Start it from the menu (Accessories > 2%SDinfo) or run:  2pctsdinfo"
echo "Command line help:  2pctsdinfo --help"
