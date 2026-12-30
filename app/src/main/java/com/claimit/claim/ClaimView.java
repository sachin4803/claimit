package com.claimit.claim;

import com.claimit.report.FoundReport;
import com.claimit.report.LostReport;
import com.claimit.report.ReturnWay;
import com.claimit.user.AppUser;
import java.time.LocalDate;

/**
 * One claim as one of its two people may see it. Hidden details are left out here (null), so a page
 * cannot show them too early by mistake.
 */
public record ClaimView(
        Long id, boolean owner, String category, String areaName, LocalDate dateFound, String status,
        String question1, String answer1, String question2, String answer2,
        String lostDescription, String lostColour, String lostBrand, String aiReason,
        boolean photoVisible, String returnWay, String placeToCollect, String contactName, String contact,
        boolean onHold, boolean heldByMe,
        boolean canDecide, boolean decisionSharesContact, boolean canConfirm, boolean canSayNotMine,
        boolean canMarkReturned, boolean waitingForOtherToMark, boolean canReportProblem) {

    static ClaimView of(Claim claim, Long viewerId, String aiReason) {
        LostReport lost = claim.getLost();
        FoundReport found = claim.getFound();
        boolean owner = claim.getOwner().getId().equals(viewerId);
        boolean leftAtPlace = found.getReturnWay() == ReturnWay.SAFE_PLACE;
        boolean shareContact = claim.isContactShared() && !leftAtPlace;
        boolean accepted = claim.getStatus() == ClaimStatus.ACCEPTED;
        boolean waiting = claim.getStatus() == ClaimStatus.WAITING;
        boolean marked = owner ? claim.isOwnerReturned() : claim.isFinderReturned();
        boolean anyMarked = claim.isOwnerReturned() || claim.isFinderReturned();
        AppUser other = owner ? claim.getFinder() : claim.getOwner();

        return new ClaimView(claim.getId(), owner, found.getCategory().getLabel(), found.getAreaName(),
                found.getDateFound(), claim.getStatus().getLabel(),
                found.getQuestion1(), claim.getAnswer1(), found.getQuestion2(), claim.getAnswer2(),
                owner ? null : lost.getDescription(),
                owner ? null : lost.getColour().getLabel(),
                owner ? null : lost.getBrand(),
                owner ? null : aiReason,
                claim.isPhotoVisibleToOwner() && found.getPhoto() != null,
                found.getReturnWay().name(),
                owner && leftAtPlace && claim.isContactShared() ? found.getPlaceNote() : null,
                shareContact ? other.getName() : null,
                shareContact ? other.getContact() : null,
                claim.isOnHold(), viewerId.equals(claim.getHeldBy()),
                !owner && waiting && !claim.isOnHold() && found.isOpen() && lost.isOpen(),
                !leftAtPlace,
                owner && accepted && !claim.isOwnerConfirmed() && !claim.isOnHold(),
                owner && accepted && !anyMarked,
                claim.isContactShared() && !marked,
                claim.isContactShared() && marked,
                (waiting || accepted) && !claim.isOnHold());
    }
}
