# Foodie — restaurant rewards hub (short design)

**Intent:** One home-screen web app for every restaurant rewards program, so the user
does not install dozens of chain apps (each with its own permissions).

**Goals:** Order from any chain, see rewards, show a member code at the register — from one place.
**Non-goals:** Placing orders or reading balances inside Foodie.
**Anti-goals:** Storing the user's restaurant passwords or payment cards; copying any chain's app.

**Constraint:** Chains offer no public ordering/rewards API, and most block being framed.
Ordering through their private app APIs breaks their terms and breaks on every app update.

**Approaches considered**
1. Re-implement each chain's ordering against private APIs — rejected (ToS, fragile, holds credentials).
2. Embed chain sites in frames — rejected (sites block framing).
3. **Launcher (picked):** each card opens the chain's own ordering/rewards website in the browser,
   where the user stays signed in and earns points normally. Foodie adds a self-tracked
   points balance, a goal bar, notes, and a Code 128 member barcode.

**Design**
- Static files only (index.html, manifest, service worker, icon); installable; works offline.
- Preset list of ~50 US chains (name, site, rewards page, note when a feature is app-only).
- "Add" picker with search; custom chain by URL.
- Data in localStorage only; JSON export/import for backup.
