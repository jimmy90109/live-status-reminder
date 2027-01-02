# Google Play 版本狀態

本文件只記錄既有 LiveStatus App 的版本更新狀態與可驗證產物。首次上架設定、Production access、封閉測試資格及商店初始建置不在此追蹤。

## 目前狀態

| 軌道／項目 | 已確認狀態 |
| --- | --- |
| Alpha 最新上傳 | `2608060 (1.0.6)`，2026-08-06 已發布 |
| Alpha 最新通過 | `2608060 (1.0.6)`，2026-08-06 23:46 通過審查並可供測試人員使用 |
| 公開測試最新發布 | `2701010 (1.4.3)`；2027-01-02 使用者回報過審，Play API 確認為已發布 |
| 公開測試待審 | 無 |
| Production | `2701010 (1.4.3)`；2027-01-02 經 Play API 確認為已發布；實際上線時間與 rollout 比例未由此 API 回傳 |
| Production 待審 | 無 |

Google Play：<https://play.google.com/store/apps/details?id=com.github.jimmy90109.livestatus>

## 1.4.3 發版產物（2701010）

| 項目 | 紀錄 |
| --- | --- |
| 狀態 | 2027-01-02 使用者回報過審；Play API 確認 Beta 公開測試與 Production 的 `2701010 (1.4.3)` 均為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`；實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 實際變更 | 小米限定 LINE 通話功能新增預設關閉的去識別化「LINE 通話診斷」頁；重構首頁與設定／工具頁導覽架構（Navigation 3 與獨立工具 Activity）；嘉義市 YouBike 騎乘補助延長至 2027-12-31（2028-01-01 起恢復原價）；更新內建 YouBike 站點索引 |
| 來源 revision | `7afcefd6e78aff372ff4d26382bd522e7dd396f6`（`develop`）加本次未提交的版本、YouBike 索引、README 與商店文件變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `954c684fd4afb3a64a5fbe9d6c7f3002ef1ebbacb39a0724c914ebabd87dbb65`；Play 上傳回傳一致 |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.4.3-2701010.zip`；同建置，ABI／函式庫路徑，已上傳 |
| Symbols SHA-256 | `1a11f9eb5c7bfa2695befca86edfe3803942665092d9d599045f12b298a75ea9` |
| YouBike 索引 | `generatedAt=2027-01-01T10:51:02+00:00`，TDX 來源 10,036 筆，14 服務區域完整；較 `2612300` 新增 16 筆、移除 14 筆（淨增 2 筆），較 `2612310` 淨增 6 筆 |
| 本機驗證 | `python3 tools/update_youbike_station_index.py`、`./gradlew verifyReleaseSigning test lintRelease bundleRelease`、`jarsigner -verify`、`git diff --check` 均通過；394 tests、0 failures、0 errors、0 skipped，簽章自簽／無時間戳為既有警告 |
| Play 驗證 | `gplay validate` 核對 package、`1.4.3`/`2701010`、minSdk 36、targetSdk 37，0 blocking、4 warnings、9 info、2 manual follow-up（ready）；同一 edit 上傳 AAB／nativeCode symbols、更新 Beta track、validate 與 commit 成功 |
| 人工檢查限制 | 本輪未操作 Play Console；API 無法完整驗證資料安全、政策聲明、裝置支援變化、國家／地區、測試者設定與實際 Production rollout 比例 |
| 後續 | Beta 公開測試與 Production 均已發布；Git commit／push／PR、tag 與 GitHub Release 尚未執行 |

## 1.4.3 前次公測產物（2612310）

| 項目 | 紀錄 |
| --- | --- |
| 狀態 | 2026-12-31 已透過 `gplay` 上傳 signed AAB 與 native debug symbols、更新 Beta 軌道（軌道內 100%）並完成 `edits commit`；2027-01-01 使用者回報過審，Play API 確認 Beta 公開測試的 `2612310 (1.4.3)` 為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`（實際過審／上線時間未由 API 回傳）；未操作 Production（Production 仍為 `2612300 (1.4.2)`） |
| 實際變更 | 小米限定 LINE 通話功能新增預設關閉的去識別化「LINE 通話診斷」頁；重構首頁與設定／工具頁導覽架構（Navigation 3 與獨立工具 Activity）；更新內建 YouBike 站點索引 |
| 來源 revision | `6a37da63f4a5e1fd473da3ba25ce6906d2cb5a78`（`develop`）加本次未提交的版本、YouBike 索引、README 與商店文件變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `c13c344a21bf886366af2f76f075920d158a4bf4bb33447fc3868eddce133f89`；Play 上傳回傳一致 |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.4.3-2612310.zip`；同建置，ABI／函式庫路徑，已上傳 |
| Symbols SHA-256 | `1a11f9eb5c7bfa2695befca86edfe3803942665092d9d599045f12b298a75ea9` |
| YouBike 索引 | `generatedAt=2026-12-31T10:58:01+00:00`，TDX 來源 10,030 筆，14 服務區域完整；較 `2612300` 新增 9 筆、移除 13 筆（淨減 4 筆） |
| 本機驗證 | `python3 tools/update_youbike_station_index.py`、`./gradlew verifyReleaseSigning test lintRelease bundleRelease`、`jarsigner -verify`、`git diff --check` 均通過；394 tests、0 failures、0 errors、0 skipped，簽章自簽／無時間戳為既有警告 |
| Play 驗證 | `gplay validate` 核對 package、`1.4.3`/`2612310`、minSdk 36、targetSdk 37，0 blocking、4 warnings、9 info、2 manual follow-up（ready）；同一 edit 上傳 AAB／nativeCode symbols、更新 Beta track、validate 與 commit 成功 |
| 人工檢查限制 | 本輪未操作 Play Console；API 無法完整驗證資料安全、政策聲明、裝置支援變化、國家／地區與測試者設定 |
| 後續 | Beta 公開測試已發布；Production、Git commit／push／PR、tag 與 GitHub Release 尚未執行 |

## 1.4.2 發版產物（2612300）

| 項目 | 紀錄 |
| --- | --- |
| 狀態 | 2026-12-30 使用者回報過審；Play API 確認 Beta 公開測試與 Production 的 `2612300 (1.4.2)` 均為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`；實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 實際變更 | 改善 Uber Eats 繁體中文常駐通知取餐與即將抵達階段辨識；新增 YouBike 費率排程規則並更新新竹科學園區 2026-12-01 起補助；期間限定截止後首頁預設分類切回交通／乘車碼；更新內建 YouBike 站點索引 |
| 來源 revision | `e141b41acd17765ba2bccb2df698feb84434fc88`（`develop`）加本次未提交的版本、YouBike 索引與商店文件變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `aba036d3ac9f12506ab55425155af2ffa886aef72bc5acbc7a0e661aa569864f`；Play 上傳回傳一致 |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.4.2-2612300.zip`；同建置，ABI／函式庫路徑，已上傳 |
| Symbols SHA-256 | `a21faa0862a9e1e3cdb18d33b09408eb32e7f7dfc847f3ffc8623028d65134e6` |
| YouBike 索引 | `generatedAt=2026-12-30T05:05:01+00:00`，TDX 來源 10,034 筆，14 服務區域完整；較 `2611281` 新增 159 筆、移除 4 筆（淨增 155 筆） |
| 本機驗證 | `python3 tools/update_youbike_station_index.py`、`./gradlew verifyReleaseSigning test lintRelease bundleRelease`、`jarsigner -verify`、`git diff --check` 均通過；387 tests、0 failures、0 errors、0 skipped，簽章自簽／無時間戳為既有警告 |
| Play 驗證 | `gplay validate` 核對 package、`1.4.2`/`2612300`、minSdk 36、targetSdk 37，0 blocking、4 warnings、9 info、2 manual follow-up（ready）；同一 edit 上傳 AAB／nativeCode symbols、更新 Beta track、validate 與 commit 成功 |
| 人工檢查限制 | 本輪未操作 Play Console；API 無法完整驗證資料安全、政策聲明、裝置支援變化、國家／地區、測試者設定與發布總覽（目前 API 讀回為 `RELEASE_LIFECYCLE_STATE_NOT_SENT_FOR_REVIEW`，須至 Play Console 確認送審） |
| 後續 | Beta 公開測試與 Production 均已發布；Git commit／push／PR、tag 與 GitHub Release 尚未執行 |

## 1.4.1 通知文案簡化公測發布（2611281）

| 項目 | 紀錄 |
| --- | --- |
| 狀態 | 2026-11-28 提交 Beta 公開測試；2026-11-29 使用者回報過審，Play API 確認 `RELEASE_LIFECYCLE_STATE_PUBLISHED`。軌道內 100%，實際過審／上線時間未由 API 回傳；未操作 Production |
| 實際變更 | 通知票所進度縮為百分比，移除更新時間與冗長的已回報標籤，保留票差；發布說明沿用上一版，不提選舉 |
| 來源 revision | `7585d860b3540570d4d803043670c5041795ff82` 加未提交變更；來源輸入 SHA-256 `351ccc56cc7faa215e59c0375dfb8b4ebfeeb7b3ab04fbc579dce98691a8d43d`（計算範圍同下版） |
| AAB | `/tmp/LiveStatus-1.4.1-2611281/LiveStatus-1.4.1-2611281.aab` |
| AAB SHA-256 | `4c594d9bfdab55ad9b2cfde005d664eaf7255c3f523a693f0a0bf7130a07b8c8`；Play 上傳回傳一致 |
| Native debug symbols | `/tmp/LiveStatus-1.4.1-2611281/native-debug-symbols-1.4.1-2611281.zip`；同建置，已上傳 |
| Symbols SHA-256 | `40892a3aebbf3c585eb4d5a0c4594d6ed9f39b55d63428839d99c7c13e9ff973` |
| YouBike 索引 | `generatedAt=2026-11-28T09:22:01+00:00`，9,879 筆，14 服務區域；相較 2611280 站點新增 0、移除 0 |
| 本機驗證 | `python3 tools/update_youbike_station_index.py`、`./gradlew verifyReleaseSigning test lintRelease bundleRelease`、`jarsigner -verify`、`git diff --check` 均通過；380 tests、0 failures、0 errors，簽章自簽／無時間戳為既有警告 |
| Play 驗證 | 版本與 package 核對成功，預檢 0 blocking、4 warnings、2 Console 人工確認項目；同一 edit 上傳 AAB／symbols、設定 Beta、validate、送審 commit 成功 |
| 人工檢查限制 | 未操作 Console；API 無法完整驗證資料安全、政策聲明、裝置支援、國家／地區及測試者設定。本輪未新增權限或資料流 |
| 後續 | 公測已發布；Production、Git commit／push 等後續階段尚未執行 |

## 1.4.1 官方資料更新送審（2611280）

2026-11-28 本輪送審前讀回，API 已確認此版本為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`。下表保留提交時紀錄。

| 項目 | 紀錄 |
| --- | --- |
| 狀態 | 2026-11-28 Beta 公開測試提交成功，API 讀回 `RELEASE_LIFECYCLE_STATE_IN_REVIEW`；軌道內 100%，未操作 Production |
| 來源 revision | `7585d860b3540570d4d803043670c5041795ff82` 加目前未提交變更；來源輸入 SHA-256 `64334c9af47eaa01e3259268f3801a65d62973fbc29a1f013c16d083a3d6668b`（app/src、Gradle 設定及 wrapper 路徑與內容） |
| 實際內容 | 官方 CC／TC 真實資料串接、零回報等待、午夜截止、手動移除停止、已結束介面；22 縣市實際 HTML 解析成功，Pixel 9 背景資料時間持續前進。尚未驗證非零實際票數與排名變化 |
| 發布說明 | 延續 1.4.1 移除 Google 時鐘／台北捷運 GO 專用支援及更新 YouBike 資料；依使用者要求不提選舉功能 |
| AAB | `/tmp/LiveStatus-1.4.1-2611280/LiveStatus-1.4.1-2611280.aab` |
| AAB SHA-256 | `9c4d578b6684841e0a192d0d1e1c7be362cf0e9ef0d5fda19ef45bcb1a13b747`；Play 回傳雜湊一致 |
| Native debug symbols | `/tmp/LiveStatus-1.4.1-2611280/native-debug-symbols-1.4.1-2611280.zip`；同建置，ABI／函式庫路徑，已上傳 |
| Symbols SHA-256 | `376075c8313f7f420670c22b6c4978cc762ca61b6ede4dfc052c8607bef3000f` |
| YouBike 索引 | `generatedAt=2026-11-28T08:39:01+00:00`，9,879 筆；與前一份 2611270 準備產物站點內容相同，相較 Git HEAD 新增 20、移除 0，服務區域完整 |
| 本機驗證 | `python3 tools/update_youbike_station_index.py` 成功；`./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功，380 tests、0 failures、0 errors；`jarsigner -verify` 通過（既有自簽與無時間戳警告）；`git diff --check` 通過 |
| Play 驗證 | `gplay validate` 核對 package、1.4.1／2611280、minSdk 36、targetSdk 37，0 blocking、4 warnings、2 Console 人工確認項目；同一 edit 的 AAB、nativeCode symbols、Beta 設定、validate 及送審 commit 全部成功 |
| 人工檢查限制 | 本輪未操作 Console；API 無法確認資料安全表單、政策聲明、裝置支援損失、國家／地區與測試者設定。隱私及資料安全本機文件已更新，不將 API 預檢視為上述項目均已確認 |
| 後續 | 等使用者回報審查結果或要求查詢後再續接；不輪詢、不自動發布 Production；本輪未 commit／push Git |

## 1.4.1 舊產物歷程（2611270）

2026-11-28 使用者另以 Console 操作後回報公測已過審；本輪 Play API 已確認此版本為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`。下表保留較早 CLI 操作紀錄。

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2611270 (1.4.1)`；2026-11-28 已上傳至未提交的 Beta edit，尚未送審 |
| 來源 revision | `7585d860b3540570d4d803043670c5041795ff82`；分支 `codex/limited-election-live-update`，包含期間限定準備功能，正式追蹤仍不可啟用；建置時另含未提交版本與 YouBike 索引變更 |
| 發布說明 | 移除 Google 時鐘／台北捷運 GO 專用支援、更新 YouBike 資料；未提選舉功能。商店完整說明同步精簡為 2,394 字並移除上述已停用支援 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `8d0b19507d72a5a32cf407c8dffe500aaa4b6b5a974998595bba41c9a25ae980`；Play 上傳回傳雜湊一致 |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.4.1-2611270.zip`；同一建置，ZIP 路徑為 ABI／函式庫名稱 |
| Symbols SHA-256 | `207aa4742d25e257c9b2c9993d709ebdcb6eaf7287ce5aeb05447e0f6b8666ba` |
| YouBike 索引 | `generatedAt=2026-11-27T15:47:01+00:00`，TDX 來源 9,879 筆；新增 20 筆、移除 0 筆，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；JVM 結果共 362 tests、0 failures、0 errors；`jarsigner -verify` 通過（自簽憑證／無時間戳為既有警告）；Beta `gplay validate` 核對版本、minSdk=36、targetSdk=37，0 blocking、4 warnings、2 manual follow-up；`git diff --check` 通過 |
| Play 已完成 | 同一 edit 的 AAB、nativeCode symbols、zh-TW 商店說明上傳／更新成功；Beta 設為 `completed`（軌道內 100%）、版本 2611270，已讀回核對 |
| 阻擋狀態 | `gplay edits validate` 連續兩次回傳 HTTP 403 `The caller does not have permission`；未執行 commit，尚未提交審查。認證 doctor 正常，edit 仍有效；403 原因尚未確定；CLI 的權限提示為推測，不能據此認定帳號權限遭移除。使用者截圖確認帳號有效，AAB／symbols／listing／track 寫入均已成功；仍需核對該 App 實際權限及 Console 前景服務聲明後續接原 edit，不要重複上傳 |
| 已發布 Beta | 讀回仍為 `2611210 (1.4.0)`／`RELEASE_LIFECYCLE_STATE_PUBLISHED` |
| Play 人工確認 | Safari 電腦操作未獲允許，尚未檢查 Console 發布總覽、裝置支援、國家／地區、測試者設定與政策聲明（含新宣告的 dataSync 前景服務）；不能將 CLI preflight 視為政策聲明已完成 |
| 模擬示範影片 | 2026-11-28 已以獨立的一般 Pixel 9 模擬器（Android 17）錄製 Debug 流程；52 秒、720×1616、H.264，包含使用者選縣市及主動啟動、背景更新、模擬完成、再次啟動與通知停止；停止後通知已清除，服務查詢未見 ElectionTrackingService。影片路徑 `/tmp/LiveStatus-1.4.1-2611270/LiveStatus-1.4.1-foreground-service-demo-Pixel9.mp4`；SHA-256 `08fea0790c0a991c73de393f16257af4b38af17947a461c1cdf373f77e4ae63a`；已完整解碼無錯誤。尚未上傳影片或完成 Console 聲明，仍未送審；影片中的模擬入口與來源僅存在 Debug 版，不能描述為送審 AAB 已可操作的正式功能 |
| Production | 未修改 |

## 1.4.0 發版產物（2611210）

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2611210 (1.4.0)`；2026-11-22 確認 Beta 公開測試與 Production 均已發布 |
| 來源 revision | `9bfb2a41a5f68505e5d8da2f6bfe775482e0786b`；建置時工作目錄另含未提交的版本、YouBike 索引、README 與商店發布說明變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `2fc663149db9c38b512f2c934a86cf112927680dc43c1a306a750d90ad117587` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.4.0-2611210.zip` |
| Symbols SHA-256 | `ddd62dcb16fd8b671ba03b40c24d57d91a8159384af5197c1e3232a009729e95` |
| YouBike 索引 | `generatedAt=2026-11-21T14:46:01+00:00`，TDX 來源 9,859 筆；較前版新增 98 筆、移除 1 筆，淨增 97 筆，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease assembleDebug lintDebug` 成功；370 項 JVM 測試無失敗；Debug／Release lint 無錯誤、各 14 項警告；`jarsigner -verify` 確認 AAB 簽章有效；Beta 的 `gplay validate` 核對 package、版本、minSdk=36 與 targetSdk=37，0 blocking、4 warnings、2 manual follow-up，判定 ready；`gplay edits validate` 成功；`git diff --check` 通過 |
| Play 狀態 | Signed AAB 與同一建置的 native debug symbols 已上傳，Beta 軌道內設定 100% 推出，繁體中文發布說明已套用；2026-11-21 edit commit 成功並進入審查；2026-11-22 使用者回報已過審，Play API 確認 Beta 與 Production 的 `2611210` 均為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`；確認日期非實際上線日期 |
| 發布地區 | Beta API 確認為台灣與香港，與 Production 同步 |
| Production | `2611210 (1.4.0)` 已發布；Play API 未回傳實際上線時間或 rollout 比例，未另行確認是否為 100% 全面推出 |
| Play 人工確認 | Safari 電腦操作未獲允許，尚未檢查 Console 發布總覽、裝置支援變化、測試者設定與完整政策聲明；CLI preflight 警告為 exact alarm、notification listener、AGP metadata 及未提供離線 app-content inventory |

## 1.3.2 發版產物（2611090）

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2611090 (1.3.2)`；2026-11-19 確認 Beta 公開測試與 Production 均已發布 |
| 來源 revision | `02107daef42e18036f7f5bfd8fce8cf1ab703773`；建置時工作目錄另含未提交的版本、YouBike 索引與商店發布說明變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `2a79d391958e67ffa2ee9c2aaecfc6a77b1fdbb532739fcbf06a744b7135833c` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.3.2-2611090.zip` |
| Symbols SHA-256 | `462bb54f730d3f5b4b886d74c3c0b796e44dffcc4a517c20def636b5973d3ebd` |
| YouBike 索引 | `generatedAt=2026-11-09T09:02:01+00:00`，TDX 來源 9,762 筆；較前版新增 95 筆、移除 10 筆，淨增 85 筆，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；`jarsigner -verify` 確認 AAB 簽章有效；Beta 的 `gplay validate` 核對 package、版本、minSdk=36 與 targetSdk=37，0 blocking、4 warnings、2 manual follow-up，判定 ready；`gplay edits validate` 成功；`git diff --check` 通過 |
| Play 狀態 | 2026-11-09 Signed AAB 與同一建置的 native debug symbols 已上傳並送交 Beta 審查；2026-11-19 使用者回報已過審，Play API 確認 Beta 與 Production 的 `2611090` 均為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`；確認日期非實際上線日期 |
| Production | `2611090 (1.3.2)` 已發布；Play API 未回傳實際上線時間或 rollout 比例，未另行確認是否為 100% 全面推出 |
| Play 人工確認 | Safari 電腦操作未獲允許，尚未檢查 Console 發布總覽、裝置支援變化、國家／地區、測試者設定與完整政策聲明；CLI preflight 警告為 exact alarm、notification listener、AGP metadata 及未提供離線 app-content inventory |

## 1.3.1 發版產物（2610120）

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2610120 (1.3.1)`；2026-11-09 確認 Beta 公開測試與 Production 均已發布 |
| 來源 revision | `2dd469d35bf0edb08b8b730e5e932c2eac8f81c0`；建置時工作目錄另含未提交的版本、YouBike 索引與商店發布說明變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `c67aa7ef197d16f1fea2144b15a238479535053b3d43ca1c230e16791744c01e` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.3.1-2610120.zip` |
| Symbols SHA-256 | `9a9125c48e53cf3f4433a859bf47668bedfec5fa8eebe5a848effd929cb426da` |
| YouBike 索引 | `generatedAt=2026-10-12T04:26:02+00:00`，TDX 來源 9,677 筆；較 `2610110` 站點內容與服務區域皆無差異，只有產生時間更新 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；`jarsigner -verify` 確認 AAB 簽章有效；Beta 的 `gplay validate` 核對 package、版本、minSdk=36 與 targetSdk=37，0 blocking、4 warnings、2 manual follow-up，判定 ready；`gplay edits validate` 成功 |
| Play 狀態 | 2026-10-12 Signed AAB 與同一建置的 native debug symbols 已上傳並送交 Beta 審查；2026-11-09 使用者回報已上正式版，Play API 確認 Beta 與 Production 的 `2610120` 均為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`；確認日期非實際上線日期 |
| Production | `2610120 (1.3.1)` 已發布；Play API 未回傳實際上線時間或 rollout 比例，未另行確認是否為 100% 全面推出 |
| Play 人工確認 | Safari 電腦操作未獲允許，尚未檢查 Console 發布總覽、裝置支援變化、國家／地區、測試者設定與完整政策聲明；CLI preflight 警告為 exact alarm、notification listener、AGP metadata 及未提供離線 app-content inventory |

## 1.3.0 發版產物（2610110）

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2610110 (1.3.0)`；2026-10-12 確認 Beta 公開測試與 Production 均已發布，Production 100% 全面推出 |
| 來源 revision | `5e4a350`；建置時工作目錄另含未提交的版本、YouBike 索引與商店發布說明變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `215e9666263e2165243b48d1ff9c300806afcdcc64f1eaa5fd3a160062b62a62` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.3.0-2610110.zip` |
| Symbols SHA-256 | `9a6ba4dd3498a98496fc7664a1b7f60871a1355431c4666b6bde64fef6c48a5a` |
| YouBike 索引 | `generatedAt=2026-10-11T15:12:02+00:00`，TDX 來源 9,677 筆；較 `2610090` 站點內容與服務區域皆無差異，只有產生時間更新 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；`jarsigner -verify` 確認 AAB 簽章有效；Beta 的 `gplay validate` 核對 package、版本、minSdk 與 targetSdk，0 blocking、4 warnings、2 manual follow-up，判定 ready；Beta edit 的 `gplay edits validate` 成功 |
| Play 狀態 | 2026-10-11 Signed AAB 與同一建置的 native debug symbols 已上傳；2026-10-12 Play API 確認 Beta 與 Production 的 `2610110` 均為 `RELEASE_LIFECYCLE_STATE_PUBLISHED`；Console 提交記錄顯示公測於 10 月 11 日 23:22、正式版於 10 月 12 日 00:50 提交，兩者均已發布（提交時間非上線時間） |
| Production | `2610110 (1.3.0)` 已發布；2026-10-12 Console「最新正式版」確認階段推出比例為 100%，Play API 未再列出空白草稿 |
| Play 人工確認 | 正式版供應台灣與香港；本版公測的裝置支援變化、測試者設定與完整政策聲明尚待確認 |

## 1.3.0 前次公測產物（2610090）

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2610090 (1.3.0)`；2026-10-11 經 Play API 確認 Beta 公開測試已發布，尚未發布至 Production |
| 來源 revision | `91f5b77`；建置時工作目錄另含未提交的版本、YouBike 索引與商店發布說明變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `2b5c92a90175e36b4bb34198846f6a36f43530c1f6e5064140047c58afd768fb` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.3.0-2610090.zip` |
| Symbols SHA-256 | `998ee15bd19f34d65be1167155d7801286a385411797673d8ff1efefe551dd86` |
| YouBike 索引 | `generatedAt=2026-10-09T04:12:01+00:00`，TDX 來源 9,677 筆；較前版新增 32 筆、移除 2 筆，淨增 30 筆，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；`jarsigner -verify` 確認 AAB 簽章有效；`gplay validate` 核對 AAB package、版本、minSdk 與 targetSdk，0 blocking、4 warnings、2 manual follow-up，判定 ready；`gplay edits validate` 成功 |
| Play 狀態 | 2026-10-09 Signed AAB 與同一建置的 native debug symbols 已上傳並送審；2026-10-11 經 Play API 確認為已發布 |
| Play 人工確認 | 公開測試有效，88 位活躍測試人員，供應台灣與香港並與 Production 地區同步；本版裝置支援變化與完整政策聲明尚待確認 |

## 1.2.0 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2610050 (1.2.0)`；Beta 公開測試與 Production 均已發布，未上傳 Alpha |
| 來源 revision | `524f659`；建置時工作目錄另含未提交的版本、YouBike 索引與商店文件變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `607ba8cd8cd34f9d034f7297f22cf7084f139d484e6ed187b77fa63b3abb0e67` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.2.0-2610050.zip` |
| Symbols SHA-256 | `57ec0e5bef025a08f32027f4d84953b02578408c2037a876c9e9148527b001ba` |
| YouBike 索引 | `generatedAt=2026-10-05T10:19:02+00:00`，TDX 來源 9,647 筆；較 `2609300` 新增 10 筆、無移除，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章及 release manifest 內的 package、版本名稱、版本代碼、minSdk 與 targetSdk 已核對；`gplay validate` 為 0 blocking、4 warnings、2 manual follow-up，判定 ready |
| Play 狀態 | `2610050` 的 Beta 公開測試與 Production 均於 2026-10-09 經 Play API 確認為已發布；API 未回傳實際上線時間或 rollout 百分比 |
| Play 人工確認 | Play Console 的裝置支援變化、國家／地區、測試者設定與實際 rollout 百分比尚待確認 |

## 1.1.0 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2609130 (1.1.0)`；2026-09-13 已發布至 Beta 公開測試與 Production，兩個軌道均 100% 全面推出，未上傳 Alpha |
| 來源 revision | `8ece78b`；建置時工作目錄另含未提交的版本、YouBike 索引與商店文件變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `fed98b8315ae02e62e12cd5f006e9fba3cf1beb53eb9332a136bb22e310103bd` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.1.0.zip` |
| Symbols SHA-256 | `5798e07aeb259b453bd3e86f01fed1355f1b7afb764bb84213eb9bf1ec5cf325` |
| YouBike 索引 | `generatedAt=2026-09-13T07:10:02+00:00`，TDX 來源 9,542 筆；較前版新增 23 筆、移除 2 筆，淨增 21 筆，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章及 release manifest 內的 package、版本名稱、版本代碼、minSdk 與 targetSdk 已核對 |
| Play 狀態 | Beta 公開測試於 2026-09-13 15:45 發布，可供不限數量的測試人員使用；Production 於同日 16:28 上架並完成 100% 全面推出；兩個軌道均供應 2 個國家／地區，AAB 詳細資料確認包含 native debug symbols |
| Play 裝置支援 | Play Console 目前顯示 1,815 台可用裝置，支援 16 KB 記憶體頁面；Beta 公開測試目前有 82 位活躍測試人員 |

## 1.0.11 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2609060 (1.0.11)`；2026-09-07 已發布至 Beta 公開測試與 Production，兩個軌道均 100% 全面推出，未上傳 Alpha |
| 來源 revision | `4b2d50d`；建置時工作目錄另含未提交的發版變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `565e5f8da408f4f14073ba4253782afbcc9e0068831ff3944ee7550391a51478` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play-1.0.11.zip` |
| Symbols SHA-256 | `d0590a67745d07d5853ea92d42daba3a3d090476239e3a627f99ae3176731695` |
| YouBike 索引 | `generatedAt=2026-09-07T04:44:00+00:00`，TDX 來源 9,521 筆；站點內容與服務區域皆無差異，只有產生時間更新 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章及 release manifest 內的 package、版本名稱、版本代碼、minSdk 與 targetSdk 已核對 |
| Play 狀態 | Beta 公開測試與 Production 均已發布；Production 於 2026-09-07 14:21 上架並完成 100% 全面推出，AAB 詳細資料確認包含 native debug symbols |
| Play 裝置支援 | 1,662 台；與 1.0.10 相同，Production 供應 2 個國家／地區 |

## 1.0.10 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2609050 (1.0.10)`；2026-09-05 已發布至 Beta 公開測試與 Production，兩個軌道均 100% 全面推出，未上傳 Alpha |
| 來源 revision | `9c13086`；建置時工作目錄另含未提交的發版變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `81c2008cc5a016785ff1d21e3788f6a293d3ff2f5afb4e0b719bfd54718fbe1a` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play.zip` |
| Symbols SHA-256 | `de7b6bcd18786d836dc1227d1ff1610717de8275c9374d5fabedf3f0307e1438` |
| YouBike 索引 | `generatedAt=2026-09-05T08:10:02+00:00`，TDX 來源 9,521 筆；較 `2609010` 新增 7 筆、移除 1 筆，淨增 6 筆，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章及 release manifest 內的 package、版本名稱、版本代碼、minSdk 與 targetSdk 已核對 |
| Play 裝置支援 | 1,662 台；手機 1,096 台、平板 566 台，停止支援 0 台、新支援 0 台；Beta 公開測試與 Production 均供應 2 個國家／地區 |

## 1.0.9 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2608240 (1.0.9)`；2026-08-24 已發布至 Beta 公開測試與 Production，未上傳 Alpha |
| 來源 revision | `3267675`；建置時工作目錄另含未提交的發版變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `7113fabef9e581fe35b7282f1eb0bfab5966a08b861b83bc714ec39c0521dc13` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play.zip` |
| Symbols SHA-256 | `de7b6bcd18786d836dc1227d1ff1610717de8275c9374d5fabedf3f0307e1438` |
| YouBike 索引 | `generatedAt=2026-08-24T10:50:01+00:00`，TDX 來源 9,462 筆；較前版新增 17 站、移除 1 站，淨增 16 站，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章及 release manifest 內的 package、版本名稱與版本代碼已核對，release manifest 未加入 Bolt 套件查詢 |
| Play 裝置支援 | 1,617 台；手機 1,074 台、平板 543 台，停止支援 0 台；Beta 公開測試與 Production 均供應 2 個國家／地區 |

## 1.0.8 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2608140 (1.0.8)`；2026-08-15 已發布至 Beta 公開測試與 Production，未上傳 Alpha |
| 來源 revision | `bdcb8f9`；建置時工作目錄另含未提交的發版變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `76b89a06b88aaf79fda621029c5fa0f3d5f69a372f5ae9abb5145846f57f8bb1` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play.zip` |
| Symbols SHA-256 | `0c0ff274f6363f7c551d8628a484ccc1ce762f1f3be2c5069c305166176e8741` |
| YouBike 索引 | `generatedAt=2026-08-14T14:26:01+00:00`，TDX 來源 9,446 筆；相較 `2608120` 淨增 11 站、無刪除，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章與 bundle 內的 package、版本名稱及版本代碼已核對 |
| Play 裝置支援 | 1,551 台；手機 1,036 台、平板 515 台，停止支援 0 台；Production 供應 2 個國家／地區 |

## 1.0.7 發版產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2608110 (1.0.7)`；2026-08-11 已發布至 Beta 公開測試與 Production，未上傳 Alpha |
| 來源 revision | `2acc5e3`；建置時工作目錄另含未提交的發版變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `239a02b8c411467ae95b6d0fe0df4bda3ea2c7c106b0fbe73658ac277742f47a` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play.zip` |
| Symbols SHA-256 | `576e54d7a1044ff656560b45615e99006076efe8b60ccacb76865e2871ce555a` |
| YouBike 索引 | `generatedAt=2026-08-11T03:24:01+00:00`，TDX 來源 9,435 筆；相較 `2608100` 淨增 8 站、無刪除，服務區域未減少 |
| 本機驗證 | `./gradlew verifyReleaseSigning test lintRelease bundleRelease` 成功；AAB 簽章與 release manifest 的 package、版本名稱及版本代碼已核對 |
| Play 裝置支援 | 1,551 台；手機 1,036 台、平板 515 台，停止支援 0 台 |

## 最新 Alpha 產物

| 項目 | 紀錄 |
| --- | --- |
| 版本 | `2608060 (1.0.6)` |
| 來源 revision | `77d06b1`；建置時工作目錄另含未提交的發版變更 |
| AAB | `app/build/outputs/bundle/release/app-release.aab` |
| AAB SHA-256 | `133c16df7642c23bc5ee506bbb41566739277450d4f6aab4598ad387e0594731` |
| Native debug symbols | `app/build/outputs/native-debug-symbols/release/native-debug-symbols-play.zip` |
| Symbols SHA-256 | `528bb0393812360b3257a6f08eb06ab981a1138676f8bb7b40b0dcfb2c1b2b0a` |
| YouBike 索引 | `generatedAt=2026-08-06T15:24:00+00:00`，TDX 來源 9,416 筆；相較 `2608050` 淨增 7 站、無刪除，服務區域未減少 |
| Play 裝置支援 | 1,543 台；相較 Alpha 預覽增加 8 台，同一 AAB 未造成裝置支援損失 |

## 版本紀錄

| 日期 | 軌道 | 版本 | 狀態 |
| --- | --- | --- | --- |
| 2027-01-02 | Production／公開測試 | `2701010 (1.4.3)` | 使用者回報過審；Play API 確認兩軌道均已發布，實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 2027-01-01 | 公開測試 | `2612310 (1.4.3)` | 使用者回報過審；Play API 確認已發布，實際過審／上線時間未由 API 回傳 |
| 2026-12-30 | Production／公開測試 | `2612300 (1.4.2)` | 使用者回報過審；Play API 確認兩軌道均已發布，實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 2026-11-29 | 公開測試 | `2611281 (1.4.1)` | 使用者回報過審；Play API 確認已發布，實際過審／上線時間未由 API 回傳 |
| 2026-11-22 | Production／公開測試 | `2611210 (1.4.0)` | 使用者回報已過審；Play API 確認兩軌道均已發布，實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 2026-11-21 | 公開測試 | `2611210 (1.4.0)` | Signed AAB 與 native debug symbols 已上傳，設定軌道內 100% 推出並送審；2026-11-22 經 Play API 確認為已發布 |
| 2026-11-19 | Production／公開測試 | `2611090 (1.3.2)` | 使用者回報已過審；Play API 確認兩軌道均已發布，實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 2026-11-09 | 公開測試 | `2611090 (1.3.2)` | Signed AAB 與 native debug symbols 已上傳，設定軌道內 100% 推出並送審；2026-11-19 經 Play API 確認為已發布 |
| 2026-11-09 | Production／公開測試 | `2610120 (1.3.1)` | 使用者回報已上正式版；Play API 確認兩軌道均已發布，實際上線時間與 Production rollout 比例未由此 API 回傳 |
| 2026-10-12 | 公開測試 | `2610120 (1.3.1)` | Signed AAB 與 native debug symbols 已上傳，軌道內 100% 推出並送審；2026-11-09 經 Play API 確認為已發布 |
| 2026-10-12 | Production | `2610110 (1.3.0)` | Play API 與 Console 確認已發布，100% 全面推出；Console 記錄 00:50 提交（非上線時間） |
| 2026-10-11 | 公開測試 | `2610110 (1.3.0)` | 加入媒體切歌操作優先修正；Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並重新送審；2026-10-12 經 Play API 與 Console 確認公測已發布 |
| 2026-10-09 | 公開測試 | `2610090 (1.3.0)` | Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並送審；2026-10-11 經 Play API 確認為已發布 |
| 2026-10-09 | Production | `2610050 (1.2.0)` | 已通過審查並發布；Play API 未回傳實際上線時間或 rollout 百分比 |
| 2026-10-05 | 公開測試 | `2610050 (1.2.0)` | 加入 Uber Eats 英文取餐與配送狀態修正；Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並重新送審；2026-10-09 經 Play API 確認為已發布 |
| 2026-09-30 | 公開測試 | `2609300 (1.2.0)` | Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並送審；2026-10-05 經 Play API 確認為已發布 |
| 2026-09-13 | Production | `2609130 (1.1.0)` | 16:28 已通過審查並在 Google Play 上架；完成 100% 全面推出，供應 2 個國家／地區，Play Console 目前顯示可用裝置 1,815 台 |
| 2026-09-13 | 公開測試 | `2609130 (1.1.0)` | Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出；15:45 已發布，可供不限數量的測試人員使用，供應 2 個國家／地區，目前有 82 位活躍測試人員 |
| 2026-09-07 | Production | `2609060 (1.0.11)` | 14:21 已通過審查並在 Google Play 上架；完成 100% 全面推出，供應 2 個國家／地區，支援 1,662 台裝置 |
| 2026-09-07 | 公開測試 | `2609060 (1.0.11)` | Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出；13:18 已發布，可供不限數量的測試人員使用，供應 2 個國家／地區，68 位活躍測試人員 |
| 2026-09-05 | Production | `2609050 (1.0.10)` | 16:33 已通過審查並在 Google Play 上架；Play Console 顯示為最新正式版，於台灣與香港完成 100% 全面推出，支援 1,662 台裝置 |
| 2026-09-05 | 公開測試 | `2609050 (1.0.10)` | Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並送審；16:33 已發布，可供不限數量的測試人員使用，供應 2 個國家／地區 |
| 2026-09-04 | 公開測試 | `2609010 (1.0.10)` | 9 月 1 日 22:07 Signed AAB 與 native debug symbols 已上傳並以軌道內 100% 全面推出送審；9 月 4 日 22:31 已發布 |
| 2026-08-24 | Production | `2608240 (1.0.9)` | 20:12 已通過審查並在 Google Play 上架；Play Console 顯示為最新正式版，供應 2 個國家／地區，支援 1,617 台裝置 |
| 2026-08-24 | 公開測試 | `2608240 (1.0.9)` | 18:59 Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並送審；19:29 已發布，可供不限數量的測試人員使用 |
| 2026-08-15 | Production | `2608140 (1.0.8)` | 02:56 已通過審查並在 Google Play 上架；Play Console 顯示為最新正式版，供應 2 個國家／地區 |
| 2026-08-15 | 公開測試 | `2608140 (1.0.8)` | 02:56 已發布，可供不限數量的測試人員使用；Play Console 顯示 56 位活躍測試人員 |
| 2026-08-12 | 公開測試 | `2608120 (1.0.8)` | 22:46 Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並送審；23:20 通過審查並已發布 |
| 2026-08-11 | Production | `2608110 (1.0.7)` | 已通過審查並發布；Play Console 顯示為最新正式版，供應 2 個國家／地區 |
| 2026-08-11 | 公開測試 | `2608110 (1.0.7)` | 11:29 Signed AAB 與 native debug symbols 已上傳，軌道內 100% 全面推出並送審；同日通過審查並已發布 |
| 2026-08-10 | 公開測試 | `2608100 (1.0.7)` | 21:32 Signed AAB 與 native debug symbols 已上傳並送審；21:47 通過審查並已發布 |
| 2026-08-08 | Production | `2608060 (1.0.6)` | 17:58 送審；18:05 通過審查並於台灣與香港完成 100% 全面推出 |
| 2026-08-06 | Alpha | `2608060 (1.0.6)` | 23:32 Signed AAB 與 native debug symbols 已上傳並送審；23:46 通過審查並已發布 |
| 2026-08-06 | Production | `2608050 (1.0.5)` | 20:57 送審；同日通過審查並完成 100% 全面推出 |
| 2026-08-05 | Alpha | `2608050 (1.0.5)` | Signed AAB 與 native debug symbols 已上傳；通過審查並已發布 |
| 2026-08-05 | 公開測試 | `2608050 (1.0.5)` | 01:32 送審；已發布 |
| 2026-08-04 | Alpha | `2608040 (1.0.5)` | 16:58 通過審查並可供測試人員使用 |
| 2026-08-03 | Production | `2608030 (1.0.4)` | 01:35 通過審查並完成 100% 全面推出 |

## 維護規則

- 只寫入 Play Console、GitHub 或本機產物已確認的事實，不預寫審查結果。
- 新版送審時更新「目前狀態」與最新產物；過審後再補版本紀錄。
- Production 上線後保留最新正式版與近期關鍵軌道紀錄；不累積首次上架待辦事項。
- AAB 輸入有變時重新建置並更新雜湊，不把不同建置的 symbols 混用。
- 不在此文件記錄 keystore、密碼、token、PIN 或完整通知內容。
