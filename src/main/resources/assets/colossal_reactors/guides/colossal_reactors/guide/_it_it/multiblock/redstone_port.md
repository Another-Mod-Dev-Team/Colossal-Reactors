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

La **Reactor Redstone Port** collega lo stato del reattore alla **redstone** (ad esempio uscita comparator o reazione a un segnale—dipende dalla modalità scelta).

## Funzioni

- **Click destro** per aprire lo schermo di configurazione e scegliere come lo stato del reattore si mappa sulla redstone. I tooltip sui pulsanti spiegano ogni modalità.

- Orienta la porta in modo che l’automazione possa leggerla o guidarla dall’**esterno** del guscio del reattore.

## Gate del controller

Con almeno una redstone port sul multiblocco, il reattore può restare **formato** con il gate chiuso: il controller mostra **IDLE** (modello spento) e uno stato tipo *in attesa di redstone*, e la produzione si ferma finché modalità + segnale non consentono la corsa. **Senza** redstone port non c’è gate—il reattore gira quando è valido e **ON**.
