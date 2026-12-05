# Chromora development guidance

Chromora is a Kotlin/Compose Android app, minimum API 31. The product specification is the requirements PDF supplied with the project. Implement in small verified milestones; maintain README, CHANGELOG and IMPLEMENTATION_STATUS. Do not commit credentials or copyrighted wallpaper assets.

Centralize sensitive-content classification and concealment before adding any remote image surface; unknown purity must be protected. Wallhaven has no documented tag search or remote favorites/collection write API: provide the specified fallback and label local data accurately. Do not invent counts or filters. Keep UI separate from data repositories. Verify builds and tests and report device checks honestly.
