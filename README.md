<p align="center"><img src="docs/titles/title.png" alt="Creative Cat" width="100%"></p>

A Minecraft (Fabric) mod where a wizard cat trades creative mode time for advancements.

Pick an advancement you haven't done yet with the cat, from Minecraft or any installed mod, get it in survival and come back so the cat can stamp the contract. Each stamped advancement adds 30 minutes of creative to your time bank. The cat's creative is for building only: the menu shows nothing but building blocks, and while it's on you can't pick up items, open chests, attack or earn advancements.

<p><img src="docs/titles/features.png" alt="Features" height="60"></p>

- **Creative as a reward:** *each stamped advancement adds 30 minutes of creative to your time bank.*
- **Advancements from any mod:** *the scroll lists Minecraft and every installed mod that has advancements.*
- **Stamped contract:** *pick one, get it in survival and come back for the cat's stamp; swapping your pick is free.*
- **Time bank per player:** *everyone has their own pick and their own time, saved in the world.*
- **Clock on screen:** *the time left sits next to the hotbar, with warnings at 1 minute and at 10 seconds.*
- **Creative for building only:** *the menu shows only building blocks; chests, attacks, dropped items and advancements are locked.*
- **Inventory kept safe:** *your inventory is stored when creative starts and comes back when you pause, die or run out of time.*
- **Wizard Cat look:** *in the cat's creative you wear a cat mask, glow and sparkle, and other players see it too.*
- **No fall at the end:** *if time runs out while you're flying, you float down slowly and take no damage.*
- **One cat per world:** *the Cat Bell calls the cat from wherever it is, even from another dimension.*
- **A cat with moods:** *it sits or follows you, turns into a loaf when idle, sleeps belly-up puffing with every breath and, every now and then, does the 67.*
- **Configurable:** *minutes per advancement, distance to the cat, allowed or banned items and advancements by datapack.*

<p><img src="docs/titles/requirements.png" alt="Requirements" height="60"></p>

- Minecraft 26.3
- Fabric Loader 0.20.1 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [GeckoLib](https://modrinth.com/mod/geckolib) 5.5.7 or newer
- Java 25

The mod must be installed on the server and on every player.

<p><img src="docs/titles/cat-bell.png" alt="Cat Bell" height="60"></p>

<p align="center">
<img src="docs/screenshots/bell.png" alt="Cat Bell" width="96">
&nbsp;&nbsp;&nbsp;
<img src="docs/screenshots/recipe.png" alt="Recipe: string, gold ingot and gold nugget, top to bottom" width="390">
</p>

String, gold ingot and gold nugget, top to bottom, in any column of the crafting table.

Right-click to ring the bell. The first time, a wizard cat appears in front of you. After that, the bell calls the same cat from wherever it is, even from another dimension. There is only one cat per world, and it serves every player.

<p><img src="docs/titles/wizard-cat.png" alt="Wizard Cat" height="60"></p>

<table align="center">
<tr>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/idle.png" alt="Idle cat" width="120"><br><b>Idle</b><br><sub>waiting for you</sub></td>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/sitting.png" alt="Sitting cat" width="118"><br><b>Sitting</b><br><sub>Shift + right-click</sub></td>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/six-seven.png" alt="Cat doing the 67" width="112"><br><b>67</b><br><sub>every now and then</sub></td>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/loaf.png" alt="Cat loaf" width="118"><br><b>Loaf</b><br><sub>after 20 s idle</sub></td>
</tr>
<tr>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/lying-down.png" alt="Cat lying down" width="165"><br><b>Lying down</b><br><sub>there goes the hat</sub></td>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/sleeping.png" alt="Sleeping cat" width="188"><br><b>Sleeping</b><br><sub>belly-up, puffing</sub></td>
<td align="center" valign="bottom"><img src="docs/screenshots/cat/stamping.png" alt="Cat stamping" width="130"><br><b>Stamping</b><br><sub>contract fulfilled</sub></td>
<td></td>
</tr>
</table>

Shift + right-click toggles the cat between sitting still and following you. Standing idle, it sometimes does the 67: both paws up, one going up while the other goes down, looking up and shaking its head. After 20 seconds idle, it turns into a loaf. After a minute idle, if it's night or nobody is around, it stretches, rolls onto its back and sleeps, puffing up with every breath. Clicking it or ringing the bell wakes it up, and the hat goes back on its head.

<p><img src="docs/titles/contract.png" alt="Contract" height="60"></p>

Each player has their own contract with the cat: one picked advancement at a time and their own time bank.

**1. Pick a mod.** Right-click the cat to open the scroll. It lists Minecraft and every installed mod that has advancements, with how many you can still pick.<br>
**2. Pick an advancement.** Only the ones you haven't done yet and that the cat offers show up (see [Left Out](#left-out)).

<p align="center">
<img src="docs/screenshots/contract-1-mods.png" alt="Scroll with the list of mods" width="49%">
<img src="docs/screenshots/contract-2-advancements.png" alt="Scroll with the Minecraft advancements" width="49%">
</p>

**3. Get it in survival.** Your pick stays on the scroll, and you can swap it whenever you want. When you get it, the cat tells you in chat.

<p align="center">
<img src="docs/screenshots/contract-3-picked.png" alt="Scroll with the picked advancement" width="40%">
<img src="docs/screenshots/contract-4-done.png" alt="The cat says in chat that the advancement is done" width="58%">
</p>

**4. Come back and stamp it.** Go back to the cat (or ring the bell) and click **Stamp!**. Each stamp adds 30 minutes to your bank.

<p align="center">
<img src="docs/screenshots/contract-5-stamp-button.png" alt="Scroll with the Stamp! button" width="40%">
<img src="docs/screenshots/contract-6-stamping.png" alt="The cat stamping the contract" width="58%">
</p>

<p><img src="docs/titles/cats-creative.png" alt="Cat's Creative" height="60"></p>

**Start creative**, on the scroll, stores your survival inventory and turns creative on. The time left shows next to the hotbar and only runs while creative is on. To pause, go back to the cat and click **Pause creative**: you return to survival with your inventory, and whatever is left stays in the bank.

<p align="center">
<img src="docs/screenshots/creative-1-start.png" alt="Tooltip of the Start creative button" width="40%">
<img src="docs/screenshots/creative-2-clock.png" alt="Creative on, with the clock next to the hotbar" width="58%">
</p>

The cat's creative is for building only. The menu shows nothing but building blocks, and tabs without any disappear. Chests, crafting tables and machines don't open, dropped items don't go into your inventory, and you can't attack or earn advancements while it's on.

<p align="center">
<img src="docs/screenshots/creative-3-menu.png" alt="Creative menu with building blocks only" width="49%">
<img src="docs/screenshots/creative-4-chest.png" alt="The chest won't open in the cat's creative" width="49%">
</p>

While the cat's creative is on, you wear the Wizard Cat mask, glow even in the dark and leave a trail of golden and lilac sparkles. Everyone around can see it, and it all goes away when creative is paused or runs out. The mask doesn't take your helmet slot.

<p align="center">
<img src="docs/screenshots/creative-5-aura-day.png" alt="Player with the cat mask and sparkles, by day" width="40%">
<img src="docs/screenshots/creative-6-aura-night.png" alt="The same player glowing at night" width="40%">
</p>

<p><img src="docs/titles/when-time-runs-out.png" alt="When Time Runs Out" height="60"></p>

The cat warns you when there is 1 minute left and when there are 10 seconds left. When the bank hits zero, you go back to survival with the inventory you had before. If you're flying, you float down slowly and take no fall damage.

Dying in creative or changing the game mode with a command also ends the session: your survival inventory comes back, and the time left stays in the bank.

<p align="center">
<img src="docs/screenshots/end-1-warning.png" alt="1 minute of creative left warning" width="49%">
<img src="docs/screenshots/end-2-flying.png" alt="The player floating down after time ran out" width="49%">
</p>

<a name="left-out"></a>
<p><img src="docs/titles/left-out.png" alt="Left Out" height="60"></p>

- **Advancements:** collections (every biome, every food…), advancements that need more than 2 players and a few jokes. Advancements with 6 or more requirements are treated as collections automatically, including ones from mods Creative Cat doesn't know about.
- **Items in creative:** ores and valuable items, progression blocks (enchanting table, anvil, beacon, conduit, respawn anchor…), TNT, machines and chests from mods, spawn eggs and the like. Water and lava buckets, paintings, item frames, armor stands, saplings and seeds are allowed.

<p><img src="docs/titles/configuration.png" alt="Configuration" height="60"></p>

The file `config/gatocriativo.json` is created the first time the world opens. Only the file of whoever hosts the world counts.

| Field | Default | What it does |
|---|---|---|
| `minutos_por_conquista` | 30 | How much creative each stamped advancement gives. |
| `distancia_do_gato_em_blocos` | 8 | How close to the cat you must be to use the scroll. |
| `itens_liberados_no_criativo` | empty | Items allowed even if banned, e.g. `"minecraft:lapis_block"`. |
| `itens_proibidos_no_criativo` | empty | Items removed from the cat's creative. To remove a whole mod: `"modid:*"`. |

After changing it, use `/gato recarregar` or reopen the world.

<p><img src="docs/titles/datapack-advancements.png" alt="Datapack Advancements" height="60"></p>

The excluded advancements and the name of each mod on the scroll live in `data/gatocriativo/conquistas/<namespace>.json`, one file per advancement namespace. You can override or add to them with a datapack:

```json
{
	"mod": "Name shown on the scroll",
	"excluidas": [
		"namespace:path/to/advancement"
	]
}
```

The `gatocriativo:proibidos` and `gatocriativo:permitidos` item tags and the `gatocriativo:inquebraveis` block tag can also be changed by datapack.

<p><img src="docs/titles/commands.png" alt="Commands" height="60"></p>

All of them need operator permission.

| Command | What it does |
|---|---|
| `/gato onde` | Tells where the cat is and what it's doing. |
| `/gato conquistas [player]` | How many advancements can still be picked, per mod. |
| `/gato oferece <advancement>` | Whether the cat offers an advancement and, if not, why. |
| `/gato banco [player] [minutes]` | Shows or changes the creative time in the bank. |
| `/gato cumprir [player]` | Instantly completes the picked advancement. |
| `/gato recarregar` | Reloads the config. |
| `/gato pao` · `dormir` · `acordar` | Changes the cat's mood (loaf, sleep, wake up). |
| `/gato sumir` | Removes the cat; the next bell ring creates a new one. |

<p><img src="docs/titles/building.png" alt="Building" height="60"></p>

With JDK 25 installed:

```
./gradlew build
```

The jar ends up in `build/libs/`.

<p><img src="docs/titles/license.png" alt="License" height="60"></p>

[MIT](LICENSE)
