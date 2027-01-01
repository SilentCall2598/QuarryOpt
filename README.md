# QuarryOpt

QuarryOpt reduces the server load from Extra Utilities 2 Quantum Quarries in Minecraft 1.12.2.
It caches item filters, clears fewer chunks between mining jobs and lets quarries collect drops directly.

**Players can join a server running QuarryOpt without installing it themselves.**

## Installation

Place the QuarryOpt JAR in your server's `mods` folder and restart the server. For singleplayer, use
your instance's `mods` folder.

QuarryOpt requires [Extra Utilities 2](https://www.curseforge.com/minecraft/mc-mods/extra-utilities) and [MixinBooter](https://www.curseforge.com/minecraft/mc-mods/mixin-booter).
I tested it in Divine Journey 2 with Forge 14.23.5.2860, Extra Utilities 2 1.9.9 and MixinBooter 10.7.

## Performance

In two five-minute Spark tests, quarry updates accounted for **8.17% of server-thread samples with
direct drop capture off** and **3.92% with it on**. That's a 52% reduction in this test.
Both runs used QuarryOpt 1.1.0. Direct drop capture was the only QuarryOpt setting I changed.

## Configuration

In singleplayer, open **Mods → QuarryOpt → Config** and click **Done** to apply your changes.
On a dedicated server, edit `config/quarryopt.cfg` and restart the server.

| Setting | What it does |
| --- | --- |
| `filterCache` | Reuses filter contents across item checks. |
| `filterFullCache` | Caches all 16 slots and filter settings together. Turn it off to cache one slot at a time. |
| `chunkResetRadius` | Use `1` for 3×3 cleanup or `2` for the original 5×5 area. Nether and End jobs always use 5×5. |
| `directDropCapture` | Sends eligible drops straight to the quarry without spawning them in the world. |
| `fixOreDictionaryFilter` | Makes **Match OreDic** compare the filter item with the incoming item. |

**Direct drop capture** skips item spawn events for the drops it collects. If your pack uses those
events to change or cancel drops, set `directDropCapture=false`. QuarryOpt ignores the old
`dropCapture` setting.

**Check your filters before enabling the ore dictionary fix.** It can change which items a filter
accepts, and Quantum Quarries destroy rejected drops.

[MIT License](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md)
