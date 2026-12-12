package io.github.shuoh118.adskill;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NamesTest {

    @Test
    public void dataKeysAreNotAdSwitches() {
        // issue #5：ad_cookie 被当开关读成 null，AdCookieStore 直接 NPE
        assertFalse(Names.isAdSwitchKey("ad_cookie"));
        assertFalse(Names.isAdSwitchKey("adCookieSync"));
        assertFalse(Names.isAdSwitchKey("ad_token"));
        assertFalse(Names.isAdSwitchKey("ad_cache_path"));
    }

    @Test
    public void realSwitchesAreDetected() {
        assertTrue(Names.isAdSwitchKey("ad_switch"));
        assertTrue(Names.isAdSwitchKey("adConfig"));
        assertTrue(Names.isAdSwitchKey("ad_enable"));
        assertTrue(Names.isAdSwitchKey("splash_ad_show_count"));
    }

    @Test
    public void reverseSemanticsAreExcluded() {
        assertFalse(Names.isAdSwitchKey("no_ad"));
        assertFalse(Names.isAdSwitchKey("ad_free"));
        assertFalse(Names.isAdSwitchKey("remove_ad"));
    }

    @Test
    public void plainAdWordIsNotEnough() {
        assertFalse(Names.isAdSwitchKey("ad"));
        assertFalse(Names.isAdSwitchKey("advertisement"));
    }
}
