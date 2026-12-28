---
navigation:
  title: "ME Hatches"
  icon: "me_mixed_output_hatch"
  parent: "machines/machines-index.md"
  position: 1
item_ids:
  - me_item_input_hatch
  - me_fluid_input_hatch
  - me_mixed_input_hatch
  - me_item_output_hatch
  - me_fluid_output_hatch
  - me_mixed_output_hatch
---

# ME Hatches
<OptionalSection modId="ae2">
<ItemGrid>
    <ItemIcon id="me_item_input_hatch"/>
    <ItemIcon id="me_fluid_input_hatch"/>
    <ItemIcon id="me_mixed_input_hatch"/>
    <ItemIcon id="me_item_output_hatch"/>
    <ItemIcon id="me_fluid_output_hatch"/>
    <ItemIcon id="me_mixed_output_hatch"/>
</ItemGrid>

ME hatches connect a multiblock directly to an Applied Energistics 2 network, much like an ME Interface. There are item,
fluid and mixed versions. A hatch connects to the network on its output side.

Moving items and fluids uses AE power.

## Input Hatches

Put an item or fluid in the top row and set an amount. The hatch keeps that much in stock from the network, and sends
back anything it no longer needs.

**Smart pull** is on by default. It stocks enough to keep the current recipe running, even if that is more than the amount
you set.

**Interval** is the number of ticks between restocks.

### Priority

The button at the top right sets the priority. When the network runs short, hatches with a **higher priority are stocked
first**, and lower ones only get what is left over.

If a high priority hatch asks for more than the network ever has, lower ones get none of it. Keep its amounts realistic.

## Output Hatches

Output hatches accept anything by default. Set one or more outputs in the top row to accept only those.

Outputs are sent to the network right away. If the network is full or offline, they wait in the hatch and the machine
stops until there is room. Nothing is lost. **Interval** is the number of ticks between tries.

### Storage Cells

You can put an AE2 storage cell in the panel on the side. Outputs then go into the cell instead of straight to the
network. If the cell fills up, the machine waits until there is room.

The **Storage** checkbox decides what happens next:

- **Off**: the cell is emptied into the network. **Interval** also sets how often this happens.
- **On**: outputs stay in the cell. The network can take from it, but can't put anything in. This needs a cell, and the
  machine stops without one.

Partitioned cells and Void Cards work as usual. Cells keep their contents when removed.

### Priority

The button at the top right sets the priority, which is only used in Storage mode. The network takes from the **lowest
priority first**, so set it lower than your other storage to use these outputs up first.

## Copying Settings

The <ItemLink id="extended_industrialization:machine_config_card"/> from Extended Industrialization and the
[Multiblock Builder](../items/multiblock_builder.md) copy a hatch's settings, but not its cells.

## Breaking A Hatch

The contents go back to the network. If they don't fit, the hatch won't break; break it again while sneaking to destroy
what is left. Cells always drop with their contents.

Explosions and other machines don't give this warning, and can destroy part of the contents.
</OptionalSection>

<OptionalSection modId="!ae2">
Applied Energistics 2 isn't installed, so these hatches don't work.
</OptionalSection>
