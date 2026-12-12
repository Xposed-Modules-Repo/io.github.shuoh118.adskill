package io.github.shuoh118.adskill;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AdDomainTest {

    @Test
    public void matchesHostAndSubdomain() {
        assertTrue(AdDomain.isAd("https://umeng.com/a"));
        assertTrue(AdDomain.isAd("https://a.umeng.com/a"));
        assertTrue(AdDomain.isAd("//umeng.com/a"));
    }

    @Test
    public void doesNotMatchLookalikeDomain() {
        assertFalse(AdDomain.isAd("https://notumeng.com/a"));
    }

    @Test
    public void doesNotWhitelistAdHostsByKeyword() {
        // 鏃х増鐧藉悕鍗曢噷鏈?"log"锛屼細鎶?mobads-logs 鏀捐
        assertTrue(AdDomain.isAd("https://mobads-logs.baidu.com/a"));
        assertFalse(AdDomain.isAd("https://example.com/log?a=1"));
    }

    @Test
    public void doesNotBlockWholeCdn() {
        assertFalse(AdDomain.isAd("https://gtimg.cn/a.png"));
        assertTrue(AdDomain.isAd("https://pgdt.gtimg.cn/a"));
    }

    @Test
    public void excludesOwnHosts() {
        assertFalse(AdDomain.isAd("https://kuaishou.com/rest/a", "com.smile.gifmaker"));
        assertTrue(AdDomain.isAd("https://gdt.qq.com/a", "com.smile.gifmaker"));
    }

    @Test
    public void parsesUserInfoAndPort() {
        assertEquals("ad.qq.com", AdDomain.hostOf("https://user:secret@ad.qq.com:8080/a"));
        assertTrue(AdDomain.isAd("https://user:secret@ad.qq.com:8080/a"));
    }

    @Test
    public void ignoresInvalidUrls() {
        assertFalse(AdDomain.isAd(null));
        assertFalse(AdDomain.isAd("short"));
        assertFalse(AdDomain.isAd(""));
        assertEquals("", AdDomain.hostOf(""));
    }
}


