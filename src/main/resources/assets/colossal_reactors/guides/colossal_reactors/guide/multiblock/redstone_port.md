---
navigation:
  parent: multiblock/multiblock-index.md
  title: Reactor Redstone Port
  icon: redstone_port
  position: 37
item_ids:
  - colossal_reactors:redstone_port
categories:
  - ports
---

# Reactor Redstone Port

<BlockImage id="redstone_port" scale="4" />

The **Reactor Redstone Port** connects reactor status to **redstone** (for example comparator output or reacting to a redstone signal—depends on the mode you pick).

## Features

- **Right-click** to open the configuration screen and choose how reactor state maps to redstone. Hover tooltips on buttons explain each mode.

- Face the port so automation can read or drive it from the **outside** of the reactor shell.

## Gating the controller

With at least one redstone port on the multiblock, the reactor can stay **formed** while the gate is closed: the controller shows **IDLE** (off model) and a status like *waiting for redstone*, and production stops until the port’s mode + signal allow run. **Without** a redstone port there is no gate—the reactor runs whenever it is valid and **ON**.
