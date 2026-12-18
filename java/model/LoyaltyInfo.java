
package model;

public class LoyaltyInfo {

    private int guestId;
    private String guestName;
    private int points;
    private String membershipLevel;

    public LoyaltyInfo(
            int guestId,
            String guestName,
            int points,
            String membershipLevel) {

        this.guestId = guestId;
        this.guestName = guestName;
        this.points = points;
        this.membershipLevel = membershipLevel;
    }

    public int getGuestId() {
        return guestId;
    }

    public String getGuestName() {
        return guestName;
    }

    public int getPoints() {
        return points;
    }

    public String getMembershipLevel() {
        return membershipLevel;
    }
}
