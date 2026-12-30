package com.claimit.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.claimit.report.Category;
import com.claimit.report.Colour;
import com.claimit.report.FoundForm;
import com.claimit.report.FoundReport;
import com.claimit.report.ItemForm;
import com.claimit.report.LostForm;
import com.claimit.report.LostReport;
import com.claimit.report.ReportStatus;
import com.claimit.report.ReturnWay;
import com.claimit.user.AppUser;
import java.lang.reflect.Field;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Checks who can see what at each step. Uses plain objects, without a database. */
class ClaimStepsTest {

    private static final long OWNER = 1;
    private static final long FINDER = 2;
    private static final String PLACE = "Tea stall beside the bus stand";
    private static final String HINT = "Both mention spectacles";

    @Test
    void placeAndPhotoAppearOnlyAtTheRightStep() {
        Claim claim = claim(ReturnWay.SAFE_PLACE);
        assertFalse(ownerView(claim).photoVisible());
        assertNull(ownerView(claim).placeToCollect());

        claim.accept();
        assertTrue(ownerView(claim).photoVisible());
        assertNull(ownerView(claim).placeToCollect());
        assertEquals(ReportStatus.CLAIMED, claim.getFound().getStatus());

        claim.confirm();
        assertEquals(PLACE, ownerView(claim).placeToCollect());
        assertNull(ownerView(claim).contact());
        assertNull(finderView(claim).contact());
    }

    @Test
    void contactDetailsAreSharedOnlyAfterBothAgree() {
        Claim claim = claim(ReturnWay.MEET);
        claim.accept();
        assertNull(ownerView(claim).contact());
        assertNull(finderView(claim).contact());

        claim.confirm();
        assertEquals("9876543210", ownerView(claim).contact());
        assertEquals("owner@example.com", finderView(claim).contact());

        claim.hold(OWNER);
        assertNull(ownerView(claim).contact());
        assertNull(finderView(claim).contact());
        assertFalse(ownerView(claim).photoVisible());
    }

    @Test
    void theHintIsOnlyForTheFinder() {
        Claim claim = claim(ReturnWay.MEET);
        assertNull(ownerView(claim).aiReason());
        assertEquals(HINT, finderView(claim).aiReason());
        assertNull(finderView(claim).contactName());
    }

    @Test
    void bothMustSayTheItemIsBack() {
        Claim claim = claim(ReturnWay.MEET);
        claim.accept();
        claim.confirm();
        claim.markReturned(true);
        assertEquals(ClaimStatus.ACCEPTED, claim.getStatus());
        assertThrows(ClaimActionException.class, claim::notMine);
        claim.markReturned(false);
        assertEquals(ClaimStatus.RETURNED, claim.getStatus());
        assertEquals(ReportStatus.RETURNED, claim.getFound().getStatus());
        assertEquals(ReportStatus.RETURNED, claim.getLost().getStatus());
    }

    @Test
    void wrongItemOpensBothReportsAgain() {
        Claim claim = claim(ReturnWay.MEET);
        claim.accept();
        claim.notMine();
        assertTrue(claim.getFound().isOpen());
        assertTrue(claim.getLost().isOpen());
        assertFalse(ownerView(claim).photoVisible());
    }

    @Test
    void silenceEndsTheClaimUnlessSomeoneSaidTheItemIsBack() {
        Claim forgotten = claim(ReturnWay.MEET);
        forgotten.accept();
        forgotten.finishAfterLongSilence();
        assertEquals(ClaimStatus.ENDED, forgotten.getStatus());
        assertTrue(forgotten.getFound().isOpen());
        assertTrue(forgotten.getLost().isOpen());

        Claim halfDone = claim(ReturnWay.MEET);
        halfDone.accept();
        halfDone.confirm();
        halfDone.markReturned(true);
        halfDone.finishAfterLongSilence();
        assertEquals(ClaimStatus.RETURNED, halfDone.getStatus());
        assertThrows(ClaimActionException.class, halfDone::end);
    }

    @Test
    void anEndedClaimShowsNothingAnyMore() {
        Claim claim = claim(ReturnWay.MEET);
        claim.accept();
        claim.confirm();
        claim.end();
        assertNull(ownerView(claim).contact());
        assertNull(finderView(claim).contact());
        assertFalse(ownerView(claim).photoVisible());
    }

    @Test
    void stepsCannotBeSkippedOrRepeated() {
        Claim claim = claim(ReturnWay.MEET);
        assertThrows(ClaimActionException.class, claim::confirm);
        assertThrows(ClaimActionException.class, () -> claim.markReturned(true));
        claim.decline();
        assertThrows(ClaimActionException.class, claim::accept);
    }

    @Test
    void onlyThePersonWhoReportedAProblemCanContinue() {
        Claim claim = claim(ReturnWay.MEET);
        claim.hold(FINDER);
        assertThrows(ClaimActionException.class, claim::accept);
        assertThrows(ClaimActionException.class, () -> claim.resume(OWNER));
        claim.resume(FINDER);
        claim.accept();
        assertEquals(ClaimStatus.ACCEPTED, claim.getStatus());
    }

    @Test
    void anItemCanBeAcceptedForOnlyOnePerson() {
        Claim first = claim(ReturnWay.MEET);
        Claim second = new Claim(lost(), first.getFound(), "A red ribbon", null);
        first.accept();
        assertThrows(ClaimActionException.class, second::accept);
        assertFalse(ClaimView.of(second, FINDER, null).canDecide());
    }

    private static ClaimView ownerView(Claim claim) {
        return ClaimView.of(claim, OWNER, HINT);
    }

    private static ClaimView finderView(Claim claim) {
        return ClaimView.of(claim, FINDER, HINT);
    }

    private static Claim claim(ReturnWay way) {
        FoundForm form = new FoundForm();
        fill(form);
        form.setReturnWay(way);
        form.setPlaceNote(PLACE);
        form.setQuestion1("What is hanging from the zip?");
        return new Claim(lost(), new FoundReport(user(FINDER, "9876543210"), form, "photo.jpg"), "A bell", null);
    }

    private static LostReport lost() {
        LostForm form = new LostForm();
        fill(form);
        return new LostReport(user(OWNER, null), form, null);
    }

    private static void fill(ItemForm form) {
        form.setCategory(Category.BAG);
        form.setColour(Colour.BLUE);
        form.setDescription("Small bag");
        form.setItemDate(LocalDate.now());
        form.setAreaName("Udupi bus stand");
        form.setLatitude(13.3409);
        form.setLongitude(74.7421);
    }

    private static AppUser user(long id, String phone) {
        AppUser user = new AppUser("Person " + id, id == OWNER ? "owner@example.com" : "finder@example.com", phone, "x");
        try {
            Field field = AppUser.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return user;
    }
}
