---
navigation:
  parent: turbine/turbine-index.md
  title: Turbine Redstone Port
  icon: turbine_redstone_port
  position: 37
item_ids:
  - colossal_reactors:turbine_redstone_port
categories:
  - ports
---

# Turbine Redstone Port

<BlockImage id="turbine_redstone_port" scale="4" />

The **Turbine Redstone Port** links turbine status to **redstone** (for example comparator output or reacting to a redstone signal—depends on the mode you pick).

## Features

- **Right-click** to choose how turbine state affects redstone. Tooltips on each button explain the mode.

- Use it to **stop or pause** the turbine from outside without breaking the multiblock—same idea as the [Reactor Redstone Port](../multiblock/redstone_port.md). When the gate is closed the controller stays **IDLE** (formed, not producing) until the signal allows run.

- Place it so dust, comparators, or machines on the **outside** of the shell can reach it.
