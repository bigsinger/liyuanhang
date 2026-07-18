package com.bigsinger.liyuanhang.data;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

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
}
