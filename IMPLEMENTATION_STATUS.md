# Implementation status

- Downward viewer drags hide the dock, info and close controls and use a more visible scale-down; controls return when the drag is reversed. A focused emulator test checks all three controls and the scaled bounds. Physical-device visual checks remain pending.

- The viewer scales down slightly during downward dismiss drags and blends that scale into the grid return. Unit and focused emulator tests cover drag scaling and reversal; physical-device visual checks remain pending.

- Downward viewer drags move the full viewer and fade its backdrop to the browsing screen. Unit tests cover the backdrop and existing sensitive-content protection logic, and an emulator test covers viewer/control movement and drag reversal; physical-device visual and privacy checks remain pending.

- The unzoomed viewer image follows downward close drags, returning to place on reversal and transitioning from its dragged position on release. A focused emulator test checks dragging, reversal, closing and zoomed panning; physical-device visual checks remain pending.

- The unzoomed viewer supports a downward swipe to close, with directional gesture separation and an animated exit. A focused emulator test covers upward, zoomed and unzoomed swipes; physical-device gesture and transition checks remain pending.

- About's original cartoon cat sleeps and changes poses as the unlock sequence progresses, then appears cheerful after unlocking; motion follows the app and system animation settings. Device visual and gesture checks remain pending.

- Seven taps on the About version show a friendly message independently of the dancing cat's icon unlock.

- The About dancing cat initiates the existing seven-tap launcher-icon Easter egg. A focused emulator test checks its click target and the non-clickable version text; physical-device gesture and accessibility checks remain pending.

- App-lock timeout uses the shared settings selection sheet; device visual verification remains pending.

- Wallpaper setter settings replace the Experimental category and retain the existing Free Rotate preference. Guide selection and gesture hints are configurable; focused emulator tests cover settings, persistence and picker filtering. Physical-device visual and gesture checks remain pending.

- The viewer's wallpaper actions use a custom picture-and-sparkle icon; device visual verification remains pending.

- Viewer image panning continues with bounded momentum after a flick when standard motion is enabled; device gesture checks remain pending.

- Viewer navigation accepts recognized horizontal swipes without a quarter-screen distance requirement; device gesture checks remain pending.

- Home and search-results grid state is retained across the app-lock privacy cover; device background-and-return checks remain pending.

- Ink & Gold's in-app splash and Home title now feature gold repair seams; Crystal's title uses colored facets and its loader uses orbiting shards. Physical-device visual checks remain pending.

- Enamel Garden, Ink & Gold and rainbow Crystal are available as launcher choices with matching startup branding, Home titles and distinct loading animations. Focused emulator tests cover title visibility and loading animation, including motion disabled. Launcher masks, splash appearance and animations still need physical-device verification.

- The Stained Glass launcher uses its standalone mark over the adaptive background to remove the inset tile border. Physical-device launcher verification remains pending.

- Context-orb hints on Home, Library and the viewer appear once as dismissible, automatically expiring snackbars. Dismissal and persistence passed a focused emulator test; device visual and accessibility checks remain pending.

- Feed empty and failure states now offer relevant recovery actions; cached-result and unavailable-image messages explain cache limitations. Physical-device, small-screen and accessibility verification remains pending.

- The Library dock uses a bookmark icon. Device visual and accessibility checks remain pending.

- The Gradle wrapper specifies the published Gradle 9.6.0 distribution SHA-256; F-Droid inclusion review remains pending.
- README links to the latest GitHub release and an Obtainium import for the Chromora repository.
- The website includes GitHub and Obtainium download badges; its Pages workflow publishes changes from `main`.
- The website's Settings overview and Appearance images were recaptured from the current Android emulator build.

Specification: Chromora Complete Requirements, v1.0. The project follows the M0-M6 sequence and is an early development build.

- The shared Home and search-results header uses an illustrated wordmark for each available launcher-icon style and adapts to dark backgrounds. Physical-device visual verification remains pending.
- Account settings use a status-first layout for disconnected, connected and attention states; existing key verification and privacy behavior remain in place. Physical-device visual verification remains pending.
- Settings switches use the shared theme-aware split-capsule design, with press feedback confined to the capsule, accessible switch semantics and motion settings respected. Physical-device visual verification remains pending.
- Wallpaper composition guides use a themed selection dialog, and the full preview has an explicit return to editing. Physical-device visual verification remains pending.
- Wallpaper positioning supports separate Home and Lock rotation with experimental free rotation enabled; both retain shared zoom and positioning. Physical-device verification remains pending.
- About uses an original orange dancing cat illustration, with motion disabled when the app's motion setting is off; device visual verification remains pending.

- The viewer info bubble spaces the resolution from Sketchy and NSFW labels; device visual verification remains pending.

- About, the README, website and F-Droid description state that Chromora is independent of Wallhaven, advise checking wallpaper rights before sharing or reuse, and link to Wallhaven's copyright contact page. The inline About link opens a browser; device verification remains pending.

- F-Droid listing text is prepared, Chromora's source is Apache-2.0, the Lexend font matches Google Fonts, and the owner reports a successful F-Droid container test. Release artifacts and source JARs were inventoried; the previously missing sources were traced, and notices and license texts including MPL-2.0 and CC-BY-2.5 are bundled. The repackaged protobuf and Dagger artifacts have not been reproduced independently; a new stable release and F-Droid's own build and policy review remain pending; see `docs/FDROID_REVIEW.md`.

- The README and website include an AI-edited Home illustration alongside emulator screenshots of Search, Settings and Appearance; the Home illustration may differ from the app interface.

- Separate manually dispatched release and pre-release workflows commit version changes to `main`. Pre-releases target the patch after the current stable version and increment their `-pre.<sequence>` suffix; stable releases use that target patch or increment the patch when no pre-release is current. Both increment the version code. A live GitHub Actions verification remains pending.

- Browsing motion: grid press feedback and viewer open/return transitions, viewer swipe depth, search entry/result fades, download status motion and theme accent/preview transitions are implemented. Sensitive-content gates remain in place; visual, foldable and high-refresh physical-device checks remain pending.

- Adaptive dock: Home, Library and Settings use a compact icon-only capsule and a theme-accented droplet that tracks measured controls, rebounds and varies its arrival shape. The Android 13+ shader and drawn fallback passed targeted tests on an Android 17 emulator; an Android 12 device check, visual review and high-refresh performance profiling remain pending. Wallpaper-backed glass, viewer integration and contextual actions are implemented.

- Emulator dock and backdrop checks cover radial actions, glass rendering, unknown-content concealment, reduced motion, RTL placement and rapid selection retargeting. Physical-device visual, gesture, accessibility and performance checks are still pending.

- Focused emulator checks exercise zero and adjustable frost, verify unavailable radial actions cannot be activated, and previously exercised background-adaptive icon colors in Light, Dark and AMOLED modes; icons now use steady theme colors to prevent flashing. Library status badges use icons and omit the active filter's status. Alternate adaptive launcher marks are aligned with the default, and their loading animations respect motion settings. Physical-device verification remains pending.

- The Library uses the shared Chromora header, a gallery, and themed view and name-sort selection sheets shared with Settings. Its phone grid follows the Feed layout column setting, and wider screens adapt to available width. Its context orb refreshes downloads directly. Tiles use local image dimensions when available, fall back to saved wallpaper dimensions, and use loaded image dimensions for older entries with missing metadata. Library thumbnails and viewing are independent of Home and Search filters and account connection. Thumbnails follow Content Privacy settings. Physical-device verification remains pending.

- Library rating chips filter SFW, Sketchy, NSFW and unknown items independently of Home and Search, with every rating enabled initially. The viewer follows the filtered Library list, and Content Privacy continues to govern thumbnail concealment. Physical-device verification remains pending.

- Two-action orb menus place both actions in a V above the dock, with clearance from dock controls. Physical-device verification remains pending.

- Home uses the search-icon context orb as its search and filters entry point; the duplicate header button has been removed. Search results retain their active-query controls.

- The Wallhaven viewer's options orb opens local-favorite, download, set and share actions; a long press opens the menu instead of downloading. Unavailable actions are disabled. The shared viewer can set a permitted local image or review its rating. Download/apply use the existing content-policy gates; device visual checks remain pending.

- The Wallhaven viewer has an expandable top-left resolution and info control with format, available file size, source, counts and tags. Tapping the control, tapping outside or pressing Back collapses it. It uses the selected dock style with a contrast scrim; device visual and performance checks remain pending.

- The shared viewer uses the same info control and options menu for local files, with protected Set and Share actions. Download is marked as already complete; local files without a Wallhaven ID cannot be liked. Device sharing and visual checks remain pending.

- The viewer uses a shield for the content-rating control and pulses it for unknown ratings; device visual checks remain pending.

- The info card uses a translucent tint, and a small chevron indicates when additional tags remain off-screen without changing the card size. Device visual and contrast checks remain pending.

- Search provides a focus orb and filter shortcuts. A saved leading/trailing orb preference follows RTL layout direction; main-screen scrolling fades the dock until scrolling reverses or it is touched. Device gesture, contrast and accessibility checks remain pending.

- The Search & filters page selects the search orb; the shared circular highlight tracks it and the main destinations, whose end controls have matched spacing. Device visual checks remain pending.

- Text-search results keep the context orb selected; submitting filters with an empty search clears any previous query and selects Home. The scrolling fade preserves the dock shadow outside its bounds; visual verification remains pending.

- Submitted search text is retained when reopening Search & filters and can be cleared from the field. Returning to Home ends the active search, including when results are scrolled.

- Selecting a recent search fills the field and leaves Search & filters open until the user submits it.

- Settings pages use consistent page-title, setting-label and supporting-text styles. Selection controls group labels with preview cards, segments or selection sheets; visual and large-text device checks remain pending.

- Feed layout groups grid, motion and navigation choices into cards, with direct selections and an illustrative grid preview that responds to the layout settings. Device visual and large-text checks remain pending.

- Account, Privacy, Appearance, Storage, Experimental and About settings group related controls into consistently styled sections. Device visual, scrolling and large-text checks remain pending.

- Settings overview summarizes appearance, feed and app lock; privacy controls explain their individual effects, Glass controls preview while dragging, and Storage shows cache usage against the active limit. Feed choices wrap when space or text size requires it; About separates app information, launcher icons and links. Physical-device visual checks remain pending.

- The About page places the dancing cat beside the Links & support actions when space allows, wrapping it within the card on narrow layouts.

- The dock is narrower, with consistent inset around the end destination controls and clearance before the orb bridge. Device visual checks remain pending.

- The Library destination uses a floppy-disk icon for saved content, including the Library menu's Show all action. Device visual checks remain pending.

- The narrower dock uses a circular resting selection and animates between a bridged orb and a centered capsule when contextual actions change; reduced-motion settings disable the transition. Device visual checks remain pending.

- Appearance offers Glass and Solid, with Glass as default. Glass has persisted Frost and Refraction sliders, included in theme backups; Frost defaults to 30 and older Frosted settings migrate to Glass with frost. The dock and radial actions share those effects. Android 13+ supports refraction; Android 12 supports blur. Solid skips backdrop rendering. Low-memory and power-saving devices use a contrast-aware translucent fallback. The GPU path samples only already-protected Compose rendering; it does not read raw images or capture screen pixels. Device visual, scrolling and performance checks remain pending.

- Glass uses a lighter tint with stronger edge refraction. Icons have no halo or white outline; the light-mode fallback color is dark grey. Visibility over varying images still needs device review.

- Dock and radial icons use stable theme colors against contrast-adjusted glass. The selected icon retains its highlight color; device visual and performance checks remain pending.

- The active glass-dock blob uses the theme accent, a subtle idle deformation and an organically deforming, damped stretch-and-settle transition; reduced motion disables both animations. Device visual and performance checks remain pending.

- Context-orb actions open in a compact arc close to the orb where screen space permits, with labeled accessibility controls; tap outside or press Back to dismiss. Popup placement accounts for edge-to-edge screen coordinates. Device checks across screen sizes and visual refinements remain pending.

- The open context orb exposes a close action and dismisses its menu without invoking the underlying screen action.

- Context menus contain at most four actions at an equal radius around the orb; outer actions are raised to clear rounded bottom corners. Device checks near screen edges remain pending.

- Context actions animate outward from and back into the orb as staggered, stretching drops. App and system motion settings can disable this animation; visual and performance checks remain pending.

- Horizontal swipes navigate and wrap between Home, Library and the Settings overview, excluding search and settings category pages. Device gesture checks remain pending.

- Git ignore rules cover local Kotlin and native build caches, packages, environment files and signing certificates. Some Android Studio project files were already tracked before the ignore rule and remain tracked.

- Wallpaper composition guides use local contrast blending over the preview. Device visual and performance checks remain pending.

- Wallpaper positioning includes 4×4 and 5×5 grids, diagonal cross, center circles, a golden spiral and 10% margin guides alongside the existing options; guides remain preview-only. Visual checks remain pending.

- Settings page headers reuse the overview's colored category icons, including the restored legacy Motion page's Feed layout icon. Device visual checks remain pending.

- Secondary action buttons across Settings, Account, Search and the rating dialog use a shared theme-aware tonal style; common settings actions include icons. Visual checks across themes and screen sizes remain pending.

- Cache limit and preloading settings use looping carousels; cache changes still require a restart. Device visual checks remain pending.

- Appearance groups styled theme import, export and reset actions; Reset restores appearance and feed layout defaults. Device visual checks remain pending.

- Feed layout choices use looping carousels for columns, corners, spacing, thumbnail fit and go-to-top animation. Physical visual and haptic checks remain pending.

- Appearance text size uses a 90%–120% slider in 5% increments; theme backups accept the new values. Visual and physical gesture checks remain pending.

- Appearance mode and color themes use looping dials; theme highlights follow the centered palette, and Custom still opens its editor. Visual and physical haptic checks remain pending.

- Sort and color-family options use continuously draggable looping selectors, with center-crossing haptics, fixed highlights and tappable neighbors. Color-family highlights animate between family shades; physical haptic and visual checks remain pending.

- Search and filter sections use distinct theme-derived icon colors, including in the filter dialog; the sort-order toggle uses an accessible icon. Visual checks across themes and devices remain pending.

- Recent search entries can be removed individually; Clear all retains its confirmation. Device interaction checks remain pending.

- Viewer pinch zoom anchors to the gesture centroid and can transition out of fit-height. Double-tap fit-to-height animates toward the tapped area within pan bounds, respects reduced motion, starts from the current zoom and can be interrupted by a pinch. Zoom limits reach the same displayed image scale in regular and fit-to-height modes, up to 16× fit-to-height scale; hands-on gesture verification remains pending.

- The viewer shows an animated warning for unknown ratings and a muted, still-accessible change-rating icon for known ratings. Device visual checks remain pending.

- Settings category icons have distinct color treatments in light and dark themes; device visual checks remain pending.

- Appearance no longer includes the surface tone control or System colors note. Previously saved surface tones are ignored, while theme files retain a default compatibility field.

- The existing go-to-top animation setting is now in Feed layout instead of a separate Motion category; its saved value and theme exports are unchanged.

- New downloads save their rating with the local URI as well as available media metadata. Existing unknown files with recognized IDs get an automatic Wallhaven metadata lookup; this assumes the filename corresponds to the image. The viewer exposes an animated warning icon and color-coded rating choices for local downloads and Likes, allowing later changes, with optional original verification for filename matches. A verification mismatch resets the item to unknown and blocks automatic reassignment. Unknown images stay concealed in the viewer until classified. Ratings stored only in app data do not survive uninstall. Device and network checks remain pending.

- Choosing Pictures/Chromora requests Android photo access to discover accessible existing images, including files from previous installations; partial or denied access limits discovery. Folder changes trigger a refresh after persistence. Images without trusted local ownership and rating metadata remain unknown and protected. Permission, reinstall and Library behavior still require device checks.

- Search & filters can save the current validated filter selection as Home defaults without saving the search text; unavailable NSFW choices are removed before saving. The action reports save success or failure and leaves the current search open. The Presets section below Image filters groups the active selection and adaptive icon buttons. Search confirmations use long, dismissible Material snackbars below the header. Validation errors use a persistent error panel. Applying restores local filters while preserving the query and restricting unavailable ratings. Reusing a name shows a replacement prompt. The applied preset appears in a primary-container panel with a restore action. Switching presets retains the original filters for restoration. Manual edits clear the association. The top-right menu includes preset management, the Home default action, and reset. Theme-aware chip groups expose categories and ratings. Resolution, aspect ratio, and color use individual bottom sheets. Active tiles use theme colors, accessible state descriptions, and individual Clear actions. The ratio editor supports clearing multiple selections at once. Above the image filters, the sort picker uses a tonal button with a vector chevron. Sort direction uses date and count labels, hides for Random, and stacks below the picker on narrow layouts. The submit button stays above the dock and moves above the keyboard while typing. Checked preset creation, application with a retained query, deletion, menu placement, focus-triggered history, dock clearance and keyboard transitions on an API 37 emulator. The debug build, unit tests and focused resolution and Toplist instrumentation tests passed.

- Thumbnail elevation is no longer configurable or rendered in wallpaper grids. Theme imports ignore its legacy value, and exports retain a zero value for compatibility with older versions.

- The color wheel's touch target is limited to its circular area so gestures outside it can scroll the settings page. Device gesture checks are pending.

- Custom opens a draft-and-apply popup based on the supplied segmented harmony-ring mockup, with light, dark and AMOLED mode icons alongside each other. AMOLED uses a black background and enforces one color point for a custom theme, including when imported or selected outside the editor. Other modes support one to three points and linked or floating harmony modes. The popup itself updates as the draft changes; choices save on Apply. Color tuning, opacity and procedural textures remain available. Theme files retain wheel positions while older files still load. Popup layout, gestures, accessibility and visual contrast still need device checks.
- Wheel artwork and texture drawing are cached, and moving a point without changing its color avoids rebuilding the palette. Dragging is not rate-limited; smoothness at high refresh rates still needs measurement on a compatible device.

- Cyberpunk and Aurora adaptive launcher backgrounds fit their artwork within the visible icon area. Startup loading waits until app-lock authentication succeeds; launcher masks and the authenticated startup sequence still need device checks.

- The wallpaper positioning preview has a composition guide dropdown with thirds, square, diagonal + square, golden ratio, center cross and off. Guides are preview-only; visual and accessibility checks on a device remain pending.

- Pull requests run all configured app unit tests through GitHub Actions; the debug variant currently provides the unit-test task.

- Viewer preloading prepares a screen-sized preview for the next eligible wallpaper, including Sketchy and authenticated NSFW, and warms the disk cache for other neighbors. The two most recently displayed images are retained for swipe handoffs. Swipe continuity and large-image memory use need device verification.
- The viewer retains a prepared neighbor preview across its handoff and can show a cached thumbnail while an original is loading. Both paths pass through the shared privacy gate; visual transition checks remain pending.
- Secure-window protection is applied only when its flag changes, avoiding redundant window updates while sensitive viewer images load. The transition still needs device verification.

- About links to GitHub Issues for manual bug reports. A future improvement could use a GitHub issue form or prefilled link for reproducible steps and app/device version, with explicit user review before submitting any diagnostic information; no credentials or private data should be sent automatically.

- The repository includes a static GitHub Pages landing page and deployment workflow; publication requires enabling GitHub Actions as the Pages source and a successful workflow run. Artifact upload and deployment use separate dependent jobs to reduce intermittent artifact lookup failures; the updated workflow needs a GitHub Actions run to verify it.

- The Compose interface and splash screen use the bundled Lexend typeface; its SIL Open Font License attribution is included in `LICENSES/Lexend-OFL.txt`. The supplied transparent petal artwork is the shared source for launcher icons, app headers, splash screens, monochrome icons and Easter egg variants; themed hue treatments preserve the exact silhouette and scale.

- M0 foundation: Compose, Material 3, Hilt and layered Chromora fan adaptive icon with matching startup splash. User confirmed the earlier foundation screen launched on an API 37 phone emulator. Tablet, landscape and accessibility checks remain pending.
- M1 API and feed: live feed, pagination, refresh, a local SFW first-page cache and 429 retry/backoff with a request budget are implemented. Broader API models, offline coverage beyond that cache and additional contract coverage remain future work; M1 is not complete.
- M2 search and filters: text, uploader, wallpaper ID and similar-tag search, drafts, locally stored clearable history, named filter presets, restored active query/filters, and Wallhaven category/sort/size/ratio/color/purity filters are implemented. Tag lookup falls back to text because there is no verified catalog. Tag builder/catalog, full results restoration, and broader UI/device tests remain pending; M2 is not complete.
- Home search and filtering share one flow; the Home defaults editor uses matching expandable sections for categories, rating, sort, resolution/ratios and color.
- Search & filters includes Reset all to restore the query, search mode and filters to defaults; recent-search history and named presets are preserved.
- Search currently exposes text search only; its filter groups and the Home defaults filter groups start collapsed. Returning from Settings reloads Home only when the default filters changed.
- On Home, one tap on the active destination scrolls to the top when scrolled down, and refreshes only when already at the top. Switching from another destination to Home does not refresh the existing feed.
- Bottom navigation selection now slides between destinations with a spring animation and additional space around the active label.
- The main pages can also be changed with a horizontal swipe in the content area: left advances through Home, Library and Settings; right reverses. Incoming pages slide in from the corresponding side. Search and the wallpaper viewer keep their own gestures.
- Library combines local favorites and downloaded images in one destination. Both is selected by default, with Liked and Downloaded filters; entries sharing a Wallhaven ID are merged and carry separate status badges. It scans nested paths under `Pictures/Chromora` across available shared-media volumes, without requesting broad storage permission.
- First launch asks the user to keep `Pictures/Chromora` or grant Chromora persistent access to a chosen download folder through Android's system folder picker. Settings → Storage can change or reset the destination; custom-folder images are scanned only inside the user-selected folder.

- Choosing the default download folder does not automatically request photo access. The optional Find existing images action in Storage requests access to discover existing shared images.
- Navigation and Settings overview selection no longer flash a rectangular press ripple.
- Standardized the Material small control shape to pill form across buttons, chips and text fields; rounded rating badges to match while preserving panel and wallpaper tile shapes.
- Material 3 control audit confirmed pill shapes for buttons, chips and all text fields; navigation selection uses a spring-based expressive transition. Search now uses an inline placeholder inside its pill field.
- M3 viewer, downloads and wallpaper application: detail viewer, metadata, pinch and pan, double-tap fit-height, MediaStore download, share and screen-ratio positioning preview with zoom and independent Home/Lock selection are implemented. The viewer shows a spectrum loading bar until the original is ready, with an error and retry when it cannot be loaded. WorkManager schedules downloads with retry and cancellation, and Downloads lists app-owned saved images and work. Offline fallback can show cached metadata, but requires a connection to obtain the original URL. Large-image memory behavior, actual wallpaper application, background transfer and notification device checks, and hands-on multitouch verification remain pending. M3 is not complete.
- M4 authentication and sensitive-content controls: optional API-key verification, encrypted storage, recheck and removal are implemented. SFW is the default; NSFW requires a verified key. Sketchy and NSFW thumbnails use app-wide blur settings; unknown-rated thumbnails are blurred by default and have a **Blur unknown thumbnails** control. Unknown-rated remote images are hidden in the viewer; opening a local image reveals it and unknown downloads remain blocked. Purity badges and colored outlines are shared across Home, search results and Library and follow the global badge setting. Secure-window protection is applied. Image cache is cleared on key removal and attempted on rejection. Explicitly selected Sketchy and authenticated NSFW downloads are supported, with the key checked again before NSFW publication; real-account/device verification and full privacy, recents and accessibility checks remain pending. M4 is not complete.
- Library no longer offers an in-app delete control; downloaded images remain manageable through the user's file manager. Its tiles use actual image dimensions for local-only downloads.
- The wallpaper viewer ignores list purity filters after a wallpaper is opened; swipe neighbors stay navigable even when their ratings are excluded from Home/search results. From Library, the swipe sequence follows the active Library filter. Existing local downloads are opened from their saved URI and do not show a redundant Download action.
- The unlocked icon picker displays names without internal numeric IDs. Spectrum uses a distinct indigo background; Cyberpunk uses neon circuitry and Aurora uses borealis sky artwork behind the C in the adaptive launcher icon, picker and in-app splash. Retro uses aged instant-photo paper texture; Android system splashes use matching solid background colors.
- The offline Hapi cat animation appears beside the unlocked icon choices. Build-number taps provide short vibration feedback; the unlock celebration adds a longer vibration pattern alongside confetti.
- Subtle system haptics now accompany deliberate navigation, selection, toggle, favorite and viewer actions; continuous scroll and image gestures remain quiet. Device-specific haptic strength still needs physical-device confirmation.
- Optional app lock is available in Content privacy settings. Enabling and disabling it requires Android system authentication (strong biometric or device PIN/pattern/password), and the app requires authentication again when returning to the foreground. Device-level authentication still needs physical-device verification.
- When app lock is enabled, Chromora switches to a fingerprint lock cover as soon as the activity is leaving the foreground, before the overview representation is recorded. `FLAG_SECURE` protects foreground content and is released only after Compose commits the cover, so Overview can show the lock message and fingerprint mark. Physical-device transition timing still needs to be checked.
- M5 personalization: Home, Library and Settings navigation, local favorites and local collection actions from the viewer are implemented. Library merges favorites and downloads with Both as the default filter, plus Liked and Downloaded views; matching wallpaper IDs are deduplicated and display separate status badges. Download discovery includes app-owned `Pictures/Chromora` media and the selected folder. Wallhaven user collections are deferred at the user's request. The filter color wheel snaps to supported colors; a standalone Color Compass and richer previews remain pending. Preferences use Jetpack Preferences DataStore; the specified Proto DataStore migration, arbitrary primary/surface colors, remaining advanced theme tokens and full motion coverage remain pending. M5 is not complete.
- Home pull-to-refresh moves the header and feed with the gesture while the bottom navigation pill stays anchored, fades in a pull prompt and displays the spectrum loader while refreshing; device-level animation checks remain pending.
- Viewer navigation preloads permitted originals for up to two neighbors on either side into the shared image cache. Swipes reveal only cache-backed neighboring images and settle to the adjacent wallpaper after a quarter-width threshold; shorter gestures return to the current image. Cache reuse, memory use, gesture timing and transitions still require device checks.
- Viewer loading bars appear only after a short delay, avoiding flashes on fast cached-image loads while still indicating slower requests.
- Status and navigation bar icons follow Chromora's selected light/dark appearance, including the startup splash.
- Returning to Home from Settings reapplies the latest saved default filters and reloads the feed, including system Back navigation.
- Back from active search results clears the query to return to the Home feed.
- Back navigation from Liked collections returns through the collection list and Favorites before Home; other top-level pages and the wallpaper viewer return to their parent page.
- Experimental wallpaper rotation has its own section in the settings rail.
- Long-pressing a permitted wallpaper tile in Home or search results adds it to local Liked items and plays a heart burst animation.
- About explains the app and local-data behavior, links to Wallhaven, and displays the configured version name and build code.
- About's seven-tap build-code Easter egg unlocks six selectable adaptive icons; the selected variant drives the launcher alias, in-app mark, splash colors and matching loading animation. All seven launcher icons were checked in the API 37 emulator app drawer.
- The About build-number Easter egg now shows seven distinct, smaller kitten faces peeking from randomized screen edges, one per tap. They face inward, vertical-edge cats are flipped so their ears point into the app, and faces stop at the nose; a one-second pause retracts them and resets the tap sequence. Only the version/build text is tappable.
- The icon picker shows full labels and the complete version/build row is a single seven-tap target. Adaptive foregrounds and system/in-app splash marks use the selected layered fan artwork.
- Launcher icon selection updates aliases together where supported, enables the new choice before disabling others on older Android versions, and reconciles saved selection at startup and after an app update. An API 37 emulator accepted an in-place update, and an instrumentation test verified fallback for an unavailable selection and recovery when no launcher alias is enabled. An update that actually removes the selected alias and launcher refresh still need device verification.
- Icon choices contain the original Default plus six unlocked designs. Each adaptive foreground is inset within Android's safe area; all seven icons were checked in the API 37 launcher app drawer and fit within its adaptive mask. The emulator was restored to the Default icon afterward.
- The viewer uses floating top controls, a stationary expandable details panel and tap-to-hide controls. A focused emulator test covers panel expansion and separate download and apply actions; visual, accessibility and gesture checks on a phone remain pending.
- Viewer sharing sends the Wallhaven page link; wallpaper application stages a private temporary copy from the image cache when available, falling back to the network. An emulator test covers staging and cleanup from a synthetic cache entry; actual wallpaper application needs device verification.
- Wallpaper positioning tests cover the screen-ratio viewport, independent Home/Lock selection, zoomed crop bounds and all eight EXIF orientations on an emulator. Actual launcher presentation and pinch handling still need a physical-device check.
- An opt-in experimental setting enables two-finger free rotation in wallpaper positioning. Emulator tests cover the gesture, persisted setting, rotated framing and output across EXIF orientations; applying on a physical device still needs verification.
- Feed and saved grids prefer original-shaped Wallhaven thumbnails and retain old cropped thumbnails as a fallback; common portrait and landscape ratios use their natural tile proportions. Very extreme ratios remain bounded and follow the Fill thumbnails setting.
- Storage offers a bounded image cache (128, 256 or 512 MB; 256 MB default), usage display, clearing and network-aware preload controls. Changing the limit prompts for a restart because the active Coil disk cache has an immutable limit; the restart flow still requires device verification. Downloaded files are separate.
- Downloads show progress and completion notifications when permission is granted. WorkManager reschedules eligible work, but real-device background, process-death and notification tests remain pending; WorkManager jobs remain subject to Android scheduling limits.
- Settings navigation: an Android-style category overview opens full detail pages; the vertical rail and its side preference are removed. Category-to-detail transitions slide forward, and toolbar/system Back returns to the overview with the reverse animation. All main tabs extend behind the bottom navigation pill and Android navigation area, with scroll clearance for their last controls. Named color presets provide coordinated light and dark surfaces and containers, including Cyberpunk, with swatch previews; the custom accent previews while dragging and saves on release. Further accessibility, visual and small-screen checks remain pending.
- M6 adaptive QA and release readiness: foldable support is now a priority. Home and Library adapt grid columns to available width; the activity has no fixed orientation and handles screen size, layout and orientation changes without a configuration-driven activity relaunch. This initial pass saves unsubmitted filter selections across recreation and avoids resetting restored Home scroll position on recreation. Fold/unfold, resizing, multi-window, hinge handling, viewer continuity, search/filter controls, accessibility and Play listing screenshots remain to be tested and addressed; Tier 3 compliance is not yet established. APK and CI release preparation remains in progress.
- On one connected foldable emulator, the same MainActivity instance survived a fold and unfold after the configuration change; before the change, the system logged an activity relaunch on unfold. With a wallpaper viewer open, the same wallpaper and viewer controls remained in the accessibility hierarchy in both screen sizes, and the same activity instance remained active. This is not a visual or physical-device verification; zoom, gestures, app-lock behavior and continuity across other screens still need testing.
- A supplied recording showed Chromora's feed briefly appearing underneath the full-screen viewer dialog during fold transitions. A backdrop alone did not resolve the report. The viewer now replaces the browse screen inside the activity window, with browse state retained for Back and screenshot protection applied to the active content.
- On the Pixel 10 Pro Fold emulator, opening a feed wallpaper on each display and switching to the other kept the same wallpaper in one Android window. No feed elements were present in the viewer's accessibility tree before or after either switch. Back restored the feed after both checks. This verifies the window structure and viewer continuity, while a frame-level visual check of the physical display handoff remains pending.
- The activity window had screenshot protection during an unresolved wallpaper lookup and released it after Back returned to the SFW feed. The viewer details test passed. Unknown-rated remote viewer content is hidden by the shared presentation policy; the protected-image device test and app-lock and Recents behavior still need verification.
- Foldable regression review compared the layout with Google's open source JetNews sample, which adapts navigation from the current window size. Chromora now measures its tab animation from the app layout, gives the search keyboard its own space, keeps the submit button reachable within the scrollable form, and exposes the active tab to accessibility services. The debug app and instrumentation APKs build after updating stale Settings and viewer test fixtures. On the Pixel 10 Pro Fold emulator, a typed Search draft remained visible and the same activity stayed in the foreground after both folding and unfolding.
- The same selected wallpaper and foreground activity also survived both transitions when opening an SFW wallpaper from a deep link. Four focused instrumentation tests passed (tab selection, viewer controls, and Settings persistence). The existing privacy-policy unit assertion still fails (38 of 39 unit tests passed). These checks do not verify the visual launcher flash or split-screen and hinge behavior.
- For the separately reported Android launcher flash, an emulator comparison found approximately two-second display synchronization timeouts with both Chromora and Android Settings; the unfinished windows reported were system screen decorations and, in one Settings transition, the status bar. The Chromora activity remained active and its SFW feed window did not have FLAG_SECURE in that check. These observations do not establish why the launcher is visible only with Chromora; do not treat the issue as resolved.

Remote favorites and collections writes are not provided by the documented API. Production readiness also requires device testing, current policy review and asset licensing review.

Documentation: The README and website include current debug-build emulator screenshots of Search & filters, Settings and Appearance; build and release instructions are in `docs/BUILDING.md`. These screenshots do not replace pending Play listing or physical-device verification.

## First-release follow-up

- Current app version: 0.1.11 (version code 12). The release workflow automatically increments the patch and version code for each release.

- Shared `https://wallhaven.cc/w/{id}` links route into the in-app viewer. Links use a strict host/path/ID check; Android domain verification is not claimed because Chromora does not control Wallhaven's asset-links file.
- Offline Home keeps up to 60 recently loaded SFW results for the current default filter key and uses that snapshot when initial loading or refreshing fails. Coil's image cache remains separate and size-bounded; offline image availability depends on what Coil has retained.
- Storage settings can export/restore local Likes, Home default filters and filter presets as a validated JSON file. Restoring merges Likes and replaces the exported filter preferences. API keys, downloaded files and image cache are excluded.
- Filter section headers now expose button and expanded/collapsed semantics; the color wheel announces its current shade and points TalkBack users to the accessible color list.
- Pixel device checks are still pending: open a shared Wallhaven link from another app and from Chromora already running; airplane-mode cold start/refresh and cached image availability; backup/restore through the system document picker; and TalkBack, large text, navigation gestures, status/navigation bars and app-lock recents behavior. No physical Pixel verification is claimed by this implementation pass.
- Download failures now retain a user-facing reason in the WorkManager result/notification, with recovery guidance for revoked folder access, low storage, account restrictions and unavailable originals. The Library's failed-job card can retry the existing request. Network, media-provider and background-retry behavior still needs device verification.







Performance note (24 November 2026): The earlier animated feed header was replaced by a permanent compact header; the feed uses list content types. Debug-build emulator smoke checks showed uneven frame times on its 60 Hz display; release-build profiling on physical 120 Hz hardware remains pending. No 120 Hz performance claim has been established.

- Library files now use the shared wallpaper viewer, including local files without Wallhaven IDs. Opening an unknown-rated local file reveals it with a rating warning; its thumbnail remains subject to the unknown blur setting. Shared viewer zoom and device gesture checks remain pending.

- Downloaded images use their local file and rating when Wallhaven details are unavailable, including removed originals; device verification of this failure path remains pending.

- Viewer zoom uses local file dimensions, including decoded dimensions when provider metadata is missing, so fit-height does not depend on Wallhaven details. Physical-device gesture and animation checks remain pending.

- Cyberpunk uses the selected C7 neon circuitry design across the launcher, icon picker and splash; launcher masks and visual appearance still need device verification.

- The former Holo launcher option is now Cosmic, with the selected nebula artwork and an orbiting-star loading animation. Launcher appearance and animation need device visual verification.

- Stained Glass is a separate selectable launcher icon with a colored-pane loading animation; visual device verification is pending.

- Cyberpunk loading uses a C7-inspired neon frame, circuit pulses and scanning light; physical-device visual checks remain pending.

- Home and About use standalone transparent Cosmic and Stained Glass marks, with spacing in the Home title; device visual verification remains pending.

- The dock selection uses a solid theme-aware highlight with constrained liquid motion. Contrast, animation and appearance across wallpapers require device visual verification.

- The active dock highlight follows the end curve with even insets and a subtle theme-contrasting edge; visual verification across device sizes remains pending.

- The dock context end maintains a circular outer boundary around its active highlight, including during its opening transition; visual verification across devices remains pending.

- The shared navigation dock no longer draws a drop shadow on Home, Library, Settings or viewer screens; visual device verification remains pending.

- Dock and radial icons use steady theme colors against contrast-adjusted glass instead of changing with wallpaper brightness. Context-adjacent navigation spacing follows the main dock curve; physical-device contrast and visual checks remain pending.

- Dock glass adjusts its tint to keep steady, solid icons legible without an outline; physical-device visual verification is pending.

- Glass dock tint can be lighter while preserving existing contrast thresholds; visual checks against varied wallpapers remain pending.

- The Glass dock has a persisted tint slider (default 60, range 0–100), live preview, theme backup support and contrast outlines where needed. Device visual checks remain pending.

- Appearance mode and colors use preview cards; short option lists use segmented buttons and longer lists use selection sheets. Device visual and accessibility checks remain pending.

- Account, About and Experimental settings have clearer connection status, grouped app information and a rotation illustration. Device visual, accessibility and real-account checks remain pending.

- Content Privacy includes a synthetic preview driven by the shared thumbnail presentation policy. Storage leads with real cache usage and groups folder, preloading and backup actions; physical-device visual checks remain pending.

- Feed Layout groups grid, image, navigation and app-wide motion choices with a synthetic preview and Fit/Fill illustrations. Appearance previews the shared dock with live Tint, Frost and Refraction; physical-device visuals and accessibility remain to be checked.

- Wallpaper positioning uses a fixed full-screen-ratio preview with hideable dock-styled controls, temporary zoom and guide panels, and a separate Home/Lock destination step. Existing crop and orientation handling is retained; physical-device launcher, visual and accessibility checks remain pending.
# App lock timeout

- Content privacy offers an app lock delay of immediately, 1, 2, or 5 minutes in the background. The recent-app cover remains active during the delay, and a fresh process requires authentication. Physical-device lifecycle and authentication checks remain pending.

# Search navigation

- Active search state remains available when navigating between Home, Library and Settings. Home defaults changed during an active search are applied when that search is cleared. Physical-device navigation checks remain pending.

