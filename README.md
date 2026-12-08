# Hkrsub
# SubStyle Collector (`com.subtkr.collector`)

Android Native (Kotlin + Jetpack Compose) offline-first app for collecting personal Burmese subtitle translation styles into a Gemini-ready Google Sheet (`TkrTasteSub` → `Dialogue_Style` tab).

---

## Core Architecture & Engineering Audit
- **UI & Design System:** Jetpack Compose (Material 3 Expressive, Deep Teal, System/Light/Dark, Edge-to-Edge Zero-Scroll, Burmese 1.55x Box-Lock Typography, Parallax Transitions, Unified Bottom-Center Toast)
- **Offline-First Storage:** Room SQLite (`LocalSyncQueue`, `SuggestionPreset`, `SrtSessionState`) + Jetpack DataStore
- **Cloud Bridge:** OkHttp HTTPS JSON POST → Google Apps Script Web App (`LockService` + `Entry_ID` deduplication) → Google Sheets (`Dialogue_Style`)
- **Power & Battery:** Zero background services or polling; all Flow collectors (`NetworkMonitor`, Room, DataStore) auto-stop 5 seconds after backgrounding (`WhileSubscribed(5_000)`).
- **Stability & Privacy:** Internal SRT file caching prevents Android/HyperOS URI permission loss; minimal permissions (`INTERNET`, `ACCESS_NETWORK_STATE`); masked API Secret stored only in app-private DataStore.
- **Cloud Build:** GitHub Actions manual build (`.github/workflows/build.yml` via `workflow_dispatch`)

---

## Google Sheet Schema (`TkrTasteSub` / `Dialogue_Style` Tab)
| Column | Field | Required | Notes |
| :--- | :--- | :--- | :--- |
| A | `Entry_ID` | Auto (UUID) | Idempotent duplicate prevention |
| B | `Source_Type` | Auto | `SRT` or `Manual` |
| C | `Original_Text` | **Yes** | Source English line or phrase |
| D | `Base_MM_Sub` | No | Reference MM subtitle (blank in Manual mode) |
| E | `Custom_Style_Sub` | **Yes** | Personal Burmese translation style |
| F | `Context_Situation` | No | Self-learning smart suggestion preset |
| G | `Tone_or_Rule` | No | Self-learning smart suggestion preset |
| H | `Prev_Original_Line` | No | Populated if toggled ON in Pre-Submit sheet |
| I | `Next_Original_Line` | No | Populated if toggled ON in Pre-Submit sheet |
| J | `Created_At` | Auto (ISO-8601) | Capture timestamp |

---

## Sheet Protection (မတော်တဆ မဖျက်မိအောင် ကာကွယ်ထားခြင်း)
1. Store `TkrTasteSub` inside a dedicated folder (e.g., `00_DO_NOT_DELETE_SUBSTYLE`) and mark it **Starred** in Google Drive.
2. Enable **Protect sheet → Show a warning when editing this range** on the `Dialogue_Style` tab to prevent accidental manual edits/deletions (Apps Script sync remains unaffected).
3. Periodically export a CSV backup (*File → Download → CSV*).

---

## Recovery Guide: App ပျက်သွားရင် / ဖုန်းအသစ်ပြောင်းရင် ပြန်ချိတ်နည်း

App Uninstall ဖြစ်သွားရင်၊ Clear Data ဖြစ်သွားရင်၊ သို့မဟုတ် ဖုန်းအသစ်ပြောင်းရင် `TkrTasteSub` Sheet ထဲက ဒေတာတွေ **လုံးဝမပျောက်ပါ**။

### Step 1: APK ပြန်ထုတ်ခြင်း
1. GitHub Repo → **Actions** → **Build SubStyle Collector APK**
2. **Run workflow** (`build_type: debug`) ကို နှိပ်ပါ။
3. Build ပြီးရင် Artifacts ထဲက `SubStyleCollector-debug-apk` ကို Download ဆွဲပြီး Install လုပ်ပါ။

### Step 2: ရှိပြီးသား Apps Script URL နဲ့ API Secret ပြန်ယူခြင်း
*(Script အသစ်ပြန် Deploy လုပ်စရာ မလိုပါ)*
1. ဖုန်း **Chrome** → `⋮` → **Desktop site** ဖွင့်ပြီး `TkrTasteSub` Google Sheet ကို ဖွင့်ပါ။
2. **Extensions → Apps Script** ကို နှိပ်ပါ။
3. **API Secret:** `Code.gs` ထဲက `const API_SECRET = "...";` ကို ကြည့်/Copy ကူးပါ။
4. **Web App URL:** **Deploy → Manage deployments** → Active ဖြစ်နေတဲ့ `/exec` URL ကို Copy ကူးပါ။

### Step 3: App ထဲ ပြန်ချိတ်ဆက်ခြင်း
1. App ဖွင့် → `⋮` (**More & Settings**) → **Google Sheet Endpoint → Configure**
2. `/exec` URL နဲ့ `API_SECRET` ကို ထည့်ပြီး **Save** နှိပ်ပါ။
3. Manual Mode မှာ စမ်းသပ် Entry တစ်ခု Submit လုပ်ပြီး Sheet ထဲ ဝင်/မဝင် စစ်ဆေးပါ။

---

## Updating `Code.gs` Later
`Code.gs` ကို နောက်ပိုင်း ပြင်ဆင်ခဲ့ပါက —
1. **Save (💾)** နှိပ်ပါ။
2. **Deploy → Manage deployments → Edit (✏️) → Version: New version → Deploy** နှိပ်မှ အသက်ဝင်ပါမယ် *(URL အဟောင်းအတိုင်း ဆက်သုံးနိုင်ပါတယ်)*။

---

## Using `TkrTasteSub` with Gemini
- **Same Google Account:** Attach `TkrTasteSub` directly from Google Drive inside Gemini, Gems, or NotebookLM.
- **Different Google Account:** Open `TkrTasteSub` → **Share** → add your Gemini Gmail as **Viewer/Editor**, then select it from **Shared with me** in Gemini.

> **Security Reminder:** Never commit your live `/exec` Web App URL or `API_SECRET` into a public GitHub repository.
> 
