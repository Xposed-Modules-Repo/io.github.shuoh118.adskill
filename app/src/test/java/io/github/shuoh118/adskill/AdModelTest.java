package io.github.shuoh118.adskill;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AdModelTest {

    @Test
    public void adClassNamesAreDetected() {
        assertTrue(AdModel.isAdClassName("com.example.model.FeedAd"));
        assertTrue(AdModel.isAdClassName("com.example.model.AdItem"));
        assertTrue(AdModel.isAdClassName("com.example.model.Advert"));
        assertTrue(AdModel.isAdClassName("com.example.model.Advertisement"));
        assertTrue(AdModel.isAdClassName("com.example.model.FeedAd$Inner"));
    }

    @Test
    public void normalModelNamesAreNotAds() {
        assertFalse(AdModel.isAdClassName("com.example.model.Feed"));
        assertFalse(AdModel.isAdClassName("com.example.model.PadItem"));
        assertFalse(AdModel.isAdClassName("com.example.adapter.Loading"));
        assertFalse(AdModel.isAdClassName(""));
    }

    @Test
    public void adBooleanFieldsAreDetected() {
        assertTrue(AdModel.isAdFieldName("isAd"));
        assertTrue(AdModel.isAdFieldName("is_ad"));
        assertTrue(AdModel.isAdFieldName("isSponsored"));
        assertTrue(AdModel.isAdFieldName("isPromoted"));
        assertTrue(AdModel.isAdFieldName("isAdvert"));
    }

    @Test
    public void otherFieldsAreNotAdFlags() {
        assertFalse(AdModel.isAdFieldName("adType"));
        assertFalse(AdModel.isAdFieldName("isAdult"));
        assertFalse(AdModel.isAdFieldName("isLoading"));
        assertFalse(AdModel.isAdFieldName(""));
    }
}
