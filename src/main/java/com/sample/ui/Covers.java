package com.sample.ui;

import java.net.URL;

public final class Covers {

    public static final String PLACEHOLDER = "images/covers/_placeholder.png";

    private Covers() {
    }

    public static String resourceFor(String systemId) {
        String cover = "images/covers/" + systemId + ".jpg";
        return Covers.class.getClassLoader().getResource(cover) != null ? cover : PLACEHOLDER;
    }

    public static URL urlFor(String systemId) {
        return Covers.class.getClassLoader().getResource(resourceFor(systemId));
    }
}
