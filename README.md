# Iron Herb

Plan an Ironman herb run from your bank, inventory and Seed Vault. Iron Herb suggests which seeds to take, tracks how many are left to plant and lists the ingredients you can gather along the way.

[Plugin Hub](https://runelite.net/plugin-hub/show/iron-herb) · [Türkçe](#türkçe) · [Report a problem](https://github.com/Zytonex/iron-herb/issues)

![Iron Herb 1.5.1 showing the next run, a run in progress, stock and settings with sample data](iron-herb.png)

*Each column shows a different view of the sidebar. The example uses fictional supplies. The Plugin Hub build can lag behind the source on GitHub while an update is under review.*

## Your first run

1. Search for **Iron Herb** in the RuneLite Plugin Hub. Install it and open the leaf icon.
2. Open the bank and, if you use it, the Seed Vault. Iron Herb remembers them separately and refreshes each when you open it. After upgrading, open them once to include newly tracked items.
3. In **Settings**, choose the herbs you want, your patch count and how many patches are disease-free.
4. Check **Run** and take the listed seeds. Hover over an herb to see why it was chosen. The first detected planting locks the plan automatically.

If you plant something outside the plan, only the remaining split changes. The run ends after the last planned planting or 20 minutes without planting. Right-click the panel to reset a run early. After a restart the quantities stay locked and the tooltip shows current supplies.

## What's new in 1.5.1

- **Plan ahead.** Smart priority weighs supplies, long-term priorities and observed potion use. An herb can still be worth growing before you reach the Herblore level for its potion.
- **Account for planted herbs.** The next plan includes expected harvests from confirmed plantings for up to 24 hours. Picking herbs reduces only that patch’s estimate, even across a world hop. Clearing, death and replanting remove the old estimate when detected.
- **Bring the right seeds.** The panel shows how many seeds to take from the Seed Vault. A single optional note suggests a missing seed only if adding one would win a patch.
- **Check supplies.** Expand **Last 7 days** for observed doses and estimated days left. **Ready to brew** shows one possible batch at your current Herblore level. Drag stock rows to reorder them without changing priority.

## How the plan works

Only enabled herbs you have seeds and the Farming level for can win a patch. Grimy herbs, clean herbs and unfinished potions count equally. Three standard doses count as one herb. Stamina also counts toward avantoe. Four Super Combat doses count as one torstol and four doses of each component potion.

The planner assigns one patch at a time, adding its expected harvest before choosing again. Smart priority is on by default. Use **Default** for built-in priorities or **Custom** for your own ranks.

| Score | What affects it |
| --- | --- |
| Stock · up to 40 | Low supplies score higher. If herbs without matching secondaries exceed two runs of harvests, the stock score gradually drops by up to 20% at four runs. |
| Long-term priority · up to 35 | A higher rank starts stronger. Each patch already assigned to that herb reduces this part of its score for the rest of the run. |
| Consumption · up to 25 | Estimated weekly demand relative to supplies. At least four doses across two different days are needed. A single busy day is capped at twice the next busiest day for planning. |

Turn off Smart priority to choose **Balanced** for equal importance or **Weighted** to divide each supply by its assigned rank. A missing seed never occupies a slot. The seed note favours the earliest selection in a trial plan, then higher rank.

<details>
<summary>Estimates and limitations</summary>

- The starting estimate assumes ultracompost and magic secateurs. After 20 observed outcomes, Iron Herb uses recorded yields and cleared dead patches. Unobserved plantings and item changes can affect estimates.
- **Short** counts missing ingredients for herbs you already own. Gaps below five are hidden. Shared ingredients count once. White berries assume you have a bush.
- **Ready to brew** uses unfinished potions first, shares vials of water and ingredients in a fixed recipe order and assumes cleaning, grinding and decanting. Super Combat uses existing component potions only. No projected harvest is added to stock or brewing counts.
- A tracked Drink selection must be followed within two game ticks by the corresponding one-dose inventory change. Simultaneous bank updates are excluded. The average includes quiet days since the first retained record, up to seven calendar days. Stamina and Super energy are tracked separately. A dash means there is too little history.
- Iron Herb cannot infer unlocked patches or drinks taken while it was off. Seed Box, herb sack, potion storage and alternate recipes are outside the stock calculation.

</details>

## Data and controls

Iron Herb observes RuneLite events and displays advice in its sidebar. You perform every game action. The plugin makes no network requests and has no file importer.

RuneLite stores relevant bank counts, vault seed counts, settings, the current plan, confirmed plantings, partial harvests, harvest statistics and seven days of dose totals in your character profile. RuneLite may sync profile configuration according to your settings. Inventory counts come from the current session. Reopen your stores if you played on another device.

## Türkçe

**Iron Herb**, bankana, çantana ve Seed Vault’a bakarak hangi tohumdan kaç tane götüreceğini önerir. Oyun içindeki tüm işlemleri sen yaparsın.

1. RuneLite Plugin Hub’dan **Iron Herb** eklentisini kur. Yaprak simgesine, ardından Türkçe için **EN** düğmesine tıkla.
2. Bankanı ve kullanıyorsan Seed Vault’u bir kez aç. İkisi ayrı ayrı hatırlanır ve açıldığında güncellenir.
3. **Ayarlar** bölümünden otları, patch sayısını ve hastalıktan korunan patch sayısını seç.
4. **Tur** sekmesinde planı ve eksik malzemeleri gör. Otun üzerine geldiğinde neden seçildiğini okuyabilirsin.

İlk ekim algılandığında plan sabitlenir. Plan dışına çıkarsan kalan dağılım yeniden hesaplanır. Son ekimden 20 dakika sonra yarım kalan tur sıfırlanır. Ekili otlar 24 saate kadar hatırlanır. Her topladığın ot, yalnızca o patch’in tahmini hasadından düşer.

**Akıllı öncelik** stok ihtiyacına 40, uzun vadeli öneme 35, tüketim alışkanlığına 25 puana kadar verir. İkinci malzemesi eksik otlar iki turluk hasadı geçince stok puanı kademeli olarak düşer. Dört turluk birikimde indirim %20’ye ulaşır. **Denk gelirsen al** notu yalnızca bir tohum edinmenin planı değiştireceği durumlarda görünür.

**Stok** sekmesinde satırları sürükleyerek sırayı değiştirebilirsin. **Son 7 gün** hazır dozların tahmini kaç gün yeteceğini, **Üretilebilir** ise elindeki malzemelerle hangi iksirleri hazırlayabileceğini gösterir. Tahmini hasat bu sayılara eklenmez.

## Development

The project targets Java 11. Run `gradle clean test jar` with JDK 17 and Gradle 8. The tests cover allocation, snapshots, dose tracking, patch events and the sidebar in both languages. The Hub builds the plugin from its pinned commit.

[BSD 2-Clause License](LICENSE)
