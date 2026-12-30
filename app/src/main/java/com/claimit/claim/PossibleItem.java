package com.claimit.claim;

import java.time.LocalDate;

/** A found item shown to someone who lost something similar. Nothing hidden is in here. */
public record PossibleItem(Long foundId, String category, String areaName, LocalDate dateFound,
                           boolean likely, boolean alreadyClaimed) {
}
