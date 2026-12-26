# tokaProfiles

玩家資料服務：以 UUID 為準保存每位玩家的名稱、歷史名稱、偏好與稱號，玩家可從 `/profile menu` 開啟「城市通」查看自己的資料。

## 主要功能

- **城市通**：玩家輸入 `/profile menu`，看到自己的名稱與識別碼。
- **功能入口**：城市通依權限與已啟用的插件列出傳送、錢包、商店、領地、獎勵、Discord、告示牌教學等項目；管理入口分為玩家資料、世界與保護、經濟與獎勵、公告與看板、伺服器管理。沒有啟用、缺少指令或無權使用的功能不會出現。
- **稱號**：管理員可設定玩家稱號，支援空白與色碼，最長 255 字元。稱號只用來顯示，不代表任何權限。
- **稱號收藏**：獎勵稱號加入收藏，由玩家選用或卸下；不自動取代目前稱號，也不授予權限。切換時會保留原有稱號供日後選回。
- **同名處理**：同名但 UUID 不同的玩家視為不同人；用名稱查詢時若對到多位，不會任選一位，請改用 UUID。

城市通首頁使用單一視窗；舊名稱清單每頁最多 8 筆；設施由領地管理內開啟。入口與位置見 [選單說明](docs/MENUS.md)。

## 玩家指令

| 指令 | 說明 |
| --- | --- |
| `/profile` | 顯示插件簡介與入口 |
| `/profile menu` | 開啟城市通查看自己的資料 |
| `/profile help` | 顯示說明 |
| `/profile collection` | 開啟自己的稱號收藏；城市通也有入口 |
| `/profile select <ID｜none>` | 選用已擁有的稱號，`none` 卸下；ID 提供自動補齊 |
| `/profile mytitle [稱號｜clear]` | 查看、設定或清除自己的稱號（需要 `tokaProfiles.title.self`） |

## 管理指令

| 指令 | 用法 | 說明 | 權限 |
| --- | --- | --- | --- |
| `/profile title` | `/profile title <玩家名稱或 UUID>` | 查看該玩家的稱號 | `tokaProfiles.title.admin` |
| `/profile title` | `/profile title <玩家名稱或 UUID> <稱號>` | 設定稱號 | `tokaProfiles.title.admin` |
| `/profile title` | `/profile title <玩家名稱或 UUID> clear` | 清除稱號 | `tokaProfiles.title.admin` |
| `/profile admin` | `/profile admin` | 開啟管理視窗 | 任一可用的管理項目權限 |
| `/profile <玩家>` | `/profile <玩家名稱或 UUID>` | 在遊戲內查看該玩家的總覽 | `tokaProfiles.note` |
| `/profile note` | `/profile note <玩家名稱或 UUID> [文字｜clear]` | 查看、取代或清除備註 | `tokaProfiles.note` |
| `/profile legacy` | `/profile legacy [list]` | 查看舊名稱 | `tokaProfiles.legacy` |
| `/profile legacy` | `/profile legacy confirm <舊名稱> <玩家>` | 指定歸屬，等待 `legacy.confirm-hours` 小時後生效 | `tokaProfiles.legacy` |
| `/profile legacy` | `/profile legacy approve <舊名稱> <玩家>` | 立即交給該玩家 | `tokaProfiles.legacy` |
| `/profile legacy` | `/profile legacy cancel <舊名稱>` | 取消等待中的指定 | `tokaProfiles.legacy` |
| `/profile plan` | `/profile plan <status｜mode｜fields>` | 管理 Plan 展示，見 [Plan 整合](#plan-整合) | `tokaProfiles.admin` |

`/profile titles` 與 `/profile title` 相同。`tokaProfiles.self` 預設所有人，可開啟城市通；`tokaProfiles.title.admin`、`tokaProfiles.note`、`tokaProfiles.legacy`、`tokaProfiles.admin` 預設 OP；`tokaProfiles.title.self` 與 `tokaProfiles.title.color`（自己的稱號可用色碼）預設無人。

身分節點 `toka.identity.admin`、`toka.identity.sponsor`、`toka.identity.linked` 預設無人，由權限群組授予，決定名稱標籤最前面的標記。

收藏稱號與自訂稱號可同時持有，目前一次選用一個，不疊加顯示。`none` 只卸下顯示，不刪除收藏。

稱號收藏需要 `tokaProfiles.self` 與 `tokaProfiles.title.collection`（預設開放），只能選用自己持有的稱號。`mytitle` 自訂文字仍使用原有獨立權限。收藏存在既有玩家資料的偏好欄位，不需轉換格式，支援 sqlite、json、yaml。備註、身分、歡迎狀態與舊名更新均保留稱號收藏。

可信插件可呼叫 `Main.grantCollectedTitle(UUID, id, title)`，回傳 `CompletableFuture<Boolean>`；同 ID、同內容可安全重試，不同內容不覆寫。`titleCollectionJson(UUID)` 回傳已持有的 ID 與文字。原有 `title()` 與 `updateTitle` API 保留。

## 設定 config.yml

變更後需重新啟動。

| key | 預設 | 說明 |
| --- | --- | --- |
| `language` | `zh-TW` | 訊息語言 |
| `storage.backend` | `sqlite` | `sqlite`、`json`、`yaml`；切換後端不會自動搬移既有資料，不能只改這裡 |
| `storage.queue-capacity` | `128` | 背景寫入佇列容量，滿了會拒絕寫入 |
| `storage.active-directory` | `storage` | 目前使用的資料目錄 |
| `help-lines-per-page` | `8` | `/profile help` 每頁行數 |
| `identity.tags.*` | 見檔案 | 各身分在名稱標籤最前面的標記，留空不顯示；需要 tokaDisplay |
| `nametag.title-suffix` | `§6-` | 稱號後面的分隔文字；需要 tokaDisplay |
| `title.self.max-length` | `16` | 玩家自訂稱號的字數上限，不含色碼 |
| `title.self.cooldown-seconds` | `300` | 兩次自訂稱號的間隔秒數 |
| `title.self.blocked-words` | 空白 | 自訂稱號不允許的用詞 |
| `legacy.confirm-hours` | `48` | 指定舊名稱歸屬後，等待幾小時生效 |
| `plan.mode`、`plan.fields` | `auto`、`all` | Plan 展示，可用指令即時切換 |

## 串接

以插件 `Main` 實例的 `profiles()` 取得玩家資料庫，服務尚未就緒時會丟出例外。

| 方法 | 參數 | 用途 |
| --- | --- | --- |
| `find` | UUID | 以 UUID 取得玩家資料 |
| `findByName` | 名稱 | 以名稱取得資料；對到多位時回傳空 |
| `resolveName` | 名稱 | 取得符合名稱的所有 UUID |
| `snapshot` | 無 | 取得全部玩家資料 |
| `put` | `Profile` | 新增或更新玩家資料（非同步） |
| `updateTitle` | UUID、稱號 | 更新稱號（非同步） |
| `Main` 實例的 `openCityPass` | 玩家 | 對玩家開啟城市通 |

### 舊名稱被帳號取回事件

舊名稱被某個帳號取回（登入自動判定或管理員確認）並已存檔後，會在**主執行緒**觸發 `dev.toka.profiles.event.LegacyResolvedEvent`，每個名稱一次；只涵蓋 tokaProfiles 啟動之後發生的取回，啟動前已取回的請在自己啟動時讀 `Main.legacyResolved()`（舊名稱對 UUID 的 Map，反射呼叫）。

| 欄位 | 說明 |
| --- | --- |
| `getOldName()` | 舊名稱 |
| `getUuid()` | 取回的帳號 UUID |

處理器只能為這一位玩家做事：不可掃描全部領地、區域或帳戶，不可阻塞磁碟或網路，儲存交給自己既有的非同步或批次流程。不依賴 tokaProfiles 編譯的插件可用反射註冊：

```java
Plugin profiles = getServer().getPluginManager().getPlugin("tokaProfiles");
Class<?> type = profiles.getClass().getClassLoader().loadClass("dev.toka.profiles.event.LegacyResolvedEvent");
Method name = type.getMethod("getOldName"), uuid = type.getMethod("getUuid");
Listener listener = new Listener() {};
getServer().getPluginManager().registerEvent(type.asSubclass(Event.class), listener, EventPriority.NORMAL,
        (l, e) -> onLegacy((String) name.invoke(e), (UUID) uuid.invoke(e)), this);
// tokaProfiles 重新啟用時先 HandlerList.unregisterAll(listener) 再註冊；停用時也要移除
```

`Profile` 提供 `uuid()`、`profileId()`、`name()`、`aliases()`、`preferences()`、`legacyId()`、`title()`；`profileId()` 與 `uuid()` 相同。

## 疑難排解

- **用名稱設定稱號失敗？** 可能有多位玩家同名，請改用 UUID。

### Plan 整合

提供 `exists`（玩家資料是否存在）、`title`（稱號）、`count`（全服資料筆數）、`titled`（有稱號人數與比例），不含歷史名稱、舊 ID 或偏好。資料庫未就緒時回報未就緒，不顯示空資料。

模式 `plan.mode`：`auto`（預設，偵測到可用的 Plan 即啟用）、`enable`（未就緒時提示）、`disable`（不提供資料）。欄位 `plan.fields`：`all`（預設）、`none` 或指定欄位。

管理指令：`/profile plan status`、`/profile plan mode <auto|enable|disable>`、`/profile plan fields <all|none|欄位...>`，變更即時套用並寫回設定。API（主執行緒）：`planStatusJson()`、`configurePlan(String mode, String[] fields)`，null 表示沿用。

停用欄位或修改欄位文字不會刪除 Plan 已保存的資料；資料保留與閱覽權限由 Plan 管理。

## 依賴

### 必要

| 項目 | 用途 |
| --- | --- |
| Nukkit | 伺服器核心 |

### 選用

| 項目 | 用途 |
| --- | --- |
| LuckPerms | 讀取離線玩家的身分 |
| tokaAnchor | 伺服器管理入口 |
| tokaDiscordLink | 城市通的 Discord 入口 |
| tokaDisplay | 名稱標籤顯示稱號 |
| tokaEconomy | 城市通的錢包 |
| tokaLand | 城市通的領地入口 |
| tokaPortal | 城市通的傳送入口 |
| tokaProtect | 城市通的保護入口 |
| tokaRegions | 顯示戶籍、區域管理入口 |
| tokaRewards | 顯示簽到紀錄 |
| tokaShop | 城市通的商店入口 |
| tokaSigns | 告示牌教學與管理入口 |
| tokaTrain | 列車管理入口 |
| tokaWorlds | 世界管理入口 |
| Plan | 統計展示 |

jar 內已包含，不需另外安裝：tokaStorage（GPL-3.0）、tokaI18n（GPL-3.0）、Gson（Apache-2.0）、SnakeYAML（Apache-2.0）、SQLite JDBC（Apache-2.0）、SLF4J（MIT）。

Java 版本見 `pom.xml`。建置：`build.ps1`。

## 授權

以 [GNU General Public License v3.0](LICENSE) 授權。

Copyright © zisunny104 與貢獻者。

[授權沿革與致謝](ACKNOWLEDGMENTS.md)

管理 → 伺服器管理包含 Anchor 與 Discord 入口，各自依插件狀態與管理權限顯示。


## 指令入口

`/profile` 顯示插件簡介與可用入口，`/profile help` 查看完整指令說明。
`/profile menu` 開啟一般視窗，依原有功能權限提供操作。
`/profile admin` 開啟管理視窗，需具備對應管理權限。
後台使用文字指令；視窗需在遊戲內開啟。

列車管理位於「管理 → 世界與保護 → 列車管理」，需要 `tokatrain.admin`。入口會核對插件、指令及子指令是否可用，舊版 Train 未提供管理視窗時不顯示。完整分類見 [城市通選單](docs/MENUS.md)。
