package com.bigsinger.liyuanhang.data;

import com.bigsinger.liyuanhang.model.Album;
import com.bigsinger.liyuanhang.model.Episode;
import com.bigsinger.liyuanhang.model.PlaybackAccess;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class RopApiTest {
    @Test public void imageUrlKeepsAbsoluteUrl() {
        assertEquals("https://example.com/a.jpg", RopApi.imageUrl("https://example.com/a.jpg"));
    }

    @Test public void imageUrlUsesSuppliedPhotoHost() {
        assertEquals("https://ottphoto.daoran.tv/HD/OPERATE/a.jpg", RopApi.imageUrl("OPERATE/a.jpg"));
    }

    @Test public void imageUrlEscapesSpaces() {
        assertEquals("https://ottphoto.daoran.tv/HD/a%20b.jpg", RopApi.imageUrl("a b.jpg"));
    }

    @Test public void playbackAccessUsesContentFlagsAndServerEntitlement() {
        Album paid = album(1, 0);
        Album directFree = album(0, 0);
        Album loginFree = album(1, 1);
        Episode freeEpisode = new Episode("a", "e", "n", "", "", 60, 1, 1);

        assertFalse(PlaybackAccess.hasFullAccess(paid, null, false, false));
        assertTrue(PlaybackAccess.hasFullAccess(directFree, null, false, false));
        assertTrue(PlaybackAccess.hasFullAccess(loginFree, null, false, false));
        assertTrue(PlaybackAccess.hasFullAccess(paid, freeEpisode, false, false));
        assertTrue(PlaybackAccess.hasFullAccess(paid, null, true, false));
        assertTrue(PlaybackAccess.hasFullAccess(paid, null, false, true));
        assertTrue(PlaybackAccess.ownerFullAccessEnabled());
    }

    private Album album(int needBuy, int freeFlag) {
        return new Album("a", "n", "", "", "", "", "yuju", 1,
                needBuy, freeFlag, 0);
    }
}
