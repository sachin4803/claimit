package com.claimit.report;

public enum Category {
    BAG("Bag or pouch", false),
    WALLET("Wallet or purse", false),
    KEYS("Keys", false),
    PHONE("Mobile phone", false),
    LAPTOP("Laptop or tablet", false),
    EARPHONES("Earphones or charger", false),
    ID_CARD("Identity card", false),
    SPECTACLES("Spectacles", false),
    UMBRELLA("Umbrella", false),
    BOTTLE("Bottle or lunch box", false),
    BOOK("Book or papers", false),
    CLOTHING("Clothing", false),
    CASH("Cash", true),
    JEWELLERY("Jewellery", true),
    PASSPORT("Passport", true),
    OTHER("Something else", false);

    private final String label;
    private final boolean policeAdvised;

    Category(String label, boolean policeAdvised) {
        this.label = label;
        this.policeAdvised = policeAdvised;
    }

    public String getLabel() {
        return label;
    }

    /** Items the website asks people to hand to the police instead of keeping or posting. */
    public boolean isPoliceAdvised() {
        return policeAdvised;
    }
}
