# THE AMMO TOOLTIP ON THE ITEMS THEMSELVES (S8): THE READS (2026-12-07)

**The account of the reads the seat's brief of 2026-12-07 asked for before building route (ii) of
`slingshot-reads.md`** (a display-only rewrite of outbound item packets). Every READ here was taken on:

- the 26.3 server jar `run/versions/26.3/paper-26.3.jar` (Paper 26.3 build 273, Mojang-mapped);
- the 26.3 client jar `~/AppData/Roaming/.minecraft/versions/26.3/26.3.jar` (P5 only);
- the PacketEvents 2.14.0 sources jars in `~/.m2` (`packetevents-api`, `packetevents-netty-common`, `packetevents-spigot`);
- `run/config/paper-global.yml` (P3's obfuscation setting);

with `javap` from `~/.jdks/openjdk-26.0.1`. **READ** is read in those files; **INFERRED** is reasoned and not read;
**UNVERIFIED** is neither and says what would settle it.

## THE SHORT ANSWERS

- **Rewritten (five packets):** container content, a single slot, the cursor, the player-inventory set, and the OUTPUT
  of each merchant offer.
- **Can a rewrite reach another viewer? NO.** PacketEvents sees each packet as the bytes Minecraft's encoder has
  already written for ONE connection; a rewrite re-writes that buffer and nothing else (P2).
- **How creative is known:** from the clientbound packets that tell THAT client its own game mode (join, respawn, the
  game-mode event), read on the same connection's thread, in the order the client receives them (P4).
- **No STOP from P2 or P3.** P3 found the trap the brief anticipated and it does not bite: on 26.3 `custom_data` is
  registered without a network codec of its own, but the builder supplies one from its persistent codec, so it IS sent.

## P1. THE CLIENTBOUND PACKETS THAT CARRY AN ITEM STACK

READ: every `net/minecraft/network/protocol/game/Clientbound*.class` on 26.3 scanned by `javap -p` for a field of type
`ItemStack`, `MerchantOffers`, a recipe display, an advancement or a chat `Component`.

### Shown WITH A TOOLTIP, and rewritten

| 26.3 packet | what it carries | PacketEvents 2.14.0 wrapper |
|---|---|---|
| `ClientboundContainerSetContentPacket` | `List<ItemStack> items`, `ItemStack carriedItem` | `WrapperPlayServerWindowItems` (`getItems`, `getCarriedItem`) |
| `ClientboundContainerSetSlotPacket` | `ItemStack itemStack` | `WrapperPlayServerSetSlot` (`getItem`, `getSlot`) |
| `ClientboundSetCursorItemPacket` | `ItemStack contents` | `WrapperPlayServerSetCursorItem` (`getStack`) |
| `ClientboundSetPlayerInventoryPacket` | `ItemStack contents` | `WrapperPlayServerSetPlayerInventory` (`getStack`, `getSlot`) |
| `ClientboundMerchantOffersPacket` | `MerchantOffers offers` | `WrapperPlayServerMerchantOffers` (each `MerchantOffer.getOutputItem`) |

- **Who sends the first three, READ:** `ServerPlayer$1` (the player's container synchronizer) builds
  `ClientboundContainerSetContentPacket` in `sendInitialData`, `ClientboundContainerSetSlotPacket` in `sendSlotChange` and
  `ClientboundSetCursorItemPacket` in `sendCarriedChange`; `handleSetCreativeModeSlot` sends a set-slot and a cursor
  packet of its own. **The player-inventory set** is built by neither; it is rewritten because it carries a stack the
  client shows, whoever sends it.
- **The slot numbers a set-slot names for his own inventory (container 0), READ (`InventoryMenu`'s constants):** the
  hotbar is `36` to `44` (`USE_ROW_SLOT_START 36`, `USE_ROW_SLOT_END 45`), the off hand `45` (`SHIELD_SLOT`), storage
  `9` to `35`. The gate's slot fields are predicted from these.
- **Merchant offers: the OUTPUT only.** A cost is not an item stack on the wire: PacketEvents reads it as a
  `MerchantItemCost` (an item, a count, and an exact-components predicate) and the client builds the stack it shows from
  that predicate. Decorating a cost means adding a lore component to the PREDICATE the client matches its own items
  against, which is a change to what a trade accepts on the client, not only to what it shows. **Not built: STOP item
  for the seat** (*THE STOPS* below). Vanilla trades that SELL an ammunition (INFERRED, not read trade by trade): the
  fletcher's flint, the wandering trader's dyes. Trades that BUY one (the fletcher's flint, the shepherd's dyes) show
  their cost undecorated.

### Carrying a stack with NO tooltip, and NOT rewritten

- `ClientboundSetEquipmentPacket` (`List<Pair<EquipmentSlot, ItemStack>>`): what another entity is seen holding and
  wearing. No tooltip.
- `ClientboundSetEntityDataPacket` (an entity's data values): a dropped item's stack and an item frame's. No tooltip
  (Ben has been told: none on a dropped item or a frame).

### Carrying an item SOMEWHERE ELSE, and NOT rewritten (found by this read; for the seat)

- **The recipe book:** `ClientboundRecipeBookAddPacket$Entry` and `ClientboundPlaceGhostRecipePacket` carry a
  `RecipeDisplay`, whose slot displays the client renders, tooltip and all. Ben has been told: none in the recipe book.
- **A chat or dialog hover:** any packet carrying a chat `Component` (system chat, player chat, a title, a dialog's
  item body) can carry a `show_item` hover, which the client renders as the item's full tooltip. INFERRED that vanilla's
  own `/give` feedback names the item this way. Not rewritten: it is a different kind of rewrite (inside text), and
  whether these must carry the lines is a choice of what a player sees. **STOP item for the seat.**
- **An advancement's icon** (`ClientboundUpdateAdvancementsPacket`): INFERRED the hover shows the advancement's title
  and description, not the item's tooltip.
- **A bundle's or a shulker box's contents** are components of the CONTAINER item, not stacks in any packet; the stacks
  inside are not rewritten. INFERRED that the client shows an inner stack's name, not its lore, in those tooltips.

## P2. HOW A WRAPPER'S ITEM IS CHANGED AND RE-ENCODED; WHETHER A PACKET IS EVER SHARED

### The encode, READ (PacketEvents 2.14.0)

- **Where PacketEvents sits:** `ServerConnectionInitializer` adds `PacketEventsEncoder` with
  `pipeline().addBefore("encoder", …)` (or before `outbound_config`). An outbound write passes handlers from the tail to
  the head, so ours runs AFTER Minecraft's `encoder`, and `PacketEventsEncoder.write` acts only when `msg instanceof
  ByteBuf`: the packet's already-encoded bytes.
- **Minecraft's encoder, READ:** `net.minecraft.network.PacketEncoder extends MessageToByteEncoder<Packet<T>>`, which
  encodes each write into its own buffer for that channel. INFERRED from Netty's `MessageToByteEncoder` contract (not read
  in Netty's jar): a buffer per write, never shared.
- **The event, READ (`PacketEventsImplHelper.handleClientBoundPacket`):** a `PacketSendEvent` is created over that
  buffer and every listener is called. Afterwards, **if `getLastUsedWrapper()` is not null, the buffer is CLEARED and the
  last wrapper's `write()` re-fills it** (the packet id, then the fields); if it is null, the reader index is put back and
  the original bytes pass untouched.
- **When the last wrapper is kept, READ (`EventManager.callEvent`):** after every listener, `if (!event.needsReEncode())
  event.setLastUsedWrapper(null)`. `needsReEncode` starts as `PacketEventsSettings.reEncodeByDefault()`, which is `true`
  (`defaultReencode = true; // true for backwards compat`), and nothing in this plugin changes the setting.
- **Making a wrapper, READ (`PacketWrapper.readEvent`):** `new WrapperPlayServerSetSlot(event)` reads the buffer (or, if
  the event's last wrapper is of the same class, COPIES that wrapper's fields) and then `event.setLastUsedWrapper(this)`.

**So, in 2.14.0 as configured here: merely constructing a wrapper re-encodes the packet** from that wrapper's fields.
The calls for a change are: `new Wrapper…(event)`; replace its item (`setItem`, `setItems`, `setCarriedItem`,
`setStack`, or the offer's output); `event.markForReEncode(true)` (the default already, set explicitly so a change never
rests on a setting). **For a packet the listener does NOT change, it must restore the last wrapper it found**
(`event.setLastUsedWrapper(<the one before ours>)`, null for none): otherwise the untouched packet is still re-encoded
from PacketEvents' model, and A3's "untouched byte for byte" would rest on PacketEvents' round-trip being exact for every
component of every item in the packet. **UNVERIFIED:** that round-trip, for the packets that ARE decorated. A decorated
container-content packet re-encodes every other stack in it too (the Slingshot, armour, accessories, all their
components). Nothing offline can execute PacketEvents' 26.3 item codec (it needs the running API); the gate's ask and
Ben's own eye on his gear are the only witnesses. Listed under THE STOPS as a risk, not a stop.

### Shared or re-sent? NO leak to another viewer; RE-SENT, yes, and harmless

- **Shared between viewers: NO.** The rewrite edits one channel's buffer. A broadcast `Packet` object (for example an
  equipment packet sent to every tracker) is encoded separately into each viewer's buffer, so a change to one buffer
  cannot reach another. And the rewrite never touches the `Packet` object, which is gone by the time PacketEvents runs.
- **A private copy:** the wrapper's own `ItemStack` objects are private to this event, except that a wrapper of the same
  class made earlier IN THE SAME EVENT shares its list and stacks with ours (`copy` assigns, e.g. `items =
  wrapper.items`). The listener therefore never mutates a stack it read: it builds a new one by
  `ItemStack.copy()`, which READ copies the component map (`this.components.copy()`), and sets that.
- **Applied twice? NO, by construction.** The server's own item is never decorated, so every send decorates a plain
  server stack once. A stack is decorated at most once per event because the listener runs once per event, and it
  skips a stack whose lore ALREADY ends with exactly the lines (A4).
- **Re-sent: YES, after every click on a decorated stack.** READ (`handleContainerClick`, 26.3): the client reports each
  changed slot and its cursor as a `HashedStack`; the server stores those as the remote state
  (`setRemoteSlotUnsafe`, `setRemoteCarried`) and `broadcastChanges` re-sends every slot whose hash differs from its own
  item. The client's copy carries our lore and the server's does not, so each click that touches a decorated stack
  makes the server send that slot (and the cursor) once more, decorated again. One extra packet per touched slot per
  click; no state is wrong at any point.

## P3. "PLAIN" FROM THE PACKET'S OWN DATA

- **Is custom data on the wire? YES, READ.** `DataComponents`' static initialiser registers `custom_data` with
  `lambda$static$0` (bootstrap method 0), whose body is ONLY `.persistent(CustomData.CODEC)`: no `networkSynchronized`.
  But `DataComponentType$Builder.build()` does `Objects.requireNonNullElseGet(this.streamCodec, …)`, and the supplier
  (`lambda$build$0`) is `ByteBufCodecs.fromCodecWithRegistries(codec)`: **a component with no stream codec of its own is
  sent through its persistent codec.** PacketEvents' own `ComponentTypes.CUSTOM_DATA` says the same: *"mojang wraps their
  'persistent' codec as a stream codec just here, so packetevents has to handle nbt strings"*.
- **Paper can drop it, and does not here.** READ (`DataComponentPatch$3.encode`): every component is asked
  `ItemComponentSanitizer.shouldDrop(session, type)` before it is written. That is Paper's item obfuscation, and
  `run/config/paper-global.yml` reads `enable-item-obfuscation: false`. **If it is ever enabled and set to hide custom
  data, every item would read plain on the wire and our keyed items would be decorated.** The gate's R0 reads the setting.
- **Where Bukkit's persistent data lives, READ (`CraftItemStack.getPersistentDataContainer`):**
  `getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).getUnsafe().getCompoundOrEmpty("PublicBukkitValues")`. Its
  keys are `"<namespace>:<key>"` strings: `CraftPersistentDataContainer.getKeys` splits each on `":"` into a
  `NamespacedKey` (`lambda$getKeys$0`).
- **So the rule over the packet, as `PlainItems.plain` states it over Bukkit:** a stack is plain when its `custom_data`
  is absent, or has no `PublicBukkitValues` compound, or that compound has no key beginning `"<our namespace>:"`.
- **PacketEvents' accessors, READ:** `ItemStack.getComponent(ComponentTypes.CUSTOM_DATA)` →
  `Optional<NBTCompound>`; `getComponent(ComponentTypes.LORE)` → `Optional<ItemLore>`, whose `getLines()` is a
  `List<net.kyori.adventure.text.Component>`; `setComponent(type, value)`; `copy()`. Adventure is NOT relocated in
  `packetevents-spigot-2.14.0.jar` (0 entries under `net/kyori`), so its `Component` is Paper's own.
- **The versions, READ:** 2.14.0 knows `ClientVersion.V_26_3` and `ServerVersion.V_26_3` (protocol 777).

## P4. CREATIVE

- **The serverbound creative-slot packet, READ:** `ServerboundSetCreativeModeSlotPacket(short slotNum, ItemStack
  itemStack)`, a WHOLE stack. `handleSetCreativeModeSlot` checks `hasInfiniteMaterials()`, fires
  `InventoryCreativeEvent` with `CraftItemStack.asBukkitCopy` of the stack, and then `Slot.setByPlayer(stack)` and
  `setRemoteSlot` with it (or `drop` for a slot outside the window). **The client's stack becomes the server's item,
  lore and all.** So a creative client holding a decorated copy writes our lines into the server's item: A6's strip is
  needed. PacketEvents: `WrapperPlayClientCreativeInventoryAction` (`getItemStack`, `setItemStack`, `getSlot`).
- **The viewer's game mode on the Netty thread, without Bukkit.** PacketEvents' `User` carries no game mode (READ: no
  member of `User.java` names one). The clientbound packets that tell the client its OWN mode, which a send listener
  sees on that client's channel, in order:
  - `JOIN_GAME` (`WrapperPlayServerJoinGame.getGameMode()`), the first in play;
  - `RESPAWN` (`WrapperPlayServerRespawn.getGameMode()`), a death or a world change;
  - `CHANGE_GAME_STATE` with `Reason.CHANGE_GAME_MODE` (`WrapperPlayServerChangeGameState.getValue()`, the mode's id).
  Because they pass through the same channel as the item packets, the mode recorded is exactly the mode the client is
  in when it receives the next item packet: no race with the main thread.
- **What the server re-sends when a mode changes, READ (`ServerPlayer.setGameMode(GameType, Cause, Component)` and
  `ServerPlayerGameMode.changeGameModeForPlayer`):** the `PlayerGameModeChangeEvent`; the game-event packet
  `CHANGE_GAME_MODE`; the player-info `UPDATE_GAME_MODE` to everyone; ability and effect updates. **No container content
  and no slot is re-sent.** So A5's resend is needed: on the mode change, the open view is re-sent from the main thread
  (`Player.updateInventory()`) one tick later, after the mode packet has gone, so the listener decides with the new mode.

## P5. HOW THE 26.3 CLIENT DRAWS A LORE LINE

- READ (client jar, `ItemLore`): `LORE_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_PURPLE).withItalic(true)`, and
  each line is drawn through `ComponentUtils.mergeStyles(line, LORE_STYLE)`. A line that does not say otherwise is
  **dark purple and italic**.
- So every segment the rewrite writes states its colour AND `italic: false`, as `GearLore.plain` does for every gear line.

## THE STOPS (items only; nothing here stops the stack)

1. **Merchant COSTS** are not decorated (P1): decorating one changes the predicate the client matches against. The
   seat rules whether a cost should carry the lines, and how.
2. **Chat and dialog `show_item` hovers** are not decorated (P1). The seat rules whether they must.
3. **PacketEvents' re-encode of a decorated packet is UNVERIFIED** for components it may model lossily (P2). A risk
   for the seat; the build restores the last wrapper on every packet it leaves unchanged, so the risk is confined to
   packets that carry an ammunition stack.
4. **Paper's item obfuscation** must stay off for custom data (P3). Not a stop today; read at R0.
