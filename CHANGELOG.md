# Changelog

- Hide viewer controls during a downward dismiss drag and make the scale-down more noticeable; restore controls if the drag is reversed.

- Added subtle viewer scaling during downward dismiss drags, blending into the return-to-grid transition.

- Made the whole viewer follow downward close drags while the backdrop fades to reveal the previous screen.

- Made the viewer image follow a downward close gesture and return smoothly if the drag is reversed.

- Added downward swipe to close the unzoomed viewer, reusing the thumbnail return animation and animating exits without a thumbnail.

- Redesigned the About cat as a sleepy, expressive cartoon that reacts to unlock taps and celebrates after the icons are unlocked.

- Added a friendly message after seven taps on the About version, separate from the cat's icon unlock.

- Moved the launcher icon Easter egg from the About build number to the dancing cat.

- Updated the app-lock timeout selector to use the same selection sheet as other settings.

- Renamed Experimental to Wallpaper setter, updated its icon and description, and added preferences for available composition guides and the positioning gesture hint. Free Rotate is no longer labeled experimental.

- Removed the viewer orb's long-press download shortcut; downloading remains available in its actions menu.

- Replaced the viewer's filter-shaped wallpaper actions icon with a custom picture-and-sparkle symbol.

- Added bounded momentum when flicking a zoomed or height-fitted image in the viewer.

- Removed the viewer's quarter-screen swipe distance requirement for navigating between wallpapers.

- Preserved Home and search-results scroll positions when the app-lock cover appears while switching apps.

- Refined Ink & Gold's splash and title with kintsugi seams, and gave Crystal a faceted title and orbiting-shard loading animation.

- Added Enamel Garden, Ink & Gold and rainbow Crystal icon themes with matching splash screens, Home titles and loading animations.

- Removed the inset tile border from the Stained Glass launcher icon.

- Added one-time, dismissible snackbar hints for context actions on Home, Library and the viewer.

- Added clearer empty, connection and cached-image states with recovery actions.

- Replaced the Library dock icon with a bookmark.

- Reduced custom theme drag rendering work by caching wheel artwork, palette calculations and background textures.

## Unreleased

- Made the Library phone grid follow the Feed layout column setting.

- Added independent Library rating toggles for SFW, Sketchy, NSFW and unknown-rated images.

- Stopped automatically requesting photo access when choosing the default download folder. Existing images can still be found through Storage settings.

- Made the Library orb refresh downloads directly.

- Arranged two-action context menus in a V above the dock, with clear spacing from the dock controls.

- Updated Library view and sort selectors to use the themed selection sheets used in Settings.

- Redesigned the Library as a spacious gallery with view and name-sort controls, the shared Chromora header, and thumbnails that reflect saved image dimensions.

- Fixed Home and Search content-rating filters and account connection blocking access to saved wallpapers in the Library.

- Added one-tap Clear actions to active resolution, aspect ratio, and color tiles.

- Marked active image filters and content ratings with checkmarks, added Clear ratios, and corrected the search field error styling for invalid filter selections.

- Moved search confirmations into dismissible messages below the header. Validation errors stay visible until dismissed or edited.

- Added a theme-colored Applied preset panel. Tap × to restore the filters you had before applying a preset.

- Made categories and content ratings directly selectable, grouped image filters into three tiles with dedicated editors, and placed matching sort buttons above the image filters. Recent searches appear on field focus, preset actions sit below Image filters, and the submit button stays visible above the dock or keyboard.

- Restore the default launcher icon after an update removes the selected icon.
- Changed pre-releases to target the next stable patch and increment their suffix; stable releases promote that patch. Both workflows increment the build number.
- Refreshed the website's Settings and Appearance screenshots using the current emulator build.
- Added GitHub and Obtainium download badges to the website and refreshed its wallpaper preview and offline library descriptions.
- Replaced the Home and search-results title with the approved illustrated wordmarks for all eight icon styles, including dark-theme adaptation.
- Styled the shared Home and search-results wordmark for each launcher icon, with colors adjusted for background contrast.
- Redesigned Account settings around a connection status card, with separate key management, setup help and privacy cards.
- Contained toggle press feedback within the capsule to remove its rectangular flash.
- Updated settings switches to a theme-aware split capsule with minus and check indicators, with support for reduced motion.
- Replaced the composition guide dropdown with a themed picker and clarified how to enter and leave the full wallpaper preview.
- Added independent Home and Lock wallpaper rotation when experimental free rotation is enabled and both screens are selected.
- Replaced wallpaper positioning with an immersive preview, hideable dock-styled controls and a separate Home/Lock destination step.

- Refined Feed Layout and Appearance with grid and dock previews, visual fit choices and accurately labeled app-wide motion controls.

- Refined Content Privacy and Storage with a synthetic privacy preview and clearer cache and folder sections.

- Refined the Account, About and Experimental settings pages with clearer status, grouping and rotation guidance.

- Replaced choice carousels with appearance preview cards, segmented controls and selection sheets.

- Added a dock glass tint slider with live preview, zero tint and theme backup support.

- Reduced the glass dock tint where icon and selection contrast allow it.

- Replaced outlined dock icons with solid icons on contrast-adjusted glass.

- Stabilized dock icon colors over changing wallpapers and aligned the control beside the context button.

- Removed the navigation dock drop shadow on all screens.

- Matched the context button highlight to the curved end of the navigation dock.

- Aligned the active dock highlight with the dock ends and added a subtle edge for definition.

- Updated the active dock highlight to a solid theme-aware circle with fluid movement.

- Fixed Cosmic and Stained Glass marks in the Home title and About screen.

- Updated the Cyberpunk loading animation to match its neon circuitry frame.

- Added Stained Glass as a separate launcher icon with a colored-pane loading animation.

- Replaced Holo with the selected Cosmic launcher icon and an orbiting-star loading animation.

- Updated the Cyberpunk launcher icon and previews to the selected refined C7 neon circuitry design.

- Preserved local image dimensions for fit-height and pan when Wallhaven details are unavailable.

- Kept downloaded images and permitted local actions usable when their Wallhaven details are unavailable.

- Library images now share the wallpaper viewer; unknown-rated local images open directly with a rating reminder and the same fit-height gesture.

- Kept the viewer’s current zoom and pan when fit-to-height is retargeted or interrupted by a gesture.

- Made double-tap fit-to-height focus the tapped image area within its pan limits.

- Animated the viewer’s double-tap fit-to-height transition, with immediate reduced-motion and gesture interruption.

- Added SHA-256 verification for the Gradle wrapper distribution.
- Added wallpaper tile press feedback, grid-to-viewer transitions, and a spring-based viewer swipe handoff.
- Animated search entry, result reveal, download progress and completion, and theme accent and custom preview changes; respected reduced motion in settings navigation.

- Let the dock droplet settle into a newly varied shape at each destination.

- Smoothed the dock droplet’s spring-driven arrival and enabled subpixel positioning during movement.

- Made the dock droplet follow the theme accent and added a livelier arrival rebound.

- Made the dock highlight squeeze between measured tab bounds, retarget mid-flight, and move its shine with the liquid surface.

- Lit the navigation highlight as a curved droplet, with a drawn fallback on Android 12.

- Added rounded lighting, reflected glints and independently varied idle movement to the navigation highlight.

- Made the navigation highlight flow and stretch more visibly as a liquid blob.

- Added a separate signed pre-release workflow with distinct version and tag suffixes.
- Added GitHub and Obtainium download badges to the README.
- Redesigned the About page's dancing cat as an orange cat with pointed ears, whiskers and a tail, and added a side-to-side bounce with alternating paws.
- Made the Wallhaven contact-page text in About open in the default browser.
- Fixed the spacing between the resolution and Sketchy or NSFW label in the viewer's info bubble.
- Corrected duplicate dependency inventory entries and traced AndroidX, Dagger lint, protobuf and Public Suffix List release sources.
- Added a Wallhaven independence, wallpaper-rights and copyright contact notice to About, the README, website and F-Droid description.
- Inventoried resolved release artifacts and bundled third-party notices and license texts, including Public Suffix List and JSR-305 annotation terms.
- Added F-Droid's Gradle wrapper to the F-Droid build test environment after its first run could not find Gradle.
- Added a manually dispatched F-Droid container build test and bundled the Chromora and Lexend license texts in the app; documented outstanding dependency notice checks.
- Verified the bundled Lexend font against Google Fonts, recorded release dependency POM metadata and checked the local release APK signing state.
- Reviewed cached license metadata for the resolved release runtime dependency graph and documented the remaining F-Droid checks.
- Replaced the unlicensed cat GIF with an original motion-aware Compose animation and replaced the Home documentation image's wallpaper thumbnails with generated artwork.
- Licensed Chromora's source under Apache-2.0 and documented the remaining F-Droid asset and dependency review.
- Added F-Droid listing text and documented inclusion prerequisites and release signing considerations.
- Added the supplied Home image to the README and website screenshot galleries.
- Added a release workflow checkbox to publish a GitHub pre-release.
- Restored the single-run signed release workflow after testing the separate candidate flow.
- Added README badges for the main-branch debug and release builds and GitHub Pages deployment.
- Updated README implementation notes and website link, and refreshed the README and website with emulator screenshots of Search, Settings and Appearance.
- Redesigned all six alternate launcher marks with distinct theme-specific silhouettes and matched them across launcher icons, previews and splash screens.
- Refined the Cyberpunk and Holo marks with neon paneling and smooth iridescent layers.
- Aligned the alternate adaptive launcher marks with the default icon's visual center.
- Redesigned the six alternate icon loading animations with distinct equalizer, circuit, ribbon, cassette, prism and bubble designs.
- Replaced Library's liked and downloaded text badges with icons; filtered views show only the other status.
- Fixed adaptive dock icons sampling a transparent page instead of its background when opening Search or other screens.
- Checked adaptive dock icon transitions in Light, Dark and AMOLED themes on an emulator.
- Changed the default dock Frost setting to 30, preserving explicitly saved values.
- Kept the point under the fingers anchored while zooming the viewer and allowed pinching out of fit-height mode.
- Moved the dancing cat into the About page's Links & support card.
- Added live Glass slider previews, settings overview summaries, individual privacy descriptions, cache usage progress, responsive choices and separate About sections.
- Grouped related controls across the remaining Settings pages, clarifying privacy, appearance and storage tasks.
- Redesigned Feed layout with a live grid illustration, direct selection controls, and grouped grid, motion and navigation settings.
- Standardized Settings typography and grouped carousel labels with their controls, giving selected values more room.
- Made glass dock and radial icons choose a light or dark color from the protected backdrop on supported devices.
- Changed light-mode glass dock and radial icons to dark grey and removed their halo and white outlines.
- Made radial actions follow the dock's Glass or Solid style, including the Frost and Refraction settings.
- Verified zero and adjustable frost rendering and protected disabled radial actions with emulator coverage.
- Replaced the Frosted dock style with adjustable Frost and Refraction sliders under Glass, preserving the current Glass defaults and migrating older Frosted preferences.
- Added navigation checks for rapid selection changes and minimum touch targets in left-to-right and right-to-left layouts.
- Replaced the viewer's content-rating info icon with a shield to distinguish it from image details.
- Aligned the local-file viewer with the image-info control and options menu, including local image sharing.
- Made the viewer info card more translucent and added a small chevron when more tags can be revealed by scrolling.
- Moved wallpaper information to an expandable top-left resolution control, moved sharing to the radial menu, and removed the viewer's collection control.
- Replaced the viewer's large details panel with a compact expandable card that follows the dock style and shows available file size.
- Moved viewer favorite, download and set actions into a tap-open options orb; holding the orb downloads when available. Removed the duplicate viewer controls and fit-height button.
- Made the Library options orb open its radial menu on tap, replaced the filter chips with a colored current-view label, and removed the duplicate refresh button.
- Made recent-search chips fill the search field without submitting, so filters can be adjusted first.
- Preserved submitted search text when refining filters, added a clear button, and made Home end an active search even when results are scrolled.
- Kept text-search results selected on the context orb, returned filter-only results to Home, and prevented the faded dock shadow from being clipped.
- Removed the duplicate Home header search button and gave the Home context orb a search icon.
- Made the open context orb close its radial menu instead of triggering its primary action, with an accessible close label.
- Removed the ring around the active navigation highlight.
- Added a gentle idle deformation to the selected navigation blob, disabled when motion is reduced.
- Made the active navigation highlight deform into an organic blob during transitions before settling back into a circle.
- Gave the glass dock's active blob a theme-accent highlight and a softer spring stretch and settle.
- Made Glass clearer and strengthened refraction near the dock edges, with contrasting icon outlines over changing backgrounds.
- Added an Appearance carousel for Glass, Frosted and Solid dock styles; Glass is the default.
- Added a liquid-glass dock with a locally rendered blurred backdrop, lens-like refraction on supported devices, and a contrast-aware fallback.
- Changed the Library icon to a floppy disk to make saved content easier to recognize.
- Narrowed the navigation dock and centered its end destinations with consistent clearance.
- Moved the dock selection to the search orb while Search & filters is open and aligned the circular highlight with the end icons.
- Animated context actions as staggered drops emerging from and returning to the orb, with a reduced-motion fallback.
- Made all context-menu actions sit at an equal distance from the orb's center.
- Raised the outer context actions to clear rounded bottom screen corners.
- Removed the newly added Library collections interface and limited context menus to four actions.
- Pulled context actions closer around the orb across all screens, following its upper and outer edges.
- Brought the context-action arc closer to the orb and reduced its height.
- Positioned the context fan around the orb and corrected popup anchoring for edge-to-edge screens.
- Replaced the context orb's action list with an accessible radial fan that follows the orb's side of the dock.
- Made the selection circular and narrowed the dock; the orb merges into a centered pill when unavailable and returns on contextual pages.
- Added a leading/trailing context-orb preference, search and local-image viewer actions, and scroll-aware dock fading.
- Extended the viewer orb to downloaded wallpapers and added a share-link shortcut.
- Added the main dock to the wallpaper viewer with a guarded download orb and shortcuts to set or locally favorite an image.
- Added a Library context orb for refreshing downloads and switching local library views.
- Added an upward swipe on the Home filter orb to open its action menu.
- Added a Home filter orb menu with shortcuts for sort, random wallpapers and content ratings.
- Made the navigation dock smaller with icon-only destinations and a smoothly connected Home filter orb.
- Started the adaptive navigation dock with a theme-tinted floating capsule, springing selection and a connected Home search-and-filters button.
- Main-page swipe navigation wraps between Home, Library and the Settings overview; search results and settings categories keep their own gestures.
- Expanded Git ignore rules for Kotlin and native build caches, generated packages, local environment files and signing certificates.
- Made wallpaper composition guides adapt their contrast to the underlying preview.
- Added 4×4 and 5×5 grids, diagonal cross, center circles, a golden spiral and 10% margin guides to wallpaper positioning.
- Added matching colored category icons to Settings page titles.
- Styled secondary action buttons across the app with theme-aware tonal colors and added icons to common settings actions.
- Converted cache limit and wallpaper preloading choices to looping carousels.
- Grouped Reset with themed import and export actions in Appearance.
- Converted Feed layout settings, including thumbnail fit, to looping carousels.
- Replaced text-size choices with a 90%–120% slider in 5% increments.
- Replaced Appearance mode and color theme choices with looping dials and palette-colored theme highlights.
- Added center-crossing haptic ticks to the sort and color-family dials, with smoothly changing family-colored highlights.
- Made the sort dial follow continuous finger movement and settle on release.
- Made the sort dial wrap continuously in both directions.
- Updated the sort carousel with a fixed highlighted selection and moving neighboring options.
- Replaced the sort dropdown with a swipeable, animated selector and accessible arrow buttons.
- Gave each search filter category its own theme-derived icon color and replaced the sort-order text button with an icon.
- Added theme-colored search surfaces and filter-section icons.
- Added individual recent-search removal and renamed the history action to Clear all.
- Raised the viewer's maximum zoom to 16× fit-to-height scale and matched it in regular mode.
- Animate the viewer's rating warning only for unknown images; known ratings use a muted change-rating icon.
- Added an AMOLED icon beside the custom theme mode controls; AMOLED uses a single color point and a black background.
- Gave each Settings category a distinct icon color, with light and dark variants.
- Moved the motion control into Feed layout and removed its separate Settings category.
- Removed the Surface tone setting and the System colors note from Appearance.
- Updated the custom theme popup itself live, matched the segmented wheel to the supplied mockup, and added a draft light/dark switch.
- Replaced the inline custom color wheel with a draft-and-apply harmony-ring popup, and mapped its points to background, button and accent colors.
- Moved local rating actions from Library tiles into an animated viewer warning button, with color-coded rating choices.
- Look up existing download ratings using recognized filenames; original-file comparison is available on request.
- Persist download ratings independently of MediaStore descriptions, use local file ratings in Library, and let users classify unknown items or check a matching Wallhaven ID.
- Find existing images in the default Pictures/Chromora folder when photo access is granted, and refresh Library after download-folder settings change.
- Placed Reset next to Set as Default in Search & filters, with matching outlined buttons and icons.
- Added an action in Search & filters to save the selected filters as Home defaults.
- Removed thumbnail elevation from layout settings and wallpaper grids; older theme files remain importable.
- Restricted color wheel touch handling to the wheel so swipes beside it can scroll settings.
- Added color harmony choices, independently movable floating points, procedural textures and gradient opacity, and adjusted the color wheel toward Zen's lightness mapping. Theme exports now include these settings.
- Reworked custom color selection around a linked color wheel with single, double and three-point modes; made the app gradient more visible.
- Extended the custom theme editor with movable color points, saturation and brightness controls, a live spatial background gradient, and versioned theme exports.
- Started a multi-point custom color editor with a blended preview, up to three accent hues, and theme export support.
- Keep Cyberpunk and Aurora artwork visible within adaptive launcher icon masks, and show the startup loading screen after app-lock authentication.
- Added selectable composition guides to the wallpaper positioning preview: thirds, square, diagonal + square, golden ratio, center cross and off.
- Separate Pages artifact upload and deployment into dependent jobs to reduce artifact lookup failures.
- Added an app unit-test check for pull requests.
- Preserve incoming previews across swipe handoffs and show cached thumbnails while viewer images are loading.
- Avoid repeatedly reapplying secure-window protection while a sensitive wallpaper loads or the viewer recomposes.
- Predecode a screen-sized preview of the next eligible wallpaper, including Sketchy and authenticated NSFW images, to reduce viewer loading during swipes.
- Keep recently displayed viewer images visible when swiping between them, including when returning to the previous wallpaper.
- Hide unknown-rated images in the viewer until their rating is known.
- Refresh incoming viewer previews as preloading finishes and reuse the image cache after a swipe.
- Added a Report a bug button in About that opens the project's GitHub Issues page.
- Added the Chromora mark to the top of the README.
- Added a responsive project landing page and GitHub Pages deployment workflow.
- Added a branded GitHub repository social preview image.
- Streamlined the README, added emulator screenshots, and moved build and release instructions to a dedicated guide.
- Keep Search usable with the keyboard open or in short windows, measure tab transitions from the actual app window, and expose the active tab to accessibility services.
- Show the wallpaper viewer in the main app window so switching foldable displays cannot expose the feed underneath a separate viewer window.
- Handle screen size and orientation changes in the Compose activity so folding and unfolding can reflow the existing UI without an activity relaunch.
- Started foldable continuity work: preserve unsubmitted search/filter selections and avoid resetting Home's restored scroll position solely because the activity was recreated.
- Invoke the Gradle wrapper through Bash in CI so Git's non-executable `gradlew` file mode on Windows checkouts does not block runner builds.
- Fixed CI setup for Android API 37.0, which is published under the `android-37.0` SDK package name.
- Added GitHub Actions workflows for debug APK builds on `main` pushes and manual builds from any branch. Added a main-only manual release pipeline that increments patch/version code, builds and verifies a signed release APK, tags the release, and publishes it to GitHub Releases.
- Replaced the fan redraw with the supplied transparent petal artwork for the default. Created themed hue treatments from the same source so the exact silhouette and scale are consistent across launcher, monochrome, in-app, picker and splash artwork.
- Active search results show a compact animated, tertiary-colored query pill with a search icon in the Home header instead of a separate query line; the pill reopens search and includes a clear action.
- App lock now commits a fingerprint and “Chromora is locked” cover on the early activity-leave callbacks, before Android builds the overview representation; foreground content remains screenshot-protected.
- Replaced Capriola with Lexend throughout the app and splash screen. Bundled Lexend and its SIL Open Font License for offline use.
- Bumped the app version to 0.1.3 (version code 4) for the next installable update.
- Failed downloads now show actionable causes for lost folder access, low storage, account restrictions and unavailable originals. Library offers a direct retry action for failed jobs, and download notifications carry the same recovery hint.
- Open Wallhaven wallpaper links in Chromora, including links delivered while the app is already running.
- Keep up to 60 recent SFW Home results for the active filter selection and fall back to them when a refresh cannot reach Wallhaven.
- Add export/restore for local Likes, Home default filters and filter presets; imports merge Likes and do not touch API keys or downloaded files.
- Add clearer TalkBack semantics to collapsible filter sections and describe the color wheel selection.
- Added subtle, system-respecting haptic feedback to navigation, intentional selections, filter and settings toggles, likes, viewer actions and completed viewer swipes. Continuous scrolling, panning and zooming remain silent.
- Added the offline Hapi cat animation beside the unlocked icon choices. Easter-egg taps give short vibration feedback, and the seventh tap triggers a longer vibration with the confetti unlock celebration.
- Removed numeric IDs from the unlocked icon picker. Spectrum uses a deep indigo field; Cyberpunk has neon circuitry; Aurora has borealis sky art; Retro uses aged instant-photo paper texture. Backgrounds appear behind the C in the adaptive icon, picker and in-app splash; system splashes use matching solid colors.
- Viewer no longer applies Home/search/Library purity filters to the opened wallpaper or its swipe neighbors. Saved navigation follows the active Library view and includes only its visible entries; local downloaded copies are used in the viewer and suppress the Download action.
- Removed Library's per-thumbnail delete controls so saved files are managed from the user's file manager. Library tiles now use the downloaded image's native dimensions when no Wallhaven metadata is available and have slightly wider grid columns.
- Applied the app-wide content privacy policy to Library thumbnails: Sketchy and NSFW remain blurred according to their controls, and unknown-rated thumbnails are blurred by default with a new **Blur unknown thumbnails** setting. Library now displays the same colored purity badge and rating outline as Home and search results; the global badge setting controls all thumbnail surfaces.
- Kept the bottom navigation pill anchored during Home pull-to-refresh and tap-to-refresh; only the Home content follows the pull gesture.
- Added first-launch download-folder setup and a Storage setting to choose or reset the download destination. Custom locations use Android's persisted folder picker grant; default app-owned media keeps working without broad storage permission. Downloads and Library discovery now honor the selected folder.
- Reworked Home navigation: removed double-tap refresh; tapping active Home scrolls to the top when needed and refreshes only when already at the top. Switching to Home from Library or Settings remains a single immediate navigation action and leaves the feed in place.
- Updated stale Android instrumentation checks to use the Home/Library/Settings navigation and the current Settings category overview; removed the obsolete settings-rail preference check.
- Bumped the app version to 0.1.1 (version code 2) so it can be installed as an update over version 0.1.0.
- Added a bundled, transparent Hapi Hapi Hapi cat animation below the About content so it also appears offline.
- Clear the saved search draft when search is cleared or the user returns to Home, so reopening Search does not restore stale text.
- Fixed bottom navigation taps to use the same directional page-slide animation as horizontal page swipes. Removed Collections from the Library; its Both, Liked and Downloaded filters remain.
- Combined local favorites and Chromora-folder downloads in a single Library destination. Both is the default filter; Liked and Downloaded filters are available. Wallpapers are deduplicated by Wallhaven ID and show independent Liked and Downloaded badges. The scan covers nested paths under `Pictures/Chromora` across available shared-media volumes.
- Replaced the settings category rail with a Settings overview inspired by Android's category-list pattern. Category rows open full detail pages; toolbar Back and system Back return to the overview first. Detail pages slide in, and Back plays the reverse transition.
- Hide Chromora's task preview in Android Overview whenever App lock is enabled. Android 13+ uses the recents-only screenshot suppression API; Android 12 uses secure-window protection.
- Added horizontal swiping across Home, Liked, Saved and Settings; left advances and right moves back, with the incoming page sliding from the matching direction. The gesture starts inside the page rather than at the screen edge and is suspended while Search or the wallpaper viewer is open.
- Made navigation between Liked, Saved and Settings respond on the first tap; only Home keeps double-tap recognition for its refresh action. Increased the nav pill's spring stiffness so its selection catches up sooner.
- Added an optional App lock control under Settings → Content privacy. Android's system authentication prompt accepts strong biometrics or device credentials; users must authenticate to enable/disable the lock and to resume Chromora after leaving it. A device PIN, pattern or password must be configured first.
- Audited controls against Material 3 Expressive: made every text-entry field explicitly pill-shaped, simplified the Search field to an inline placeholder, and used spring-based expressive motion for navigation selection.
- Removed the rectangular press ripple from bottom navigation and the Settings rail so only the rounded sliding selection indicator animates; renamed the Downloads destination to Saved in the bottom pill.
- Standardized Material control shapes to full pills and rounded rating badges to match; retained rounded-rectangle shapes for content panels and image tiles.
- Added a fluid spring animation for the bottom navigation selection and increased vertical breathing room around the active label.
- Applied the Capriola typeface throughout the app and splash screen, bundling its SIL Open Font License text.
- Removed the Home toolbar refresh button; double-tapping Home refreshes the feed, while a single tap on active Home still scrolls to the top.
- Simplified Search & filters to text search, collapsed every filter group by default, and stopped Home from reloading after returning from Settings unless default filters changed.
- Refined the Home toolbar refresh and search icons with a consistent outlined style.
- Combined Home search and filters in one screen with a persistent search action, recent-search chips, saved presets, and collapsible filter groups. Removed the separate Home filters shortcut.
- Reorganized live and default filters into matching expandable sections with clearer summaries, simpler sort controls, and a more discoverable resolution and ratio selector.
- Back navigation now unwinds nested Liked pages in order: collection to collection list, collection list to Favorites, then Liked to Home. Settings, Downloads, Search entry/results and the wallpaper viewer return to their expected parent page.
- Back button or gesture from active search results now clears the query and returns to the Home feed.
- Keep launcher icon aliases mutually exclusive when selecting an icon and reconcile stale alias states on app startup, preventing duplicate Chromora entries.
- Reoriented Easter egg cats from all four edges so their ears face into the app, and reduced their peek size by another 50%.
- Refined the Easter egg kittens into smaller, inward-facing upper-face peeks with softer ears that stop at the nose, and limited the tap target to the version/build text.
- Added seven distinct kitten peeks to the About build-number Easter egg. Each tap brings a randomly edge-positioned kitten in; a one-second pause retracts the group and resets the seven-tap sequence.
- Kept the original launcher icon as the Default option alongside all six unlocked designs and inset adaptive foreground art to fit Android's safe area.
- Updated the six unlocked launcher icons to use the selected glossy C artwork from the concept sheet; the About labels now wrap fully and the entire version/build row is the seven-tap target.
- Added a seven-tap About build-number Easter egg that unlocks six selectable adaptive launcher icons, matching splash treatments and icon-specific loading animations, plus an unlock celebration.
- Filled About with a Chromora overview, local-data note, Wallhaven attribution, and version/build identifiers.
- Long-press wallpaper tiles in Home and search results to add them to Liked, with a heart burst animation.
- Moved free wallpaper rotation into its own Experimental settings section.
- Reload Home with the current saved default filters when returning from Settings.
- Match Android status and navigation bar icon contrast to Chromora's active light or dark appearance.
- Delayed the viewer loading indicator briefly to prevent flashes on fast cached-image loads.
- Added an opt-in experimental two-finger rotation gesture to wallpaper positioning.
- Added a translucent dashed rule-of-thirds grid to the wallpaper positioning preview.
- Added pinch and slider zoom to wallpaper positioning, a screen-ratio preview, independent Home/Lock choices and bottom-aligned actions; removed the system crop option.
- Share wallpaper links and set wallpapers using cached originals without requiring a separate download.
- Kept the viewer's bottom panel stationary during wallpaper swipes and removed its redundant caret.
- Redesigned the viewer with floating controls, a compact expandable details panel, prominent download/apply actions and tap-to-hide immersive mode.
- Use Wallhaven's original-shaped thumbnails and improved tile ratios for portrait, landscape and ultrawide wallpapers, including existing saved items.
- Made viewer swipes follow the finger, revealing cached neighboring originals and returning to the current wallpaper if the swipe falls short.
- Prompt to restart Chromora after changing the cache limit, with an option to restart immediately or later.
- Added 128, 256 and 512 MB image-cache limits, usage reporting and Wi-Fi-only, any-network or disabled neighbor preloading. Cache limit changes apply after restarting the app.
- Preload permitted neighboring originals into the image cache and slide wallpaper content in the swipe direction.
- Moved the viewer actions to the left of its top bar and Close to the right.
- Keep the refreshing indicator in place as Home settles, preventing the pull prompt from flashing after refresh.
- Fade in a pull-to-refresh prompt with an arrow, then show a refreshing label during the loading animation.
- Animate the Home screen and navigation pill with the pull-to-refresh gesture, showing the spectrum loader while refreshing.
- Center the viewer's loading bar and image error message.
- Show the spectrum loading bar in the viewer until the full-resolution image is ready, without displaying a preview.
- Fade out the viewer preview when the original loads so mismatched preview crops do not remain visible around it.
- Kept the viewer preview and image area stable while details load, and faded in the original image to avoid repeated visual jumps.
- Keep the viewer visible between wallpapers, showing the next preview immediately while its original and details load.
- Load the original image when opening the viewer and toggle fit-to-height with a double tap.
- Enlarged the bottom navigation pill, icons and labels and added padding for easier reading and tapping.
- Named APKs with the app name, version and build variant, and documented release signing.
- Extended all tabs and search behind the floating navigation pill and Android navigation bar, with scroll space for the last controls.
- Improved button and active-state contrast across themes in bottom navigation and Settings, and made the bottom pill smaller.
- Added a positioning preview with Home, Lock and Both wallpaper targets and a system crop fallback.
- Added the Downloads destination with queued work, cancellation, saved-image open/share/delete, notifications and WorkManager-backed retries.
- Added local recent-search history with clearing, saved filter presets, restored search state and an SFW offline feed cache.
- Added local collection tools and guarded sensitive downloads; Wallhaven user collections remain deferred.
- Made the custom accent update live while dragging, saving the final hue on release.
- Resized the adaptive launcher foreground and monochrome icon to keep the full logo inside circular launcher masks.
- Added download progress and completion notifications, with an Android notification-permission request when starting a download.
- Added the Spectrum Fold logo and matching splash typography to the Home header.
- Added the Spectrum Fold adaptive launcher icon, matching Android launch screen and startup loading animation.
- Refined Cyberpunk dark colors and removed the redundant Settings close button.
- Gave every color preset coordinated surfaces and accents, added palette swatches, and redesigned Cyberpunk in light and dark modes.
- Shortened the settings rail and deferred theme file controls and account date formatting until needed.
- Placed Wallhaven account controls directly in Settings and narrowed the category rail while retaining 48 dp touch targets.
- Organized Settings into sections with a floating category rail that can be moved to either side; added an About placeholder.
- Added pull-to-refresh for Home while retaining the current feed during the request; tapping the active Home tab only scrolls to the top.
- Moved scroll-to-top to a second tap on the active Home tab and removed the separate button.
- Made the go-to-top button circular and aligned it above the floating navigation pill.
- Kept Refresh, Search and Filters as compact header icons at every scroll position.
- Extended Home and Liked grids behind Android's bottom navigation area.
- Extended Home and Liked wallpaper grids behind the floating navigation pill.
- Moved Settings access fully to the bottom navigation and made the Chromora header a plain label.
- Added a floating Home, Liked and Settings navigation pill; moved Home out of the feed header.
- Added device-local favorites with Room-backed metadata snapshots, a Liked screen, and a viewer favorite action.
- Removed SFW image badges and changed rating filters to use neutral unselected buttons and colored selected buttons.
- Changed sensitive thumbnails to use configurable heavy blur and colored borders, opening directly in the viewer; color-coded content ratings.
- Reorganized resolution filters into at-least and exact modes with ratio-grouped presets, portrait options and optional custom dimensions; grouped aspect ratios by orientation.
- Added opt-in purity filters, privacy concealment and reveal controls, protected sensitive previews, and automatic removal of NSFW defaults when the API key is removed or rejected.
- Added custom accent hue, surface tones, thumbnail elevation and credential-free theme import/export.
- Expanded Settings with persistent appearance, color presets, feed layout, motion, default filters and image-cache controls.
- Changed Home's expanded and compact controls to solid theme-colored buttons.
- Kept verified account keys visible in a disabled masked field and grouped recheck and removal actions.
- Added green verified and red error outlines to the Wallhaven API-key field.
- Added a Settings menu accessible by tapping the Chromora name and moved Wallhaven account setup into it.
- Renamed Latest to Home and added optional Wallhaven key verification and Keystore-backed encrypted storage.
- Animated the feed header between outlined text buttons and outlined icon buttons, with reduced list item churn.
- Streamlined the feed header with a scroll-aware compact icon bar.
- Added pinch-to-zoom and panning in the viewer, loading the original image only for fit-height or zoom, with bounded decoding.
- Moved sharing into the viewer header, simplified the action bar and enabled horizontal panning in fit-height mode.
- Added fit-height preview and streamlined viewer actions with accessible icons.
- Arranged wallpaper tags in a single horizontally scrolling row, with color-coded purity and accessible labels.
- Fixed original-image validation so completed downloads are saved and can be shared or set as wallpaper.
- Added clickable, purity-labeled tag chips that search Wallhaven by exact tag ID.
- Added an initial wallpaper detail viewer, navigation between loaded results, SFW original downloads, sharing and Android's wallpaper crop-and-set flow.
- Added an optional color wheel with brightness and snapping to supported Wallhaven colors; the color list remains the default.
- Streamlined sorting and grouped the color palette into named families with a selected-shade preview.
- Added a go-to-top button that appears when the wallpaper feed is scrolled down.
- Replaced typed resolution and ratio filters with selectable options and color codes with accessible palette swatches.
- Added initial search modes and Wallhaven category, sort, size, ratio and color filters; tag lookup degrades to a clear text-search alternative.
- Changed the wallpaper feed to a staggered grid to reduce gaps between different image sizes.
- Added an initial live SFW Wallhaven feed, pagination, refresh, retry, fail-closed thumbnail handling and API contract tests.
- Started Android project with Compose, Material 3, Hilt configuration, and adaptive W launcher icon.
























- Added Reset all to Search & filters to clear the query and restore default filters while preserving recent searches and saved presets.
- Retro now uses an aged instant-photo paper texture behind its C in the launcher icon, icon picker and in-app splash; its system splash keeps a matching warm-paper background.
# App lock timeout

- Choose whether app lock requires authentication immediately or after 1, 2, or 5 minutes away. Recent-app previews remain covered during the delay; a fresh app process still requires authentication.

# Search navigation

- Keep the active search and its results when switching between Home, Library and Settings. Changed Home defaults apply after the search is cleared.

# Icon collection

- Updated the icon collection unlock message to reflect the expanded selection.
