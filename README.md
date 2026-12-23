# Iron Herb

**Plan an Ironman herb run with the seeds you already have.** Iron Herb combines your herbs, unfinished potions and potion doses to suggest how many seeds to plant. It also lists the secondary ingredients you can pick up along the way.

[Find Iron Herb on the RuneLite Plugin Hub](https://runelite.net/plugin-hub/show/iron-herb) · [Türkçe](#türkçe) · [Report a problem](https://github.com/Zytonex/iron-herb/issues)

## Version 1.1

This page describes the source on GitHub. The Plugin Hub version may differ while an update is under review.

![Iron Herb 1.1 with example data showing the next run, a run in progress, stock and settings](iron-herb.png)

*Example inventory. Each column shows a different view of the same sidebar.*

## Your first run

1. Open **Configuration → Plugin Hub** in RuneLite, search for **Iron Herb** and install the listed version.
2. Open your bank once. If you use the Seed Vault, open it too. Each store refreshes independently.
3. Select the leaf icon. Under **Settings**, set the number of patches you use and how many are disease-free.
4. Check **Run** for seed quantities. You can start planting immediately. The first detected planting fixes the plan for the run.

| Tab | What to look for |
| --- | --- |
| **Run** | Seeds to bring, protected patch suggestions and missing secondaries. After planting starts, each row shows how many seeds are left to plant. |
| **Stock** | Herbs, potion doses and seeds, plus a Super Combat breakdown and snapshot ages. Drag a herb name to reorder the list. Right-click to restore the order. |
| **Settings** | Choose herbs and patch counts. Click a priority bar to set a weight from 1 to 5. Select EN or TR at the top to switch languages. |

## How the plan works

**Balanced** picks the eligible herb with the lowest supply for each patch. With equal potion stocks, 499 kwuarm and 500 irit, the first patch goes to kwuarm. **Weighted** divides each supply by the priority you set, so higher weights get a larger share over time. Moving a row in Stock leaves the calculation unchanged.

- Every allocation adds the estimated harvest before the next patch is assigned. A herb drops out when its seeds run out. Your real Farming level limits planting. You can grow herbs for recipes above your current Herblore level.
- Grimy herbs, clean herbs and unfinished potions count equally. Three standard doses count as one herb. Stamina doses also count toward avantoe. Four Super Combat doses count as one torstol and four doses of each component potion.
- **Short** shows the number of missing ingredients for herbs you already own. Shared ingredients count once. Gaps below five are hidden. White berries assume you have a bush. The Super Combat estimate assumes you can decant components into four-dose bottles.
- If you plant outside the plan, Iron Herb adjusts the remaining split. The run ends when the planned seeds are planted or after 20 minutes without planting. Right-click the panel to reset it early.

<details>
<summary>Harvest estimates and limitations</summary>

The starting estimate assumes ultracompost and magic secateurs. After 20 observed outcomes, the planner uses the average from recorded harvests and cleared dead patches. The history counts matching inventory gains of 3–60 herbs during a harvest. A missed patch transition, a world hop or a herb sack can affect the estimate.

Set your own available and protected patch counts. Iron Herb does not determine which patches you have unlocked. The Seed Box, herb sack, potion storage and alternate recipes are outside the stock calculation.

</details>

## Data and controls

Iron Herb reads RuneLite events and displays advice in its own panel. You perform every game action. The plugin makes no network requests and has no file importer.

RuneLite stores relevant bank item counts, vault seed counts, settings, the current plan and aggregate harvest history per character. RuneLite may sync profile configuration according to your settings. Inventory counts come from the current session. Reopen your stores if you played on another device or the saved counts look stale.

## Türkçe

RuneLite Plugin Hub üzerinden **Iron Herb** eklentisini kur. Bankanı ve kullanıyorsan Seed Vault’u aç. Yaprak simgesine, ardından **EN** düğmesine tıkla. **Ayarlar** bölümünde kullandığın patch sayısını seç.

**Tur** ekranında hangi tohumdan kaç tane ekeceğini ve eksik malzemeleri görürsün. İlk ekim algılanınca plan sabitlenir. **Stok** sekmesinde ot adlarını sürükleyerek sıralamayı değiştirebilirsin. Ekim önceliklerini **Ayarlar** bölümünden düzenleyebilirsin.

## Development

The project targets Java 11. Run `gradle clean test jar` with JDK 17 and Gradle 8. The tests cover allocation, snapshot handling, patch events and both languages in RuneLite's sidebar. The Hub builds the plugin from its pinned commit.

[BSD 2-Clause License](LICENSE)
