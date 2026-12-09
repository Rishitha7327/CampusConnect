package com.campusconnect.workspace.provider;

import java.util.List;

public interface InternshipProvider {

    String providerName();

    boolean isEnabled();

    List<RawExternalListing> fetchRawListings();
}
