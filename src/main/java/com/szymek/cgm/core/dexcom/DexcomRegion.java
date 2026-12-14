package com.szymek.cgm.core.dexcom;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Dexcom Share servers per region.
 * <p>
 * We only use {@link #OUS} (accounts outside the US, incl. Poland). {@link #US} and {@link #JP}
 * are kept for reference only (values taken from pydexcom) and are not used by this project.
 */
@Getter
@RequiredArgsConstructor
public enum DexcomRegion {
    /** Reference only, not used by us. */
    US("https://share2.dexcom.com/ShareWebServices/Services", "d89443d2-327c-4a6f-89e5-496bbb0317db"),
    /** Used by us: accounts outside the US (Poland). */
    OUS("https://shareous1.dexcom.com/ShareWebServices/Services", "d89443d2-327c-4a6f-89e5-496bbb0317db"),
    /** Reference only, not used by us. */
    JP("https://share.dexcom.jp/ShareWebServices/Services", "d8665ade-9673-4e27-9ff6-92db4ce13d13");

    private final String baseUrl;
    private final String applicationId;
}
