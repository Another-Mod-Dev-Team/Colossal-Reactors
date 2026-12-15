---
navigation:
  parent: turbine/turbine-index.md
  title: Turbine Builder
  icon: turbine_builder
  position: 30
item_ids:
  - colossal_reactors:turbine_builder
categories:
  - multiblock
---

# Turbine Builder

<BlockImage id="turbine_builder" scale="4" />

The **Turbine Builder** builds the turbine for you from items in its inventory—similar to the [Reactor Builder](../multiblock/reactor_builder.md).

## Typical workflow

1. **Place** the builder on the face where you want the turbine shell to start.
2. **Open** the screen and set **width, height, and depth** (within your pack’s size limit).
3. Stock the builder with **casing**, **glass**, **rod controllers** (one per rod column the pattern needs), **rods**, **blades**, and the **storage blocks** you want for coils.
4. Pick a **layout** (see [Rods and blades](turbine_rod_and_blades.md)):
   - **Website** — paste a design **seed / URL** into the design field; rods (and coil choice on Website) follow that layout.
   - **Flow** — one center shaft. Below the pattern row, toggle **Efficient** (climb rings, **+3%** height bonus possible) or **Productive** (full rings every layer).
   - **HyperFlow** — best multi-rod grid for the footprint (odd-odd or staggered, same pick as ModDecoded Rod grid); places a **rod controller on each column**. Same Efficient / Productive toggle as Flow (ring capped to that layout’s best ring).
   - **Custom / None** — frame (and coils for Custom) without rotor contents; the long button under the pattern row stays empty and disabled.
5. Choose **coil type** (cycles supported metals; editable on Website too) and **coil layer count** (wide button under Preview, next to it).
6. Use **Preview** (under Center, same width) and the **Simulation** panel for RF/t, steam, and materials. Warnings appear **beside Center**.
7. **Mark Input** (just above the builder buffer):
   - Click a buffer slot while Mark Input is on to set which item that slot accepts for build steps.
   - You can also **drag items from JEI** onto buffer slots to set ghost mark filters; double-click a slot to clear.
8. Press **Build** when ready.

Build order: **outer shell** → **closure deck** → **rod controllers** (one per rod column) → **rods** → **blades** → **coil blocks** in the top interior layers.

The builder does **not** place the exterior **Turbine Controller** or ports—add those by hand after the build.

## Construction lock (server-wide)

Only **one** reactor or turbine builder may actively place blocks at a time (shared lock with the [Reactor Builder](../multiblock/reactor_builder.md)).

- If another builder is already constructing, **Build** is disabled. The tooltip shows type (**reactor** / **turbine**), progress **%**, and footprint **size**.
- Waiting on missing buffer items pauses that builder and frees the lock.
- An unloaded / unchunked builder does **not** block others forever.

Website **Preview** uses lightweight structure boxes (not one marker per cell), so large Website designs should not freeze the client.

## Simulation panel

Shows expected **RF/t** and **steam**, coil and blade bonuses (including the −5% when any rod column lacks a controller), and a **material list**. Blade item counts are **physical** unique blades (not the higher logical/shared total used at runtime)—see [Rods and blades](turbine_rod_and_blades.md). Website seeds are included in the simulation when the design is valid. Button names can vary by version; read the tooltips on screen while you work.
