---
navigation:
  parent: multiblock/multiblock-index.md
  title: Porta de Redstone do Reator
  icon: redstone_port
  position: 37
item_ids:
  - colossal_reactors:redstone_port
categories:
  - ports
---

# Porta de Redstone do Reator

<BlockImage id="redstone_port" scale="4" />

A **Porta de Redstone do Reator** conecta o estado do reator à **redstone** (por exemplo, saída de comparador ou reação a um sinal de redstone — depende do modo escolhido).

## Recursos

- **Clique com o botão direito** para abrir a tela de configuração e escolher como o estado do reator se mapeia para redstone. As dicas nos botões explicam cada modo.

- Oriente a porta de modo que a automação possa lê-la ou acioná-la do **lado de fora** da casca do reator.

## Portão do controlador

Com pelo menos uma porta de redstone no multibloco, o reator pode permanecer **formado** com o portão fechado: o controlador mostra **IDLE** (modelo desligado) e um status como *aguardando redstone*, e a produção para até o modo + sinal permitirem funcionar. **Sem** porta de redstone não há portão — o reator funciona quando está válido e **LIGADO**.
