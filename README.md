# MCVM

Create and run real virtual machines directly inside Minecraft on **NeoForge 1.21.1**! Build functional computers and living-room TVs powered by **VirtualBox** or **VMware**, create new VMs through a guided **in-game OOBE (Out-of-Box Experience)**, take full control in Fullscreen Mode, and share your screen with friends in multiplayer.

Whether you want to watch **Windows Media Center** together on your server or play **Windows 7 Chess Titans** on an in-game monitor, **MCVM** brings desktop virtualization natively to NeoForge without needing compatibility layers.

---

## ✨ Features

* **In-Game VM Creation & OOBE Wizard:** Create and configure virtual machines (set RAM, virtual storage, and mount an OS `.iso`) directly inside Minecraft using the built-in Out-of-Box Experience—no need to pre-configure VMs externally.
* **Native NeoForge 1.21.1 Support:** Built from the ground up for NeoForge—no Sinytra Connector or Fabric API wrappers required.
* **Dual Hypervisor Support:** Compatible with both **Oracle VirtualBox** (`VBoxManage`) and **VMware Workstation / Player** (`vmrun`).
* **Fullscreen Control Mode:** Interact with a screen to enter Fullscreen Mode with direct mouse and keyboard input capture, plus quick toolbar controls (`Power Off`, `Reset`, `Ctrl+Alt+Del`, `Tools CD`, and `Left Control` to unfocus).
* **Guest Additions & VMware Tools Support:** Includes one-click tools ISO mounting, dynamic resolution resizing, and smooth 1:1 absolute cursor tracking.
* **Multiplayer Screen Sync:** Your VM runs safely on your own computer while compressed frames stream to nearby players so friends can watch your in-game TV live.

---

## 🛠️ Requirements & Quick Start

> **Important:** MCVM connects to virtualization software already installed on your computer. It does **not** include an operating system ISO or hypervisor.

### 1. Prerequisites
* **Minecraft 1.21.1** with **NeoForge** installed.
* Either **Oracle VirtualBox** or **VMware Workstation / Player** installed on your PC.
* An operating system `.iso` file (such as Windows 7, Windows 10, or Linux) to install onto your virtual machine.

### 2. Getting Started (OOBE)
1. Place `mcvm.jar` into your `mods/` folder (for multiplayer servers, install it on both the server and clients).
2. Place a computer/screen block in-game and interact with it to launch the **Out-of-Box Experience (OOBE)** setup wizard.
3. Follow the on-screen steps to link VirtualBox or VMware, create your new VM (RAM, disk size, and `.iso` image), and power it on.
4. *(Recommended)* Click **Tools CD** in the top toolbar to mount **VirtualBox Guest Additions** or **VMware Tools** and install them inside your VM for 1:1 cursor alignment and automatic screen resizing.


---

## 🔒 Security & Multiplayer Architecture

* **100% Client-Side Hypervisor Execution:** VirtualBox and VMware commands only execute locally on the machine of the player hosting the VM—never on a dedicated multiplayer server.
* **Safe Process Handling:** Uses strict executable validation and argument arrays with zero remote downloads or obfuscated code.

---

## 🙏 Credits & Disclosures

* **Inspiration:** Inspired by the original *VM Computers* mod by **Delta2Force** and *New VM Computers*.
* **AI Disclosure:** Built through human design, architecture, UI/asset creation, and extensive in-game testing alongside AI-assisted coding tools (Google Antigravity), in compliance with Modrinth's Generative AI guidelines.
